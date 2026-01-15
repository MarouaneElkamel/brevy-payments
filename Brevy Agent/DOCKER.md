# Docker Setup

Run the Payment Resolution Agent in Docker, connecting to your existing Kafka!

## Prerequisites

- Docker and Docker Compose installed
- Kafka running on your host machine (port 9092)
- MCP Server accessible from Docker

## Quick Start

### 1. Make sure Kafka is running

```bash
# Check if Kafka is running on localhost:9092
kafka-topics --list --bootstrap-server localhost:9092
```

### 2. Create `.env` file

```bash
cp .env.example .env
```

Edit `.env` and add your credentials:

```env
ANTHROPIC_API_KEY=your_anthropic_api_key_here
MCP_SERVER_URL=https://your-mcp-server-url/api/mcp

# Note: The agent uses host.docker.internal:9092 by default
# This allows Docker to access Kafka running on your host machine
# You don't need to set PAYMENT_AGENT_KAFKA_BROKERS unless using different settings
```

### 3. Start the Agent

```bash
docker-compose up
```

That's it! The command will:
- ✅ Build the Payment Agent
- ✅ Connect to your existing Kafka on localhost:9092
- ✅ Start processing messages
- ✅ Show all logs in real-time

### 3. Stop Everything

```bash
docker-compose down
```

## Commands

### Start in background (detached mode)
```bash
docker-compose up -d
```

### View logs
```bash
# All services
docker-compose logs -f

# Just the agent
docker-compose logs -f payment-agent

# Just Kafka
docker-compose logs -f kafka
```

### Restart agent after code changes
```bash
docker-compose up -d --build payment-agent
```

### Test by publishing a message
```bash
# From your host machine (where Kafka is running)
echo '{"issueId": 1, "timestamp": "2026-01-15T10:30:00Z", "eventType": "ISSUE_CREATED"}' | \
  kafka-console-producer --broker-list localhost:9092 --topic payment-issues
```

### Check consumer group status
```bash
# From your host machine
kafka-consumer-groups --bootstrap-server localhost:9092 \
  --group payment-resolution-agent-group \
  --describe
```

## Architecture

```
┌────────────────────────────────────────────────────────┐
│                   Host Machine                         │
│                                                        │
│  ┌────────────────┐                                    │
│  │ Kafka          │                                    │
│  │ localhost:9092 │                                    │
│  └────────┬───────┘                                    │
│           │                                            │
│           │ host.docker.internal:9092                  │
│           │                                            │
│           ▼                                            │
│  ┌─────────────────────────────────────┐              │
│  │  Docker Container                   │              │
│  │  ┌───────────────────────────────┐  │              │
│  │  │   Payment Resolution Agent    │  │              │
│  │  └────────────┬──────────────────┘  │              │
│  └───────────────┼──────────────────────┘              │
│                  │                                     │
└──────────────────┼─────────────────────────────────────┘
                   │
                   ▼ https
            ┌─────────────┐
            │ MCP Server  │
            │ (external)  │
            └─────────────┘
```

## How It Works

1. **Kafka** runs on your host machine at `localhost:9092`
2. **Docker container** uses `host.docker.internal:9092` to connect to host's Kafka
3. **Agent** consumes messages from Kafka and processes them
4. **MCP Server** is accessed via HTTPS for issue data and updates

## Configuration

### Payment Agent (docker-compose.yml)
- **Host access**: `host.docker.internal` (Docker's special DNS to reach host)
- **Kafka brokers**: `host.docker.internal:9092` (your host's Kafka)
- **Consumer group**: `payment-resolution-agent-group`
- **Restart policy**: `unless-stopped`
- **Policies**: Mounted from `./policies.md` (editable without rebuild)

## Development Workflow

### 1. Update code
Edit your TypeScript files normally.

### 2. Rebuild and restart
```bash
docker-compose up -d --build payment-agent
```

### 3. Watch logs
```bash
docker-compose logs -f payment-agent
```

### 4. Update policies
Just edit `policies.md` - no rebuild needed! Restart the agent:
```bash
docker-compose restart payment-agent
```

## Troubleshooting

### Agent can't connect to Kafka
```bash
# 1. Check Kafka is running on host
kafka-topics --list --bootstrap-server localhost:9092

# 2. Check agent logs for connection errors
docker-compose logs payment-agent | grep -i kafka

# 3. Verify PAYMENT_AGENT_KAFKA_BROKERS in .env
cat .env | grep KAFKA_BROKERS
```

### Can't see logs
```bash
# View real-time logs
docker-compose logs -f payment-agent

# View last 100 lines
docker-compose logs --tail=100 payment-agent
```

### Agent keeps restarting
```bash
# Check agent logs for errors
docker-compose logs payment-agent | grep -i error

# Common issues:
# - Missing ANTHROPIC_API_KEY in .env
# - Invalid MCP_SERVER_URL in .env
# - Kafka not ready (wait 10 seconds after starting)
```

### Reset everything
```bash
# Stop and remove all containers, networks, volumes
docker-compose down -v

# Start fresh
docker-compose up
```

## Production Deployment

For production, update `docker-compose.yml`:

1. **Use external Kafka**: Update `PAYMENT_AGENT_KAFKA_BROKERS`
2. **Set resource limits**:
   ```yaml
   payment-agent:
     deploy:
       resources:
         limits:
           cpus: '1'
           memory: 1G
   ```
3. **Use secrets management** instead of .env file
4. **Configure proper logging** driver
5. **Set up monitoring** and health checks

## Environment Variables

| Variable | Required | Default | Description |
|----------|----------|---------|-------------|
| `ANTHROPIC_API_KEY` | ✅ Yes | - | Your Anthropic API key |
| `MCP_SERVER_URL` | ✅ Yes | - | URL to your MCP server |
| `PAYMENT_AGENT_KAFKA_BROKERS` | No | `kafka:29092` | Kafka broker addresses |
| `PAYMENT_AGENT_KAFKA_TOPIC` | No | `payment-issues` | Kafka topic name |
| `PAYMENT_AGENT_KAFKA_GROUP_ID` | No | `payment-resolution-agent-group` | Consumer group ID |

## Notes

- The agent uses a multi-stage Docker build for smaller image size
- Runs as non-root user for security
- Policies are mounted as read-only volume
- Logs are automatically rotated (max 10MB, 3 files)
- Health checks ensure Kafka is ready before starting agent
