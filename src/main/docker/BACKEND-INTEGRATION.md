# Backend Integration Summary

## What Was Added

The Spring Boot backend application has been integrated into the `docker-compose-full.yml` configuration, allowing you to run the entire stack (Backend + Kafka + PostgreSQL + Payment Agent) with a single command.

## Changes Made

### 1. Updated docker-compose-full.yml

Added the `app` service with:

- **Image**: `brevy-payments:latest` (built using Jib)
- **Profile**: `dev,api-docs` (same as local `./mvnw` development)
- **Dependencies**: Waits for PostgreSQL (healthy) and Kafka (started)
- **Port**: `8080` exposed to localhost
- **Healthcheck**: Monitors `/management/health` endpoint
- **Environment**: Configured to use Docker network services

### 2. Updated start-all.sh

Modified the startup script to:

- Build the backend image using `./mvnw jib:dockerBuild`
- Wait for backend to become healthy (~30-60s)
- Display backend URLs after startup

### 3. Created rebuild-backend.sh

New convenience script that:

- Rebuilds the backend Docker image
- Restarts only the backend container
- Waits for it to become healthy
- Shows status and logs

### 4. Updated Documentation

- **DOCKER-COMPOSE-FULL-SETUP.md**: Added backend service details
- **README.md**: Updated with backend information and new script
- **BACKEND-DOCKER-GUIDE.md**: Comprehensive guide for backend in Docker

## Service Configuration

### Backend Service Details

```yaml
app:
  image: brevy-payments:latest
  container_name: brevy-app
  ports:
    - 127.0.0.1:8080:8080
  environment:
    - SPRING_PROFILES_ACTIVE=dev,api-docs
    - SPRING_DATASOURCE_URL=jdbc:postgresql://postgresql:5432/brevy-payments
    - SPRING_CLOUD_STREAM_KAFKA_BINDER_BROKERS=kafka:9092
  depends_on:
    - postgresql (service_healthy)
    - kafka (service_started)
```

## Usage

### Start Everything

```bash
cd src/main/docker
./start-all.sh
```

This will:

1. Build backend image (`./mvnw jib:dockerBuild`)
2. Build payment agent image if needed
3. Start all services (Backend, Kafka, PostgreSQL, Payment Agent)
4. Wait for all services to be ready
5. Display URLs and status

### Access the Backend

- **Application**: http://localhost:8080
- **API Docs**: http://localhost:8080/admin/docs
- **Health Check**: http://localhost:8080/management/health
- **Metrics**: http://localhost:8080/management/prometheus

### Rebuild After Code Changes

```bash
cd src/main/docker
./rebuild-backend.sh
```

Or manually:

```bash
./mvnw -ntp clean package -DskipTests jib:dockerBuild
cd src/main/docker
docker compose -f docker-compose-full.yml up -d --no-deps app
```

### View Logs

```bash
cd src/main/docker
./logs.sh app
```

## Startup Sequence

The complete startup sequence is now:

1. **PostgreSQL** starts (~5s to healthy)
2. **Kafka** starts (~10-15s)
3. **Backend App** starts:
   - Waits for PostgreSQL healthy
   - Waits for Kafka started
   - JVM initialization (~5s)
   - Spring Boot startup (~10s)
   - Liquibase migrations (~10-30s)
   - Total: ~30-60s to healthy
4. **Payment Agent** starts:
   - Waits for PostgreSQL healthy
   - Waits for Kafka started
   - Connects to Kafka with retry logic
   - Total: ~5-10s

**Total Stack Startup**: ~60-90 seconds

## Development Workflow

### Option 1: Full Docker Stack

Best for testing the complete system:

```bash
# Start everything
cd src/main/docker
./start-all.sh

# Make changes to backend
# ... edit code ...

# Rebuild and restart backend
./rebuild-backend.sh

# View logs
./logs.sh app
```

### Option 2: Backend Local, Services in Docker

Best for active backend development with hot reload:

```bash
# Start only infrastructure
cd src/main/docker
docker compose -f docker-compose-full.yml up -d postgresql kafka payment-agent

# Run backend locally (hot reload enabled)
cd ../../..
./mvnw

# Backend connects to Docker PostgreSQL and Kafka
```

Backend will automatically connect to:

- PostgreSQL at `localhost:5432` (mapped from Docker)
- Kafka at `localhost:9092` (mapped from Docker)

### Option 3: Everything Local

For maximum development speed:

```bash
# Start PostgreSQL and Kafka only
cd src/main/docker
docker compose -f docker-compose-full.yml up -d postgresql kafka

# Run backend locally
./mvnw

# Run payment agent locally (from Brevy Agent directory)
cd "Brevy Agent"
npm start
```

## Comparison: Docker vs Local

