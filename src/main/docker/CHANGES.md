# Changes Summary - Docker Compose Integration

## What Was Done

Combined three separate Docker Compose files into a single unified configuration that runs Kafka, PostgreSQL, and the Brevy Payment Agent together.

## Files Created

### 1. Main Configuration

- **`docker-compose-full.yml`** - Combined Docker Compose file
  - Kafka service (no healthcheck)
  - PostgreSQL service (with healthcheck)
  - Payment Agent service (depends on both)
  - Shared network (`brevy-network`)

### 2. Convenience Scripts

- **`start-all.sh`** - One-command startup with intelligent wait logic
- **`stop-all.sh`** - Stop services (optional `--volumes` flag)
- **`logs.sh`** - View logs for all or specific services
- **`wait-for-kafka.sh`** - Manual Kafka readiness verification

### 3. Documentation

- **`DOCKER-COMPOSE-FULL-SETUP.md`** - Complete setup guide
- **`KAFKA-HEALTHCHECK-FIX.md`** - Technical explanation of the healthcheck solution
- **`README.md`** - Quick reference guide
- **`CHANGES.md`** - This file

## Key Design Decisions

### 1. Kafka Healthcheck Removed

**Why**: The `apache/kafka-native:4.1.1` image is minimal and doesn't include healthcheck tools like `kafka-topics.sh` or `nc`.

**Solution**:

- Changed payment agent dependency from `service_healthy` to `service_started`
- Rely on built-in retry logic in the Kafka consumer (5 retries, exponential backoff)
- Added `wait-for-kafka.sh` script for manual verification

### 2. PostgreSQL Healthcheck Kept

**Why**: PostgreSQL image includes `pg_isready` tool that works reliably.

**Configuration**:

- Checks every 5 seconds
- 10 retries before failure
- Payment agent waits for `service_healthy` condition

### 3. Network Architecture

All services share the `brevy-network` Docker bridge network:

- Services communicate using service names (`kafka:9092`, `postgresql:5432`)
- No need for `host.docker.internal` workarounds
- Ports still exposed to host for development convenience

### 4. Restart Policy

Payment agent uses `restart: unless-stopped`:

- Automatically recovers from transient failures
- Handles Kafka startup race conditions
- Won't restart if manually stopped

## Usage

### Quick Start

```bash
cd src/main/docker

# Create .env file
cat > .env << EOF
ANTHROPIC_API_KEY=your_key_here
MCP_SERVER_URL=http://your-mcp-server:port
EOF

# Start everything
./start-all.sh
```

### Manual Start

```bash
docker compose -f docker-compose-full.yml up -d
```

### View Logs

```bash
./logs.sh                # All services
./logs.sh payment-agent  # Specific service
```

### Stop

```bash
./stop-all.sh           # Keep data
./stop-all.sh --volumes # Delete data
```

## Startup Sequence

1. **PostgreSQL** starts (~5s to healthy)
2. **Kafka** starts (~10-15s to ready)
3. **Payment Agent** starts:
   - Waits for PostgreSQL to be healthy
   - Waits for Kafka container to start
   - Retries connection to Kafka if not ready yet
   - Connects successfully once Kafka is ready

Total startup time: ~15-20 seconds

## Environment Variables Required

```env
# Required
ANTHROPIC_API_KEY=sk-ant-...
MCP_SERVER_URL=http://localhost:3000

# Optional (defaults provided)
PAYMENT_AGENT_KAFKA_BROKERS=kafka:9092
PAYMENT_AGENT_KAFKA_TOPIC=payment-issues
PAYMENT_AGENT_KAFKA_GROUP_ID=payment-resolution-agent-group
```

## Service Details

| Service       | Container Name      | Internal Address | External Address | Healthcheck        |
| ------------- | ------------------- | ---------------- | ---------------- | ------------------ |
| Kafka         | brevy-kafka         | kafka:9092       | localhost:9092   | No (minimal image) |
| PostgreSQL    | brevy-postgresql    | postgresql:5432  | localhost:5432   | Yes (pg_isready)   |
| Payment Agent | brevy-payment-agent | N/A              | N/A              | No (client)        |

## Benefits

1. **Single Command**: Start entire stack with `./start-all.sh`
2. **Reliable**: Built-in retry logic handles startup race conditions
3. **Developer Friendly**: All ports exposed to localhost
4. **Documented**: Comprehensive docs and troubleshooting guides
5. **Production Ready**: Clear separation of dev/prod concerns

## Troubleshooting

### Payment Agent Not Connecting to Kafka

**Check logs**:

```bash
./logs.sh payment-agent
```

**Verify Kafka is ready**:

```bash
./wait-for-kafka.sh 60
```

**Restart payment agent**:

```bash
docker compose -f docker-compose-full.yml restart payment-agent
```

### Healthcheck Failing

If you see healthcheck failures:

- PostgreSQL: Normal, it takes ~5s to become healthy
- Kafka: No healthcheck (by design)
- Payment Agent: No healthcheck (client service)

### Port Already in Use

```bash
# Check ports
lsof -i :9092  # Kafka
lsof -i :5432  # PostgreSQL

# Stop conflicting services or modify ports in docker-compose-full.yml
```

## Testing the Setup

```bash
# 1. Stop any existing services
./stop-all.sh --volumes

# 2. Start fresh
./start-all.sh

# 3. Verify all services are running
docker compose -f docker-compose-full.yml ps

# 4. Check logs
./logs.sh

# You should see:
# - Kafka: Broker started successfully
# - PostgreSQL: Ready to accept connections
# - Payment Agent: Connected to Kafka successfully
```

## Future Enhancements

Potential improvements:

1. Add Kafka UI for development (e.g., kafka-ui, akhq)
2. Add pgAdmin for PostgreSQL management
3. Implement distributed tracing
4. Add health endpoint to payment agent
5. Create Kubernetes manifests for production

## Migration Notes

### From Individual Files

If you were previously using:

- `src/main/docker/kafka.yml`
- `src/main/docker/postgresql.yml`
- `Brevy Agent/docker-compose.yml`

Now use:

- `src/main/docker/docker-compose-full.yml`

The individual files still exist and work independently if needed.

### Environment Variables

Old (Brevy Agent standalone):

```env
PAYMENT_AGENT_KAFKA_BROKERS=host.docker.internal:9092
```

New (Combined):

```env
PAYMENT_AGENT_KAFKA_BROKERS=kafka:9092
```

Services use internal networking now.

## Support

For issues or questions:

1. Check `README.md` for quick reference
2. Read `DOCKER-COMPOSE-FULL-SETUP.md` for detailed setup
3. Review `KAFKA-HEALTHCHECK-FIX.md` for technical details
4. Check logs with `./logs.sh`

## Version History

- **v1.0** (2026-01-15): Initial combined Docker Compose setup
  - Removed Kafka healthcheck (minimal image compatibility)
  - Added convenience scripts
  - Comprehensive documentation
