# Combined Docker Compose Setup Guide

This guide explains how to run Kafka, PostgreSQL, and the Brevy Payment Agent together using the `docker-compose-full.yml` file.

## Overview

The combined Docker Compose file includes:

- **Backend App**: Spring Boot application running with `dev` profile
- **Kafka**: Message broker for payment events
- **PostgreSQL**: Database for the payment system
- **Payment Agent**: AI-powered payment resolution agent

All services are connected via a shared Docker network (`brevy-network`) and can communicate using service names.

## Prerequisites

1. **Docker and Docker Compose** installed
2. **Java 17** installed (for building the backend)
3. **Maven** (./mvnw wrapper included)
4. **Anthropic API Key** - Get from https://console.anthropic.com/
5. **MCP Server URL** - Your MCP server endpoint

Note: The `start-all.sh` script will automatically build both the backend and payment agent images.

## Setup Instructions

### Step 1: Create Environment File

Create a `.env` file in the `src/main/docker` directory with the following variables:

```env
# REQUIRED: Anthropic API Key
ANTHROPIC_API_KEY=your_anthropic_api_key_here

# REQUIRED: MCP Server URL
MCP_SERVER_URL=http://your-mcp-server-url:port

# OPTIONAL: Kafka Configuration
# IMPORTANT: Use 'kafka:9092' for Docker (service name)
#            Use 'localhost:9092' ONLY if running payment agent outside Docker
PAYMENT_AGENT_KAFKA_BROKERS=kafka:9092
PAYMENT_AGENT_KAFKA_TOPIC=payment-issues
PAYMENT_AGENT_KAFKA_GROUP_ID=payment-resolution-agent-group
```

⚠️ **Critical**: Make sure `PAYMENT_AGENT_KAFKA_BROKERS` is set to `kafka:9092` (not `localhost:9092`) when running inside Docker!

### Step 2: Start All Services

From the `src/main/docker` directory:

```bash
# Start all services in detached mode
docker compose -f docker-compose-full.yml up -d

# Or start with logs visible
docker compose -f docker-compose-full.yml up
```

### Step 3: Verify Services

Check that all services are running:

```bash
docker compose -f docker-compose-full.yml ps
```

You should see all three services (kafka, postgresql, payment-agent) with status "Up" or "Running".

## Common Commands

### View Logs

```bash
# View all logs
docker compose -f docker-compose-full.yml logs -f

# View specific service logs
docker compose -f docker-compose-full.yml logs -f payment-agent
docker compose -f docker-compose-full.yml logs -f kafka
docker compose -f docker-compose-full.yml logs -f postgresql
```

### Stop Services

```bash
# Stop all services
docker compose -f docker-compose-full.yml down

# Stop and remove volumes (WARNING: deletes data)
docker compose -f docker-compose-full.yml down -v
```

### Restart Services

```bash
# Restart all services
docker compose -f docker-compose-full.yml restart

# Restart specific service
docker compose -f docker-compose-full.yml restart payment-agent
```

### Rebuild and Restart

```bash
# Rebuild payment-agent and restart
docker compose -f docker-compose-full.yml up -d --build payment-agent
```

## Service Details

### Backend Application

- **Container Name**: `brevy-app`
- **Image**: `brevy-payments:latest`
- **Internal Address**: `app:8080`
- **External Address**: `http://localhost:8080`
- **Profile**: `dev,api-docs`
- **Healthcheck**: `/management/health` endpoint
- **Startup Time**: ~30-60 seconds (includes Liquibase migrations)
- **API Documentation**: `http://localhost:8080/admin/docs`

### Kafka

- **Container Name**: `brevy-kafka`
- **Internal Address**: `kafka:9092` (for services in the same network)
- **External Address**: `localhost:9092` (from host machine)
- **Startup Time**: ~10-15 seconds (no healthcheck - payment agent has built-in retry logic)

### PostgreSQL

- **Container Name**: `brevy-postgresql`
- **Internal Address**: `postgresql:5432`
- **External Address**: `localhost:5432` (from host machine)
- **User**: `brevy-payments`
- **Auth**: Trust mode (development only)
- **Healthcheck**: Runs every 5s

### Payment Agent

- **Container Name**: `brevy-payment-agent`
- **Depends On**: Kafka (service_started) and PostgreSQL (service_healthy)
- **Kafka Connection**: `kafka:9092` (internal) with built-in retry logic (5 retries, 300ms initial delay)
- **Policies**: Mounted from `Brevy Agent/policies.md`
- **Restart Policy**: `unless-stopped`
- **Note**: Payment agent has built-in retry logic for Kafka connections, so it will wait for Kafka to be ready