| Aspect         | Docker (dev profile) | Local (./mvnw)    |
| -------------- | -------------------- | ----------------- |
| Profile        | dev,api-docs         | dev               |
| Startup Time   | 30-60s               | 15-30s            |
| Hot Reload     | ❌ No                | ✅ Yes (DevTools) |
| Isolation      | ✅ Full              | ❌ Shared host    |
| Database       | postgresql:5432      | localhost:5432    |
| Kafka          | kafka:9092           | localhost:9092    |
| Port Conflicts | ❌ Isolated          | ✅ Possible       |
| Resource Usage | Higher (containers)  | Lower (direct)    |
| Consistency    | ✅ Same everywhere   | ⚠️ Env-dependent  |

## Benefits of Docker Backend

1. **Complete Stack**: One command starts everything
2. **Consistency**: Same environment for all developers
3. **Isolation**: No port conflicts or version issues
4. **Easy Testing**: Test full integration easily
5. **Production-like**: Closer to production setup
6. **CI/CD Ready**: Same containers for testing and deployment

## Trade-offs

1. **Slower Rebuild**: Must rebuild image for code changes (~30s)
2. **No Hot Reload**: Can't use Spring DevTools hot reload
3. **More Resources**: Runs full JVM in container
4. **Debugging**: Slightly more complex to debug

## Recommendations

### For Active Backend Development

→ Use **Local Backend** with Docker services (Option 2)

### For Integration Testing

→ Use **Full Docker Stack** (Option 1)

### For Payment Agent Development

→ Use **Full Docker Stack** or **Local Agent** with Docker backend

### For Frontend Development

→ Either option works, frontend proxies to backend

## Network Architecture

```
                    brevy-network
    ┌──────────────────────────────────────────┐
    │                                          │
    │  ┌─────────────────┐  ┌──────────────┐ │
    │  │  Backend App    │  │ Payment Agent│ │
    │  │  (Spring Boot)  │  │ (AI Agent)   │ │
    │  │  dev profile    │  │              │ │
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
              │           │
              │ :8080 ────┼──> Backend
              │ :5432 ────┼──> PostgreSQL
              │ :9092 ────┼──> Kafka
              └───────────┘
```

All services communicate internally using service names:

- Backend → PostgreSQL: `postgresql:5432`
- Backend → Kafka: `kafka:9092`
- Payment Agent → Kafka: `kafka:9092`
- Payment Agent → PostgreSQL: `postgresql:5432`

## Environment Variables

The backend uses these key environment variables:

```bash
# Java Options
_JAVA_OPTIONS=-Xmx512m -Xms256m

# Spring Profile
SPRING_PROFILES_ACTIVE=dev,api-docs

# Database
SPRING_DATASOURCE_URL=jdbc:postgresql://postgresql:5432/brevy-payments
SPRING_LIQUIBASE_URL=jdbc:postgresql://postgresql:5432/brevy-payments

# Kafka
SPRING_CLOUD_STREAM_KAFKA_BINDER_BROKERS=kafka:9092

# Docker Compose
SPRING_DOCKER_COMPOSE_ENABLED=false  # Disable (services already managed)

# Startup
JHIPSTER_SLEEP=10  # Wait 10s for database
```

## Files Modified/Created

### Modified

- `docker-compose-full.yml` - Added app service
- `start-all.sh` - Added backend build and wait logic
- `DOCKER-COMPOSE-FULL-SETUP.md` - Updated with backend details
- `README.md` - Updated service list and commands

### Created

- `rebuild-backend.sh` - Rebuild backend convenience script
- `BACKEND-DOCKER-GUIDE.md` - Comprehensive backend guide
- `BACKEND-INTEGRATION.md` - This file

## Troubleshooting

### Backend Won't Start

**Check image exists**:

```bash
docker images | grep brevy-payments
```

**Rebuild if needed**:

```bash
./mvnw -ntp clean package -DskipTests jib:dockerBuild
```

### Backend Stuck in Starting

**Check healthcheck**:

```bash
docker inspect brevy-app | grep -A 10 Health
```

**View logs**:

```bash
docker logs brevy-app
```

### Database Connection Failed

**Verify PostgreSQL is healthy**:

```bash
docker compose -f docker-compose-full.yml ps postgresql
```

**Check environment variables**:

```bash
docker exec brevy-app env | grep SPRING_DATASOURCE
```

### Port 8080 Already in Use

**Find what's using it**:

```bash
lsof -i :8080
```

**Stop local backend**:

```bash
# If running ./mvnw
pkill -f "spring-boot:run"
```

## Next Steps

With the backend in Docker, you can:

1. ✅ Start entire stack with one command
2. ✅ Test full integration easily
3. ✅ Share consistent environment
4. ✅ Deploy same containers to staging/production
5. ✅ Add monitoring (Prometheus/Grafana)
6. ✅ Scale services independently

## See Also

- [Docker Compose Full Setup](DOCKER-COMPOSE-FULL-SETUP.md) - Complete setup guide
- [Backend Docker Guide](BACKEND-DOCKER-GUIDE.md) - Backend-specific documentation
- [Kafka Healthcheck Fix](KAFKA-HEALTHCHECK-FIX.md) - Kafka configuration details
- [Main README](README.md) - Quick reference
