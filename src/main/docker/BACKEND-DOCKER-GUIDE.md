# Backend Application - Docker Guide

This guide explains how to run the Spring Boot backend application in Docker with the `dev` profile, matching the behavior of `./mvnw` local development.

## Overview

The backend application runs in Docker with:

- **Profile**: `dev,api-docs` (same as local development)
- **Port**: `8080` (exposed to host)
- **Database**: PostgreSQL (in Docker network)
- **Kafka**: Apache Kafka (in Docker network)
- **Hot Reload**: Not supported (rebuild required for changes)

## Quick Start

### Option 1: Start Everything (Recommended)

```bash
cd src/main/docker
./start-all.sh
```

This starts:

- Backend Application (dev profile)
- PostgreSQL
- Kafka
- Payment Agent

### Option 2: Build and Start Manually

```bash
# Build the Docker image
./mvnw -ntp verify -DskipTests jib:dockerBuild

# Start services
cd src/main/docker
docker compose -f docker-compose-full.yml up -d
```

## Backend Configuration

### Environment Variables

The backend runs with these environment variables:

```yaml
_JAVA_OPTIONS: -Xmx512m -Xms256m
SPRING_PROFILES_ACTIVE: dev,api-docs
SPRING_DATASOURCE_URL: jdbc:postgresql://postgresql:5432/brevy-payments
SPRING_LIQUIBASE_URL: jdbc:postgresql://postgresql:5432/brevy-payments
SPRING_CLOUD_STREAM_KAFKA_BINDER_BROKERS: kafka:9092
SPRING_DOCKER_COMPOSE_ENABLED: false # Disable Docker Compose integration (services already managed)
JHIPSTER_SLEEP: 10 # Wait 10s before starting to ensure DB is ready
```

### Profile: dev

The `dev` profile provides:

- **Debug Logging**: ROOT=DEBUG, SQL logging enabled
- **Liquibase**: Runs with `dev,faker` contexts (loads sample data)
- **CORS**: Enabled for localhost:9000, localhost:8100
- **API Documentation**: Available at `/admin/docs`
- **Hot Reload**: Not supported in Docker (use local `./mvnw` for hot reload)
- **DevTools**: Disabled in containerized environment

### Differences from Local Development

| Feature     | Local (./mvnw)    | Docker (dev profile)     |
| ----------- | ----------------- | ------------------------ |
| Profile     | dev               | dev,api-docs             |
| Database    | localhost:5432    | postgresql:5432          |
| Kafka       | localhost:9092    | kafka:9092               |
| Hot Reload  | ✅ Yes (DevTools) | ❌ No (rebuild required) |
| Port        | 8080              | 8080                     |
| Sample Data | ✅ Loaded         | ✅ Loaded                |
| API Docs    | ✅ Available      | ✅ Available             |

## Development Workflow

### Making Code Changes

When you make changes to the backend code:

1. **Rebuild the Docker image**:

   ```bash
   cd src/main/docker
   ./rebuild-backend.sh
   ```

2. **Or rebuild manually**:
   ```bash
   ./mvnw -ntp clean package -DskipTests jib:dockerBuild
   cd src/main/docker
   docker compose -f docker-compose-full.yml up -d --no-deps app
   ```

### View Logs

```bash
# All backend logs
cd src/main/docker
docker compose -f docker-compose-full.yml logs -f app

# Last 100 lines
docker compose -f docker-compose-full.yml logs --tail=100 app
```

### Access the Application

- **Frontend**: http://localhost:8080
- **API Documentation**: http://localhost:8080/admin/docs
- **Health Check**: http://localhost:8080/management/health
- **Metrics**: http://localhost:8080/management/prometheus
- **Environment**: http://localhost:8080/management/env

### Database Access

The backend connects to PostgreSQL in the Docker network:

```bash
# Access PostgreSQL from host
psql -h localhost -p 5432 -U brevy-payments brevy-payments

# Or use Docker
docker exec -it brevy-postgresql psql -U brevy-payments
```

### Kafka Integration

The backend connects to Kafka at `kafka:9092` (internal Docker network).

Check Kafka topics:

```bash
docker exec -it brevy-kafka kafka-topics.sh --bootstrap-server localhost:9092 --list
```

## Image Build Process

The backend uses **Jib** (Java Image Builder) which:

1. Creates optimized Docker layers
2. Doesn't require a Dockerfile
3. Builds directly to Docker daemon
4. Produces image: `brevy-payments:latest`

### Build Command

```bash
./mvnw -ntp -DskipTests package jib:dockerBuild
```

### Build Options

```bash
# Build and skip tests (recommended for quick iterations)
./mvnw -ntp -DskipTests package jib:dockerBuild

# Build with tests
./mvnw -ntp package jib:dockerBuild

# Clean build (when you need a fresh start)
./mvnw -ntp clean package -DskipTests jib:dockerBuild

# Build to registry (not Docker daemon)
./mvnw -ntp -DskipTests package jib:build

# Just compile and build image (fastest)
./mvnw -ntp -DskipTests jib:dockerBuild
```

## Healthcheck

The backend has a healthcheck configured:

```yaml
healthcheck:
  test: curl -f http://localhost:8080/management/health
  interval: 10s
  timeout: 5s
  retries: 40
  start_period: 60s
```

