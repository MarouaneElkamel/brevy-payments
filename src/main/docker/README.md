# Docker Compose Files

This directory contains Docker Compose configurations for the Brevy Payments system.

## Quick Start

```bash
# Start all services (recommended)
./start-all.sh

# View logs
./logs.sh

# Stop all services
./stop-all.sh
```

## Files

### Compose Files

- **`docker-compose-full.yml`** - Combined configuration for all services (Backend + Kafka + PostgreSQL + Payment Agent)
- **`kafka.yml`** - Kafka only
- **`postgresql.yml`** - PostgreSQL only
- **`app.yml`** - Main application (production profile)
- **`services.yml`** - All services combined
- **`monitoring.yml`** - Monitoring stack (Prometheus + Grafana)
- **`sonar.yml`** - SonarQube for code quality

### Scripts

- **`start-all.sh`** - Start all services with proper wait logic
- **`stop-all.sh`** - Stop all services (use `--volumes` to delete data)
- **`logs.sh`** - View logs for all or specific services
- **`rebuild-backend.sh`** - Rebuild and restart only the backend application
- **`wait-for-kafka.sh`** - Wait for Kafka to be ready (used by start-all.sh)

### Documentation

- **`DOCKER-COMPOSE-FULL-SETUP.md`** - Complete setup guide
- **`BACKEND-DOCKER-GUIDE.md`** - Backend application Docker guide
- **`KAFKA-HEALTHCHECK-FIX.md`** - Explanation of the Kafka healthcheck solution
- **`CHANGES.md`** - Summary of all changes

## Common Tasks

### Start Everything

```bash
./start-all.sh
```

This will:

1. Check for required environment variables
2. Build the Backend Application image (using Jib)
3. Build the Payment Agent image if needed
4. Start all services (Backend, Kafka, PostgreSQL, Payment Agent)
5. Wait for services to be ready
6. Display service status

### View Logs

```bash
# All services
./logs.sh

# Specific service
./logs.sh payment-agent
./logs.sh kafka
./logs.sh postgresql
```

### Stop Services

```bash
# Stop but keep data
./stop-all.sh

# Stop and delete all data
./stop-all.sh --volumes
```

### Restart a Service

```bash
docker compose -f docker-compose-full.yml restart payment-agent
```

### Rebuild Services

```bash
# Rebuild backend only
./rebuild-backend.sh

# Rebuild payment agent only
docker compose -f docker-compose-full.yml up -d --build payment-agent

# Rebuild everything
./stop-all.sh
./start-all.sh
```

## Environment Variables

Create a `.env` file in this directory with:

```env
# Required
ANTHROPIC_API_KEY=your_api_key_here
MCP_SERVER_URL=http://your-mcp-server:port

# Optional (defaults provided)
# IMPORTANT: Use 'kafka:9092' for Docker, 'localhost:9092' for host
PAYMENT_AGENT_KAFKA_BROKERS=kafka:9092
PAYMENT_AGENT_KAFKA_TOPIC=payment-issues
PAYMENT_AGENT_KAFKA_GROUP_ID=payment-resolution-agent-group
```

⚠️ **Common Mistake**: If you see `ECONNREFUSED` errors, check that `PAYMENT_AGENT_KAFKA_BROKERS=kafka:9092` (not `localhost:9092`)!

## Service URLs

When running locally:

- **Backend Application**: `http://localhost:8080`
  - API Documentation: `http://localhost:8080/admin/docs`
  - Health Check: `http://localhost:8080/management/health`
  - Metrics: `http://localhost:8080/management/prometheus`
- **Kafka**: `localhost:9092`
- **PostgreSQL**: `localhost:5432`
  - User: `brevy-payments`
  - Database: `brevy-payments`
- **Payment Agent**: Runs as daemon (no HTTP interface)

## Troubleshooting

### Payment Agent Not Starting or ECONNREFUSED Errors

**Most Common Cause**: `.env` has `localhost:9092` instead of `kafka:9092`

**Quick Fix:**

```bash
# Check current value
cat .env | grep KAFKA_BROKERS

# Fix if needed
sed -i.bak 's/localhost:9092/kafka:9092/' .env

# Restart
docker compose -f docker-compose-full.yml restart payment-agent
```

**Other checks:**

```bash
# Check if .env file exists
ls -la .env

# View payment agent logs
./logs.sh payment-agent
```

### Kafka Issues

**Check Kafka logs:**

```bash
./logs.sh kafka
```

**Manually wait for Kafka:**

```bash
./wait-for-kafka.sh 60
```

**Restart Kafka:**

```bash
docker compose -f docker-compose-full.yml restart kafka
```

### Port Already in Use

**Check what's using the ports:**

```bash
lsof -i :9092  # Kafka
lsof -i :5432  # PostgreSQL
```

**Stop conflicting services:**

```bash
# Stop local PostgreSQL
brew services stop postgresql

# Or modify ports in docker-compose-full.yml
```

### Reset Everything

```bash
# Stop and remove everything including volumes
./stop-all.sh --volumes

# Rebuild and start fresh
./start-all.sh
```

## Architecture

```
                    brevy-network
    ┌──────────────────────────────────────────┐
    │                                          │
    │  ┌─────────────────┐  ┌──────────────┐ │
    │  │  Backend App    │  │ Payment Agent│ │
    │  │  (Spring Boot)  │  │ (AI Agent)   │ │
    │  │  :8080          │  │              │ │
    │  └────┬────────────┘  └──────┬───────┘ │
    │       │                      │         │
    │       │  ┌───────────────────┘         │
    │       │  │                             │
    │    ┌──┴──┴───┐      ┌──────────┐      │
    │    │  Kafka  │      │PostgreSQL│      │
    │    │  :9092  │      │  :5432   │      │
    │    └─────────┘      └──────────┘      │
    │                                        │
    └────────────────────────────────────────┘
                    │
              ┌─────┴─────┐
              │   Host    │
              │  Machine  │
              │localhost  │
              └───────────┘
```

## Important Notes

### Kafka Healthcheck

⚠️ **Note**: The Kafka service does NOT have a healthcheck because the `apache/kafka-native` image is minimal and doesn't include healthcheck tools. Instead:

1. The payment agent has built-in retry logic (5 retries, exponential backoff)
2. The `restart: unless-stopped` policy ensures the agent reconnects if needed
3. The `start-all.sh` script waits for Kafka using the `wait-for-kafka.sh` helper

See `KAFKA-HEALTHCHECK-FIX.md` for detailed explanation.

### Development vs Production

⚠️ **This configuration is for DEVELOPMENT only!**

For production, you must:

- [ ] Use proper authentication (PostgreSQL, Kafka)
- [ ] Set up SSL/TLS
- [ ] Use secrets management (not .env files)
- [ ] Configure resource limits
- [ ] Set up monitoring and alerting
- [ ] Enable persistent volumes
- [ ] Configure backups
- [ ] Review security settings

## See Also

- [Complete Setup Guide](DOCKER-COMPOSE-FULL-SETUP.md)
- [Kafka Healthcheck Fix](KAFKA-HEALTHCHECK-FIX.md)
- [Main Project README](../../../README.md)
- [Brevy Agent README](../../../Brevy%20Agent/README.md)