## Network Architecture

All services communicate through the `brevy-network` Docker bridge network:

```
┌─────────────────────┐
│  Payment Agent      │
│  (brevy-payment-    │
│   agent)            │
└──────┬──────────────┘
       │
       │ brevy-network
       │
   ┌───┴────────┬──────────┐
   │            │          │
┌──┴───┐   ┌───┴───┐   ┌──┴────────┐
│Kafka │   │PostgreSQL │   │Host    │
│:9092 │   │:5432   │   │Machine  │
└──────┘   └────────┘   └───────────┘
```

## Persistent Data

By default, data is not persisted. To enable persistence:

1. Uncomment the volumes section in `docker-compose-full.yml`:

   ```yaml
   volumes:
     postgresql-data:
       driver: local
   ```

2. Uncomment the PostgreSQL volume mount:
   ```yaml
   volumes:
     - postgresql-data:/var/lib/postgresql/data
   ```

## Troubleshooting

### Payment Agent Can't Connect to Kafka

**Symptoms**: Payment agent logs show connection errors like `ECONNREFUSED` to Kafka

**Common Cause**: `.env` file has `PAYMENT_AGENT_KAFKA_BROKERS=localhost:9092` instead of `kafka:9092`

**Solution**:

1. **Check your .env file**: `cat .env | grep KAFKA_BROKERS`
2. **If it says localhost:9092**, change it to `kafka:9092`:
   ```bash
   sed -i.bak 's/localhost:9092/kafka:9092/' .env
   ```
3. **Restart the payment agent**:
   ```bash
   docker compose -f docker-compose-full.yml restart payment-agent
   ```

**Why**: Inside Docker containers, `localhost` refers to the container itself, not the Docker network. Services must use service names like `kafka:9092` to communicate.

**Other checks**:

- Wait 10-15 seconds for Kafka to fully initialize
- Check Kafka logs: `docker compose -f docker-compose-full.yml logs kafka`
- Verify all services are running: `docker compose -f docker-compose-full.yml ps`

### Kafka Takes Too Long to Start

**Symptoms**: Payment agent starts before Kafka is ready

**Solution**:

- This is expected behavior - the payment agent has built-in retry logic
- Kafka typically takes 10-15 seconds to start in KRaft mode
- The payment agent will automatically connect once Kafka is ready
- You can manually wait for Kafka: `./wait-for-kafka.sh 60`

### Missing Environment Variables

**Symptoms**: Payment agent fails to start with missing API key errors

**Solution**:

- Ensure `.env` file exists in `src/main/docker/`
- Verify `ANTHROPIC_API_KEY` and `MCP_SERVER_URL` are set
- Check with: `docker compose -f docker-compose-full.yml config`

### Port Already in Use

**Symptoms**: Error binding to port 5432 or 9092

**Solution**:

- Stop existing PostgreSQL/Kafka instances
- Or modify ports in `docker-compose-full.yml`
- Check with: `lsof -i :5432` and `lsof -i :9092`

### Need to Update Policies

The `policies.md` file is mounted as a volume. Simply edit the file and restart the payment agent:

```bash
# Edit policies.md in Brevy Agent directory
vi "../../../Brevy Agent/policies.md"

# Restart payment agent
docker compose -f docker-compose-full.yml restart payment-agent
```

## Development Workflow

1. **Start the stack**: `docker compose -f docker-compose-full.yml up -d`
2. **Make code changes** in `Brevy Agent/`
3. **Rebuild and deploy**: `docker compose -f docker-compose-full.yml up -d --build payment-agent`
4. **View logs**: `docker compose -f docker-compose-full.yml logs -f payment-agent`
5. **Stop when done**: `docker compose -f docker-compose-full.yml down`

## Production Considerations

⚠️ **This configuration is for development only!**

For production:

- [ ] Use proper PostgreSQL authentication (not trust mode)
- [ ] Configure Kafka security (SSL/SASL)
- [ ] Use proper secrets management (not .env files)
- [ ] Set up proper monitoring and alerting
- [ ] Configure resource limits
- [ ] Use persistent volumes
- [ ] Review and harden network security
- [ ] Enable proper logging and log rotation
- [ ] Set up backups for PostgreSQL
