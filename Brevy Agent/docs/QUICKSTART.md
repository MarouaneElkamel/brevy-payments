# Quick Start Guide

Get the Payment Resolution Agent up and running in 5 minutes.

## Prerequisites

- Node.js 18+ installed
- Anthropic API key
- Kafka instance running (or access to Kafka cluster)
- Brevy MCP server running and accessible

## Step 1: Install Dependencies

```bash
npm install
```

## Step 2: Configure Environment

Copy the example environment file and fill in your values:

```bash
cp .env.example .env
```

Edit `.env`:

```bash
# Required
ANTHROPIC_API_KEY=sk-ant-xxxxx

# Kafka settings (adjust to your setup)
KAFKA_BROKERS=localhost:9092
KAFKA_TOPIC=payment-issues
KAFKA_GROUP_ID=payment-resolution-agent-group
```

## Step 3: Build the Project

```bash
npm run build
```

## Step 4: Test with a Single Issue

Process a single issue to verify everything works:

```bash
npm run process 1
```

This will:
1. Connect to the Brevy MCP server
2. Fetch issue #1 and its context
3. Analyze the issue against policies
4. Calculate confidence and recommend action
5. Print detailed output

**Expected Output:**
```
================================================================================
Processing Issue #1
================================================================================

[Step 1] Gathering context...
[MCP] Gathering context for issue 1...
[MCP] Context gathered: Issue #1, Customer #5, Transaction #12

[... detailed processing output ...]

[Step 5] Routing decision...
Route: AUTO_EXECUTE

✓ Decision executed successfully
```

## Step 5: Start the Daemon

Once you've verified single-issue processing works, start the Kafka consumer:

```bash
npm start
```

**Expected Output:**
```
🚀 Starting Payment Issue Consumer...
   Brokers: localhost:9092
   Topic: payment-issues
   Group ID: payment-resolution-agent-group
✓ Connected to Kafka
✓ Subscribed to topic: payment-issues
✓ Consumer running and ready to process messages

Configuration:
  Auto-execute threshold: ≥90%
  Flag for review threshold: ≥70%
  Human decision threshold: <70%
```

The agent is now running and will automatically process new payment issues as they arrive in the Kafka queue.

## Testing the System

### Publish a Test Message to Kafka

Use a Kafka producer to send a test message:

```bash
# Using kafka-console-producer
echo '{"issueId": 42, "timestamp": "2025-01-14T10:30:00Z", "eventType": "ISSUE_CREATED"}' | \
  kafka-console-producer --broker-list localhost:9092 --topic payment-issues
```

You should see the agent pick up and process the issue immediately.

### Monitor Processing

Watch the console output for:

```
📨 New message received:
   Topic: payment-issues
   Partition: 0
   Offset: 123
   Issue ID: 42
   Event Type: ISSUE_CREATED
   ⚙️  Processing issue #42...

[... detailed processing ...]

📊 Processing Result:
   Issue ID: 42
   Route: AUTO_EXECUTE
   Executed: Yes
   Action: RETRY_PAYMENT
   Confidence: 89.8%
   ✅ Status: Auto-executed (≥90% confidence)
```

## Common Setup Issues

### Issue: "Cannot connect to Kafka"

**Solution:**
1. Verify Kafka is running: `docker ps | grep kafka`
2. Check `KAFKA_BROKERS` in `.env`
3. Test connectivity: `telnet localhost 9092`

### Issue: "Anthropic API authentication failed"

**Solution:**
1. Verify `ANTHROPIC_API_KEY` is set in `.env`
2. Check the key is valid: https://console.anthropic.com/
3. Ensure no extra spaces or quotes in the `.env` file

### Issue: "MCP tool call failed"

**Solution:**
1. Verify Brevy MCP server is running
2. Check the MCP server URL is accessible
3. Verify your Anthropic API key has MCP access enabled

### Issue: "Issue not found" or "Customer not found"

