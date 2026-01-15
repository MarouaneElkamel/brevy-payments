# Kafka Integration Guide for Backend Team

## Overview

The Payment Resolution Agent consumes payment issue events from Kafka to automatically analyze and resolve payment issues. This document provides the integration specifications for the backend team to publish events that the agent will process.

---

## Kafka Configuration

### Topic Details

**Topic Name**: `payment-issues` (configurable via `KAFKA_TOPIC` env var)

**Partition Strategy**: Recommended to partition by `customerId` to maintain ordering for customer-specific issues

**Retention**: Recommended 7 days minimum

**Replication Factor**: 3 (for production)

---

## Message Format

### Message Structure

```json
{
  "issueId": 123,
  "timestamp": "2026-01-15T10:30:00Z",
  "eventType": "ISSUE_CREATED"
}
```

### Field Specifications

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `issueId` | integer | Yes | The unique ID of the issue in your database |
| `timestamp` | string (ISO 8601) | Yes | When the event occurred |
| `eventType` | string | Yes | Must be `"ISSUE_CREATED"` or `"ISSUE_UPDATED"` |

### Event Types

- **`ISSUE_CREATED`**: Publish when a new payment issue is created
- **`ISSUE_UPDATED`**: Publish when an existing issue is updated (optional - for re-analysis)

---

## When to Publish Events

### Trigger Scenarios

Publish a Kafka message whenever:

1. **Payment Declined**: A payment fails (insufficient funds, expired card, etc.)
2. **Missed Installment**: Customer misses an installment payment
3. **Dispute Filed**: Customer files a chargeback or dispute
4. **Refund Requested**: Customer requests a refund

### Important Notes

- ✅ **Publish immediately** after creating the issue in your database
- ✅ **Ensure the issue exists** in the database before publishing (the agent will query it via MCP)
- ✅ **Include all related data**: Make sure customer and transaction data are available via your MCP endpoints
- ❌ **Don't publish** for issues that are already resolved or closed

---

## Message Examples

### Example 1: Declined Payment (Insufficient Funds)

```json
{
  "issueId": 42,
  "timestamp": "2026-01-15T14:22:31Z",
  "eventType": "ISSUE_CREATED"
}
```

### Example 2: Missed Installment

```json
{
  "issueId": 89,
  "timestamp": "2026-01-15T09:15:00Z",
  "eventType": "ISSUE_CREATED"
}
```

### Example 3: Dispute

```json
{
  "issueId": 156,
  "timestamp": "2026-01-15T16:45:22Z",
  "eventType": "ISSUE_CREATED"
}
```

---

## Publishing Code Examples

### Node.js (KafkaJS)

```javascript
const { Kafka } = require('kafkajs');

const kafka = new Kafka({
  clientId: 'brevy-backend',
  brokers: ['kafka1:9092', 'kafka2:9092']
});

const producer = kafka.producer();

async function publishPaymentIssue(issueId) {
  await producer.connect();
  
  await producer.send({
    topic: 'payment-issues',
    messages: [{
      key: issueId.toString(), // Optional: for partition assignment
      value: JSON.stringify({
        issueId: issueId,
        timestamp: new Date().toISOString(),
        eventType: 'ISSUE_CREATED'
      })
    }]
  });
  
  console.log(`Published issue ${issueId} to Kafka`);
}
```

### Java (Spring Kafka)

```java
@Service
public class PaymentIssuePublisher {
    
    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;
    
    public void publishIssue(Long issueId) {
        Map<String, Object> message = Map.of(
            "issueId", issueId,
            "timestamp", Instant.now().toString(),
            "eventType", "ISSUE_CREATED"
        );
        
        String json = new ObjectMapper().writeValueAsString(message);
        kafkaTemplate.send("payment-issues", issueId.toString(), json);
        
        log.info("Published issue {} to Kafka", issueId);
    }
}
```

### Python (kafka-python)

```python
from kafka import KafkaProducer
import json
from datetime import datetime

producer = KafkaProducer(
    bootstrap_servers=['kafka1:9092', 'kafka2:9092'],
    value_serializer=lambda v: json.dumps(v).encode('utf-8')
)

def publish_payment_issue(issue_id):
    message = {
        'issueId': issue_id,
        'timestamp': datetime.utcnow().isoformat() + 'Z',
        'eventType': 'ISSUE_CREATED'
    }
    
    producer.send('payment-issues', value=message, key=str(issue_id).encode('utf-8'))
    producer.flush()
    
    print(f"Published issue {issue_id} to Kafka")
```

---

## Integration Checklist

### Backend Implementation Steps

- [ ] **1. Set up Kafka producer** in your application
- [ ] **2. Create topic** `payment-issues` in your Kafka cluster
- [ ] **3. Add publishing logic** to issue creation flow
- [ ] **4. Test with sample messages** (see testing section below)
- [ ] **5. Monitor** that messages are being consumed
- [ ] **6. Configure alerts** for publishing failures

### Required MCP Endpoints

Ensure your MCP server exposes these tools (the agent will call them):

