# Kafka Integration - Quick Reference

## TL;DR for Backend Team

**What you need to do**: Publish a simple JSON message to Kafka whenever a payment issue is created.

---

## The Message (That's It!)

```json
{
  "issueId": 123,
  "timestamp": "2026-01-15T10:30:00Z",
  "eventType": "ISSUE_CREATED"
}
```

**Topic**: `payment-issues`

---

## When to Publish

- ✅ Payment declined (any reason)
- ✅ Installment missed
- ✅ Dispute filed
- ✅ Refund requested

---

## Quick Implementation

### Option 1: Node.js

```javascript
const message = {
  issueId: issue.id,
  timestamp: new Date().toISOString(),
  eventType: 'ISSUE_CREATED'
};

await producer.send({
  topic: 'payment-issues',
  messages: [{ value: JSON.stringify(message) }]
});
```

### Option 2: Java/Spring

```java
@Autowired
private KafkaTemplate<String, String> kafka;

Map<String, Object> message = Map.of(
    "issueId", issueId,
    "timestamp", Instant.now().toString(),
    "eventType", "ISSUE_CREATED"
);

kafka.send("payment-issues", new ObjectMapper().writeValueAsString(message));
```

### Option 3: Python

```python
producer.send('payment-issues', {
    'issueId': issue_id,
    'timestamp': datetime.utcnow().isoformat() + 'Z',
    'eventType': 'ISSUE_CREATED'
})
```

---

## Testing

### 1. Manual Test via Console

```bash
kafka-console-producer --broker-list localhost:9092 --topic payment-issues

# Paste this and press Enter:
{"issueId": 1, "timestamp": "2026-01-15T10:00:00Z", "eventType": "ISSUE_CREATED"}
```

### 2. Check Agent Logs

Look for:
```
📨 New message received: Issue ID: 1
⚙️  Processing issue #1...
✓ Issue processed successfully
```

---

## What the Agent Does

```
1. Receives your Kafka message
2. Calls your MCP API to get issue details
3. Analyzes using AI + policies
4. Updates the issue in your database:
   - Sets aiRecommendation
   - Sets aiConfidence
   - Sets aiReasoning
   - Updates status
   - Creates decision record
```

---

## Required MCP Endpoints

Make sure your MCP server has these tools:

- `getIssueById` - Agent fetches issue data
- `getCustomerById` - Agent fetches customer data  
- `getTransactionById` - Agent fetches transaction data
- `updateIssueAiRecommendation` - Agent updates AI fields
- `createDecision` - Agent creates decision
- `updateIssueStatus` - Agent updates status
- `resolveIssue` - Agent resolves (if high confidence)

**Your MCP server is already configured correctly!** ✅

---

## Checklist

- [ ] Kafka producer set up
- [ ] Publishing on issue creation
- [ ] Tested with sample message
- [ ] Agent logs show processing
- [ ] Database shows AI fields updated

---

## Need Help?

📖 **Full Guide**: See `KAFKA_INTEGRATION.md`
💬 **Questions**: #payment-resolution-agent Slack channel

---

## Example Flow

```
┌─────────────────────────────────────────────────────────┐
│  Your Backend                                           │
├─────────────────────────────────────────────────────────┤
│                                                         │
│  1. Payment fails                                       │
│  2. Create issue in database → Issue ID: 42            │
│  3. Publish to Kafka:                                   │
│     {"issueId": 42, "eventType": "ISSUE_CREATED"}      │
│                                                         │
└──────────────────────┬──────────────────────────────────┘
                       │
                       ↓ Kafka
                       │
┌──────────────────────┴──────────────────────────────────┐
│  Payment Resolution Agent                               │
├─────────────────────────────────────────────────────────┤
│                                                         │
│  1. Receives message (issueId: 42)                     │
│  2. Calls: getIssueById(42)                            │
│  3. Analyzes with AI                                    │
│  4. Calculates confidence: 92%                          │
│  5. Decision: AUTO_RESOLVE → RETRY_PAYMENT             │
│  6. Updates your database:                              │
│     - aiRecommendation = "AUTO_RESOLVE"                │
│     - aiConfidence = 0.92                              │
│     - aiReasoning = "Policy allows retry..."           │
│     - status = "AUTO_RESOLVED"                         │
│  7. Creates decision record                             │
│                                                         │
└─────────────────────────────────────────────────────────┘
                       │
                       ↓ MCP API
                       │
┌──────────────────────┴──────────────────────────────────┐
│  Your Database                                          │
├─────────────────────────────────────────────────────────┤
│                                                         │
│  Issue #42 is now updated with AI analysis ✓           │
│                                                         │
└─────────────────────────────────────────────────────────┘
```

**That's it! Simple as that.** 🚀
