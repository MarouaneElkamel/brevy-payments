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

| Field       | Type              | Required | Description                                    |
| ----------- | ----------------- | -------- | ---------------------------------------------- |
| `issueId`   | integer           | Yes      | The unique ID of the issue in your database    |
| `timestamp` | string (ISO 8601) | Yes      | When the event occurred                        |
| `eventType` | string            | Yes      | Must be `"ISSUE_CREATED"` or `"ISSUE_UPDATED"` |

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

## UI Trigger for Old Data

### Manual Publishing from Issues View

For reprocessing existing/old data in your database, a **"Send to AI"** button has been added to each row in the Issues table.

**How to use:**

1. Navigate to the Issues page (`/issue`)
2. Find the issue you want to send to the AI agent
3. Click the green **"Send to AI"** button (paper plane icon)
4. The issue will be published to Kafka for AI agent processing

This is useful for:

- Reprocessing old issues that existed before the agent was deployed
- Retrying issues that failed processing
- Testing the AI agent with specific issues

---

## Backend Implementation Details

### 1. Kafka Publisher Service

A new service `PaymentIssueKafkaPublisher` has been created:

**Location**: `com.brevy.payments.service.PaymentIssueKafkaPublisher`

**Methods**:

- `publishIssueCreated(Long issueId)` - Publish ISSUE_CREATED event
- `publishIssueUpdated(Long issueId)` - Publish ISSUE_UPDATED event
- `publishIssueEvent(Long issueId, String eventType)` - Generic publish method

**Usage in your code**:

```java
@Autowired
private PaymentIssueKafkaPublisher kafkaPublisher;

// When creating a new issue
public IssueDTO createIssue(IssueDTO issueDTO) {
  // Save to database first
  IssueDTO savedIssue = issueRepository.save(issueDTO);

  // Then publish to Kafka
  kafkaPublisher.publishIssueCreated(savedIssue.getId());

  return savedIssue;
}
```

### 2. REST Endpoint

**Endpoint**: `POST /api/issues/{id}/publish-to-kafka`

**Purpose**: Manual trigger to publish an existing issue to Kafka

**Response**: 200 OK with success header

**Example**:

```bash
curl -X POST http://localhost:8080/api/issues/123/publish-to-kafka \
  -H "Authorization: Bearer YOUR_TOKEN"
```

### 3. Kafka Configuration

The application is configured to publish to the `payment-issues` topic via the `kafkaProducer-out-0` binding.

**Configuration** (`application.yml`):

```yaml
spring:
  cloud:
    stream:
      kafka:
        binder:
          brokers: localhost:9092
      bindings:
        kafkaProducer-out-0:
          destination: payment-issues
          content-type: application/json
          group: brevy-payments
```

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

### Java (Spring Kafka) - Recommended

```java
@Service
public class PaymentService {

  @Autowired
  private PaymentIssueKafkaPublisher kafkaPublisher;

  @Autowired
  private IssueRepository issueRepository;

  public void handlePaymentFailure(Payment payment) {
    // Create issue in database
    Issue issue = new Issue();
    issue.setType(IssueType.PAYMENT_DECLINED);
    issue.setStatus(IssueStatus.OPEN);
    issue.setAmount(payment.getAmount());
    // ... set other fields ...

    Issue savedIssue = issueRepository.save(issue);

    // Publish to Kafka for AI processing
    kafkaPublisher.publishIssueCreated(savedIssue.getId());

    log.info("Issue {} created and published to Kafka", savedIssue.getId());
  }
}
```

### Node.js (KafkaJS)

```javascript
const { Kafka } = require('kafkajs');

const kafka = new Kafka({
  clientId: 'brevy-backend',
  brokers: ['kafka1:9092', 'kafka2:9092'],
});

const producer = kafka.producer();

async function publishPaymentIssue(issueId) {
  await producer.connect();

  await producer.send({
    topic: 'payment-issues',
    messages: [
      {
        key: issueId.toString(),
        value: JSON.stringify({
          issueId: issueId,
          timestamp: new Date().toISOString(),
          eventType: 'ISSUE_CREATED',
        }),
      },
    ],
  });

  console.log(`Published issue ${issueId} to Kafka`);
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

- [x] **1. Set up Kafka producer** in your application ✅ (PaymentIssueKafkaPublisher)
- [x] **2. Create topic** `payment-issues` in your Kafka cluster (configured in application.yml)
- [x] **3. Add publishing logic** to issue creation flow (use PaymentIssueKafkaPublisher service)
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

### 1. Manual Testing via UI

1. Navigate to `http://localhost:8080/issue`
2. Find any existing issue
3. Click the green **"Send to AI"** button
4. Check Kafka for the published message
5. Check agent logs for processing