- ✅ `getIssueById` - Fetch issue details
- ✅ `getCustomerById` - Fetch customer details
- ✅ `getTransactionById` - Fetch transaction details
- ✅ `updateIssueAiRecommendation` - Update AI analysis fields
- ✅ `updateIssueStatus` - Update issue status
- ✅ `createDecision` - Create decision records
- ✅ `resolveIssue` - Mark issue as resolved

---

## Testing

### 1. Manual Testing with Kafka Console Producer

```bash
# Connect to your Kafka cluster
kafka-console-producer --broker-list localhost:9092 --topic payment-issues

# Then type this message and press Enter:
{"issueId": 1, "timestamp": "2026-01-15T10:00:00Z", "eventType": "ISSUE_CREATED"}
```

### 2. Verify Agent Processing

Check the agent logs for:

```
📨 New message received:
   Topic: payment-issues
   Partition: 0
   Offset: 123
   Issue ID: 1
   Event Type: ISSUE_CREATED
   ⚙️  Processing issue #1...
```

### 3. Verify Database Updates

After the agent processes an issue, check that these fields are updated:

```sql
SELECT 
  id,
  status,
  aiRecommendation,
  aiConfidence,
  aiReasoning,
  updatedAt
FROM issues 
WHERE id = 1;
```

Expected result:
- `aiRecommendation`: AUTO_RESOLVE | HUMAN_REVIEW | ESCALATE
- `aiConfidence`: 0.0 - 1.0 (e.g., 0.85)
- `aiReasoning`: Text explanation of the decision
- `status`: Updated based on confidence level

---

## Monitoring & Observability

### Key Metrics to Track

1. **Messages Published**: Count of Kafka messages sent
2. **Publishing Failures**: Failed sends to Kafka
3. **Message Lag**: Time between issue creation and Kafka publish
4. **Agent Processing**: Monitor that messages are consumed

### Recommended Dashboards

```
┌─────────────────────────────────────┐
│  Payment Issues - Kafka Metrics    │
├─────────────────────────────────────┤
│  Messages Published (last hour)    │
│  ████████████████████  1,234       │
│                                     │
│  Publishing Errors (last hour)     │
│  █  2                              │
│                                     │
│  Average Publish Latency           │
│  ██████  45ms                      │
└─────────────────────────────────────┘
```

---

## Error Handling

### Publishing Failures

If Kafka publishing fails:

1. **Log the error** with issue ID and details
2. **Retry** with exponential backoff (3 attempts)
3. **Alert** operations team if retries fail
4. **Fallback**: Queue issue for manual review

### Example Error Handler

```javascript
async function publishWithRetry(issueId, maxRetries = 3) {
  for (let attempt = 1; attempt <= maxRetries; attempt++) {
    try {
      await publishPaymentIssue(issueId);
      return; // Success
    } catch (error) {
      console.error(`Attempt ${attempt} failed:`, error);
      
      if (attempt === maxRetries) {
        // Final failure - alert and fallback
        await alertOpsTeam(`Failed to publish issue ${issueId} after ${maxRetries} attempts`);
        await queueForManualReview(issueId);
        throw error;
      }
      
      // Wait before retry (exponential backoff)
      await sleep(Math.pow(2, attempt) * 1000);
    }
  }
}
```

---

## Agent Processing Flow

### What Happens After You Publish

```
1. Backend publishes to Kafka
   ↓
2. Agent receives message
   ↓
3. Agent fetches issue/customer/transaction via MCP
   ↓
4. Agent analyzes against policies.md
   ↓
5. Agent calculates confidence score
   ↓
6. Agent routes decision:
   - ≥90%: Auto-execute
   - 70-89%: Execute + flag for review
   - <70%: Queue for human
   ↓
7. Agent updates database via MCP:
   - Sets aiRecommendation, aiConfidence, aiReasoning
   - Creates decision record
   - Updates issue status
   - May resolve issue (if auto-executed)
```

---

## Environment Variables

### Agent Configuration

The agent uses these environment variables (no changes needed on your side):

```bash
ANTHROPIC_API_KEY=sk-ant-...          # AI model access
MCP_SERVER_URL=https://your-mcp.com  # Your MCP endpoint
KAFKA_BROKERS=kafka1:9092,kafka2:9092 # Kafka cluster
KAFKA_TOPIC=payment-issues            # Topic name
KAFKA_GROUP_ID=payment-agent-group    # Consumer group
```

---

## Support & Questions

### Contact

- **Technical Lead**: [Your Name]
- **Slack Channel**: #payment-resolution-agent
- **Documentation**: `/docs/payment-resolution-agent`

### Common Issues

**Q: Agent isn't processing messages**
- Verify Kafka connectivity
- Check consumer group lag
- Ensure MCP server is accessible
- Check agent logs

**Q: Issues not found in database**
- Ensure issue is created before publishing
- Verify issueId matches database ID
- Check MCP endpoint is returning data

**Q: Agent making wrong decisions**
- Review `policies.md` for policy rules
- Check confidence score breakdown in logs
- Verify customer/transaction data is complete

---

## Next Steps

1. **Review** this integration guide with your team
2. **Set up** Kafka producer in your application
3. **Test** with a few sample issues
4. **Monitor** the integration for 24-48 hours
5. **Scale** to all payment issues

**Ready to integrate? Let's schedule a technical sync!**