This allows Docker to know when the backend is ready. The health endpoint checks:

- Database connectivity
- Disk space
- Application status

## Startup Sequence

1. **PostgreSQL starts** (~5s to healthy)
2. **Kafka starts** (~10-15s)
3. **Backend starts**:
   - JVM initialization (~5s)
   - Spring Boot startup (~10s)
   - Liquibase migrations (~10-30s depending on database state)
   - Application ready (~30-60s total)

## Troubleshooting

### Backend Not Starting

**Check logs**:

```bash
cd src/main/docker
docker compose -f docker-compose-full.yml logs app
```

**Common issues**:

- **Docker Compose integration error** (`services.yml must exist`)
  - **Solution**: Set `SPRING_DOCKER_COMPOSE_ENABLED=false` in environment (already configured)
- PostgreSQL not ready → Wait longer, backend will retry
- Port 8080 in use → Stop local backend (`lsof -i :8080`)
- Out of memory → Increase `-Xmx` in docker-compose-full.yml

### Database Connection Issues

**Check PostgreSQL**:

```bash
docker compose -f docker-compose-full.yml ps postgresql
```

**Test connection**:

```bash
docker exec brevy-app curl -f http://localhost:8080/management/health/db
```

### Liquibase Errors

If Liquibase fails:

```bash
# Check database state
docker exec -it brevy-postgresql psql -U brevy-payments -c "SELECT * FROM databasechangelog ORDER BY dateexecuted DESC LIMIT 5;"

# Reset database (WARNING: deletes all data)
docker compose -f docker-compose-full.yml down -v
docker compose -f docker-compose-full.yml up -d
```

### Hot Reload Not Working

Hot reload is **not supported** in Docker. For development with hot reload:

**Option 1**: Run backend locally

```bash
# Stop Docker backend
docker compose -f docker-compose-full.yml stop app

# Run locally (hot reload enabled)
./mvnw

# Backend connects to Docker PostgreSQL and Kafka
```

**Option 2**: Use Docker for full stack testing

```bash
# Make changes, rebuild, and restart
./src/main/docker/rebuild-backend.sh
```

### Application Slow to Start

The backend takes 30-60s to start due to:

1. Spring Boot initialization
2. Liquibase database migrations
3. Connection pool setup
4. Bean initialization

To speed up:

- Use `JHIPSTER_SLEEP=0` (if database is definitely ready)
- Skip Liquibase: `SPRING_LIQUIBASE_ENABLED=false` (not recommended)
- Increase resources: Adjust `-Xmx512m` to `-Xmx1024m`

## Comparing Profiles

### dev vs prod

| Aspect      | dev         | prod      |
| ----------- | ----------- | --------- |
| Logging     | DEBUG       | INFO/WARN |
| CORS        | Enabled     | Disabled  |
| Sample Data | Yes (faker) | No        |
| SQL Logging | Yes         | No        |
| Caching     | Short TTL   | Optimized |
| Security    | Relaxed     | Strict    |

### Running with prod profile

The `app.yml` file runs with `prod` profile:

```bash
docker compose -f app.yml up -d
```

But `docker-compose-full.yml` uses `dev` profile for development.

## Advanced Configuration

### Custom Environment Variables

Edit `.env` or add to `docker-compose-full.yml`:

```yaml
environment:
  - SPRING_PROFILES_ACTIVE=dev,api-docs,custom
  - LOGGING_LEVEL_COM_BREVY_PAYMENTS=TRACE
  - SPRING_JPA_SHOW_SQL=true
```

### Resource Limits

Add to the `app` service:

```yaml
deploy:
  resources:
    limits:
      cpus: '2'
      memory: 1G
    reservations:
      cpus: '1'
      memory: 512M
```

### Volume Mounting (for logs)

```yaml
volumes:
  - ./logs:/tmp/logs
```

## Performance Tips

1. **Increase JVM Heap**: Change `-Xmx512m` to `-Xmx1024m`
2. **Use Build Cache**: Don't use `clean` every time
3. **Skip Tests**: Use `-DskipTests` for faster builds
4. **Parallel Builds**: Add `-T 1C` to Maven command
5. **Use Local Maven Cache**: Ensure `~/.m2` is accessible

## Integration with Other Services

### Payment Agent

The payment agent consumes from the same Kafka instance:

- Backend produces payment issues → `payment-issues` topic
- Agent consumes from → `payment-issues` topic
- Agent calls MCP server for resolutions

### Frontend

The React frontend is served by the backend at `http://localhost:8080`.

To develop frontend separately:

```bash
npm start  # Runs on localhost:9060 with proxy to backend
```

## Scripts Reference

| Script               | Purpose                          |
| -------------------- | -------------------------------- |
| `start-all.sh`       | Build and start all services     |
| `stop-all.sh`        | Stop all services                |
| `rebuild-backend.sh` | Rebuild and restart only backend |
| `logs.sh app`        | View backend logs                |

## See Also

- [Docker Compose Full Setup](DOCKER-COMPOSE-FULL-SETUP.md)
- [Kafka Healthcheck Fix](KAFKA-HEALTHCHECK-FIX.md)
- [Main README](README.md)
- [JHipster Documentation](https://www.jhipster.tech/)