### 2. Manual Testing with Kafka Console Producer

```bash
# Connect to your Kafka cluster
kafka-console-producer --broker-list localhost:9092 --topic payment-issues

# Then type this message and press Enter:
{"issueId": 1, "timestamp": "2026-01-15T10:00:00Z", "eventType": "ISSUE_CREATED"}
```

### 3. Testing via REST API

```bash
# Publish issue with ID 1 to Kafka
curl -X POST http://localhost:8080/api/issues/1/publish-to-kafka \
  -H "Authorization: Bearer YOUR_TOKEN"
```

### 4. Verify Agent Processing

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

### 5. Verify Database Updates

After the agent processes an issue, check that these fields are updated:

```sql
SELECT
  id,
  status,
  ai_recommendation,
  ai_confidence,
  ai_reasoning,
  updated_at
FROM issue
WHERE id = 1;
```

Expected result:

- `ai_recommendation`: AUTO_RESOLVE | HUMAN_REVIEW | ESCALATE
- `ai_confidence`: 0.0 - 1.0 (e.g., 0.85)
- `ai_reasoning`: Text explanation of the decision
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
2. **Retry** with exponential backoff (implemented in the service)
3. **Alert** operations team if retries fail
4. **Fallback**: Queue issue for manual review

### Example Error Handler

```java
@Service
public class PaymentService {

  @Autowired
  private PaymentIssueKafkaPublisher kafkaPublisher;

  public void createIssueWithRetry(IssueDTO issueDTO) {
    Issue savedIssue = issueRepository.save(issueDTO);

    try {
      kafkaPublisher.publishIssueCreated(savedIssue.getId());
    } catch (Exception e) {
      log.error("Failed to publish issue {} to Kafka", savedIssue.getId(), e);
      // Alert operations team
      alertService.sendAlert("Kafka publish failed for issue " + savedIssue.getId());
      // Queue for manual review
      manualReviewQueue.add(savedIssue.getId());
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

### Application Configuration

```yaml
# Kafka Configuration
spring.cloud.stream.kafka.binder.brokers: localhost:9092 # Kafka broker addresses

# Custom configuration
application.kafka.payment-issues-topic: payment-issues # Topic name
```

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

## Architecture Diagram

```
┌─────────────────┐
│   Frontend UI   │
│  (Issues View)  │
└────────┬────────┘
         │ Click "Send to AI"
         ↓
┌─────────────────────────────────┐
│       Backend (Spring)          │
│                                 │
│  IssueResource                  │
│    ↓                            │
│  PaymentIssueKafkaPublisher     │
│    ↓                            │
│  StreamBridge                   │
└────────┬────────────────────────┘
         │ Publish JSON
         ↓
┌─────────────────────────────────┐
│      Kafka (payment-issues)     │
└────────┬────────────────────────┘
         │ Consume
         ↓
┌─────────────────────────────────┐
│  Payment Resolution Agent       │
│                                 │
│  1. Fetch data via MCP          │
│  2. Analyze with AI             │
│  3. Make decision               │
│  4. Update database via MCP     │
└─────────────────────────────────┘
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

**Q: How do I reprocess old issues?**

- Use the "Send to AI" button in the Issues view
- Or call the REST endpoint: `POST /api/issues/{id}/publish-to-kafka`

---

## Files Modified/Created

### Backend (Java)

1. **NEW**: `PaymentIssueKafkaPublisher.java`
   - Service for publishing issues to Kafka
   - Location: `com.brevy.payments.service.PaymentIssueKafkaPublisher`

2. **MODIFIED**: `IssueResource.java`
   - Added endpoint: `POST /api/issues/{id}/publish-to-kafka`
   - Injected PaymentIssueKafkaPublisher

3. **MODIFIED**: `application.yml`
   - Updated kafkaProducer-out-0 binding to use `payment-issues` topic
   - Changed content-type to `application/json`

### Frontend (React/TypeScript)

1. **MODIFIED**: `issue.reducer.ts`
   - Added `publishToKafka` async thunk
   - Added matchers for pending/fulfilled states

2. **MODIFIED**: `issue.tsx`
   - Added "Send to AI" button in actions column
   - Imported and dispatches `publishToKafka` action
   - Green button with paper-plane icon

---

## Next Steps

1. **Review** this integration guide with your team ✅
2. **Test** the UI trigger with a sample issue
3. **Integrate** the publisher service into your issue creation flow
4. **Monitor** the integration for 24-48 hours
5. **Scale** to all payment issues
6. **Set up alerts** for publishing failures

**Ready to integrate? The UI trigger is live and the backend service is ready to use!**