**Solution:**
1. The issue ID might not exist in your database
2. Try with a known valid issue ID
3. Check the Brevy MCP server logs for errors

## Next Steps

1. **Review Policies**: Check `policies.md` matches your business rules
2. **Adjust Thresholds**: Edit `src/types.ts` to tune confidence thresholds
3. **Monitor Performance**: Watch auto-execute rate, flag rate, escalation rate
4. **Customize Weights**: If needed, adjust factor weights in `src/confidence-scorer.ts`

## Production Deployment

### Docker Deployment

Create a `Dockerfile`:

```dockerfile
FROM node:18-alpine

WORKDIR /app

COPY package*.json ./
RUN npm ci --production

COPY . .
RUN npm run build

CMD ["npm", "start"]
```

Build and run:

```bash
docker build -t payment-agent .
docker run -e ANTHROPIC_API_KEY=$ANTHROPIC_API_KEY \
           -e KAFKA_BROKERS=kafka:9092 \
           payment-agent
```

### Kubernetes Deployment

Create a `deployment.yaml`:

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: payment-resolution-agent
spec:
  replicas: 2
  selector:
    matchLabels:
      app: payment-agent
  template:
    metadata:
      labels:
        app: payment-agent
    spec:
      containers:
      - name: payment-agent
        image: payment-agent:latest
        env:
        - name: ANTHROPIC_API_KEY
          valueFrom:
            secretKeyRef:
              name: anthropic-secret
              key: api-key
        - name: KAFKA_BROKERS
          value: "kafka-service:9092"
        - name: KAFKA_TOPIC
          value: "payment-issues"
```

Deploy:

```bash
kubectl apply -f deployment.yaml
```

### Environment-Specific Configuration

**Development:**
```bash
KAFKA_BROKERS=localhost:9092
# Lower thresholds for more aggressive testing
```

**Staging:**
```bash
KAFKA_BROKERS=kafka-staging:9092
# Standard thresholds
```

**Production:**
```bash
KAFKA_BROKERS=kafka-prod-1:9092,kafka-prod-2:9092,kafka-prod-3:9092
# Conservative thresholds (higher) for safety
# Consider multiple replicas for redundancy
```

## Monitoring in Production

Key metrics to track:

1. **Throughput**: Issues processed per minute
2. **Confidence Distribution**: 
   - % in 90-100 (auto-execute)
   - % in 70-89 (flagged)
   - % in 0-69 (human queue)
3. **Accuracy**: 
   - % of auto-executed decisions that were correct
   - % of human overrides
4. **Latency**: Time from Kafka message to decision
5. **Error Rate**: Failed processing attempts

### Sample Monitoring Dashboard (Grafana)

```sql
-- Auto-execute rate
SELECT 
  COUNT(CASE WHEN confidence >= 0.90 THEN 1 END) * 100.0 / COUNT(*) as auto_rate
FROM decisions 
WHERE created_at > NOW() - INTERVAL '1 hour';

-- Average confidence by issue type
SELECT 
  issue_type,
  AVG(confidence) as avg_confidence,
  COUNT(*) as count
FROM decisions
GROUP BY issue_type;

-- Human override rate
SELECT 
  COUNT(CASE WHEN is_human_override THEN 1 END) * 100.0 / COUNT(*) as override_rate
FROM decisions
WHERE confidence >= 0.70;
```

## Getting Help

- **Documentation**: See README.md for full details
- **Confidence Design**: See CONFIDENCE_DESIGN.md for scoring details
- **Policies**: Review policies.md for business rules
- **Issues**: Open a GitHub issue for bugs or questions

## Success Checklist

- [ ] Dependencies installed
- [ ] Environment configured (`.env`)
- [ ] Project builds successfully
- [ ] Single issue test passes
- [ ] Kafka consumer connects and runs
- [ ] Test message processes correctly
- [ ] Monitoring/logging in place
- [ ] Production deployment planned

You're ready to go! 🚀
