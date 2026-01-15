# Kafka Healthcheck Fix

## Problem

The `docker-compose-full.yml` was configured to wait for Kafka to pass a healthcheck before starting the payment agent. However, the `apache/kafka-native:4.1.1` image is a minimal image that doesn't include the standard Kafka CLI tools like `kafka-topics.sh`, causing the healthcheck to fail indefinitely.

## Symptoms

- Payment agent container doesn't start
- `docker compose ps` shows payment agent stuck in "waiting" state
- Kafka logs show it's running normally
- Error message: `waiting for kafka to be healthy`

## Root Cause

The healthcheck command attempted to use `kafka-topics.sh --bootstrap-server localhost:9092 --list`, but this script doesn't exist in the minimal `apache/kafka-native` image. Alternative approaches like using `nc` (netcat) or bash's `/dev/tcp/` also don't work because these tools/features are not available in the minimal Alpine-based image.

## Solution

### 1. Removed Kafka Healthcheck

Since the `apache/kafka-native` image is minimal and doesn't provide easy healthcheck mechanisms, we removed the healthcheck entirely from the Kafka service in `docker-compose-full.yml`.

**Before:**

```yaml
kafka:
  healthcheck:
    test: ['CMD-SHELL', 'kafka-topics.sh --bootstrap-server localhost:9092 --list']
    interval: 10s
    timeout: 5s
    retries: 5
    start_period: 30s
```

**After:**

```yaml
kafka:
  # No healthcheck - payment agent has built-in retry logic
```

### 2. Changed Payment Agent Dependencies

Changed the payment agent's dependency on Kafka from `service_healthy` to `service_started`:

**Before:**

```yaml
payment-agent:
  depends_on:
    kafka:
      condition: service_healthy
    postgresql:
      condition: service_healthy
```

**After:**

```yaml
payment-agent:
  depends_on:
    kafka:
      condition: service_started # Just wait for container to start
    postgresql:
      condition: service_healthy # Still wait for PostgreSQL health
```

### 3. Rely on Built-in Retry Logic

The payment agent's Kafka consumer already has robust retry logic built-in:

```typescript
// From kafka-consumer.ts
this.kafka = new Kafka({
  clientId: 'payment-resolution-agent',
  brokers: kafkaBrokers,
  retry: {
    retries: 5,
    initialRetryTime: 300,
  },
  connectionTimeout: 10000,
  requestTimeout: 30000,
});
```

This means:

- The agent will retry up to 5 times
- Initial retry delay is 300ms (with exponential backoff)
- Connection timeout is 10 seconds
- The agent will automatically connect once Kafka is ready

### 4. Added Wait Script

Created `wait-for-kafka.sh` script for manual testing and verification:

```bash
./wait-for-kafka.sh 60  # Wait up to 60 seconds for Kafka
```

This script uses basic port checking that works on the host machine.

### 5. Updated start-all.sh

The `start-all.sh` script now:

1. Starts all services
2. Waits for PostgreSQL to be healthy
3. Uses `wait-for-kafka.sh` to verify Kafka is ready
4. Shows service status

## Why This Works

1. **Kafka starts quickly**: In KRaft mode, Kafka typically starts in 10-15 seconds
2. **Payment agent is resilient**: Built-in retry logic handles the startup race condition
3. **restart: unless-stopped**: If the payment agent crashes during startup, it automatically restarts
4. **Simple and reliable**: No complex healthchecks that might fail in different environments

## Alternatives Considered

### Option 1: Use a Different Kafka Image

Could switch to `bitnami/kafka` or `confluentinc/cp-kafka` which have more tooling, but:

- Larger image size
- More complexity
- `apache/kafka-native` is the official Apache image

### Option 2: Install Tools in Healthcheck

Could install `nc` or other tools, but:

- Violates container immutability
- Adds startup time
- Not reliable across different base images

### Option 3: Custom Healthcheck Script

Could create a custom script in the image, but:

- Requires modifying the Kafka image
- Adds complexity
- The built-in retry logic already handles this

## Testing

To verify the fix works:

```bash
# Stop any running services
./stop-all.sh --volumes

# Start all services
./start-all.sh

# Watch the logs
docker compose -f docker-compose-full.yml logs -f

# You should see:
# 1. Kafka starts (~10s)
# 2. PostgreSQL becomes healthy (~5s)
# 3. Payment agent starts and connects to Kafka
```

## Timeline

Kafka typically starts in this sequence:

- **0-5s**: Container initialization
- **5-10s**: KRaft controller election and log initialization
- **10-15s**: Broker ready to accept connections
- **15s+**: Payment agent connects (if it started before Kafka was ready)

## Related Files

- `docker-compose-full.yml` - Main compose file (healthcheck removed)
- `start-all.sh` - Startup script with wait logic
- `wait-for-kafka.sh` - Manual Kafka readiness check
- `kafka-consumer.ts` - Kafka client with retry logic
- `DOCKER-COMPOSE-FULL-SETUP.md` - Updated documentation

## Future Improvements

If needed, we could:

1. Add a lightweight healthcheck using a compiled binary
2. Create a custom init container that waits for Kafka
3. Implement exponential backoff in the startup script
4. Add metrics/monitoring for Kafka readiness

However, the current solution is simple, reliable, and works well for development environments.
