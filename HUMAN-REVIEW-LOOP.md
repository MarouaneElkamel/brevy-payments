# Human Review Loop Implementation

## Overview

This document describes the implementation of the human review loop system that allows humans to review and **override** AI decisions, provide feedback, and enable the AI agent to learn from those decisions.

### Key Workflow

1. **AI Creates Decision** - When processing an issue, the AI automatically creates a Decision (`isHumanOverride: false`)
2. **Human Can Override** - Humans can review and override AI decisions (`isHumanOverride: true`)
3. **Once Overridden** - After a human override, the decision is locked (no further overrides allowed)

## Architecture

### Components

1. **Backend API** (`IssueResource.java`)
   - POST `/api/issues/:id/review` - Submit human review decision
   - Validates issue status (must be `HUMAN_REVIEW_REQUIRED`)
   - Creates Decision record
   - Publishes feedback to Kafka

2. **Frontend UI** (`issue-review-dialog.tsx`)
   - Modal dialog for submitting reviews
   - Captures:
     - Taken action
     - Reasoning (optional)
     - Agreement with AI
     - Whether AI recommendation was modified
   - Accessible from issue detail page and issue list

3. **Kafka Topics**
   - `payment-issues` - Original issue events
   - `review-feedback` - Human review feedback (NEW)

4. **Brevy Agent** (`review-feedback-consumer.ts`)
   - Consumes review feedback
   - Tracks accuracy metrics
   - Learns from human decisions
   - Prints learning insights

## Data Flow

```
┌─────────────┐
│   Issue     │
│  (Status:   │
│  HUMAN_     │
│  REVIEW_    │
│  REQUIRED)  │
└──────┬──────┘
       │
       │ Human reviews via UI
       ▼
┌─────────────────────────────┐
│  POST /api/issues/:id/review│
│  - takenAction              │
│  - reasoning                │
│  - agreedWithAi             │
│  - modifiedAiRecommendation │
└──────┬──────────────────────┘
       │
       ├─────────────────┐
       │                 │
       ▼                 ▼
┌─────────────┐   ┌─────────────────────┐
│  Decision   │   │  Kafka Topic:       │
│  (stored    │   │  review-feedback    │
│  in DB)     │   └──────┬──────────────┘
└─────────────┘          │
                         │
                         ▼
              ┌────────────────────────┐
              │  Brevy Agent           │
              │  ReviewFeedbackConsumer│
              │  - Updates metrics     │
              │  - Tracks accuracy     │
              │  - Learns patterns     │
              └────────────────────────┘
```

## DTOs

### HumanReviewDecisionDTO

```java
{
  "takenAction": "RETRY_PAYMENT",      // Required: Action taken by human
  "reasoning": "Customer confirmed...", // Optional: Human reasoning
  "agreedWithAi": true,                 // Required: Did human agree with AI?
  "modifiedAiRecommendation": false     // Modified the recommendation?
}
```

### ReviewFeedbackEventDTO

```java
{
  "issueId": 123,
  "externalId": "PAY-123",
  "issueType": "PAYMENT_FAILURE",
  "priority": "HIGH",
  "amount": 150.00,
  "daysOverdue": 5,
  "aiRecommendation": "AUTO_RESOLVE",
  "aiConfidence": 0.85,
  "aiReasoning": "Pattern matches...",
  "humanAction": "RETRY_PAYMENT",
  "humanReasoning": "Customer confirmed...",
  "agreedWithAi": true,
  "modifiedAiRecommendation": false,
  "reviewedAt": "2026-01-15T10:30:00Z"
}
```

## Learning Metrics

The Brevy Agent tracks the following metrics:

### Overall Metrics

- Total reviews
- Agreement rate (accuracy)
- Disagreement count
- Modified recommendations count

### By Confidence Range

- **High (≥90%)**: Auto-execute decisions
- **Medium (70-89%)**: Execute with review flag
- **Low (<70%)**: Require human decision

### By Issue Type

- Accuracy per issue type (PAYMENT_FAILURE, CHARGEBACK, etc.)

### By Recommendation

- Accuracy per AI action (RETRY_PAYMENT, REFUND, etc.)

## Usage

### Frontend - Submitting a Review

The Review button appears when:

- ✅ Issue status is `HUMAN_REVIEW_REQUIRED`
- ✅ Either: No decision exists OR an AI decision exists (not yet overridden by human)
- ❌ Button label changes:
  - **"Review"** - No decision yet
  - **"Override"** - AI decision exists, can be overridden
  - **No button** - Already reviewed by human

Steps:

1. Navigate to an issue with status `HUMAN_REVIEW_REQUIRED`
2. Click the "Review" or "Override" button
3. If overriding, you'll see the AI's original decision
4. Fill out the review form:
   - Select the action to take
   - Optionally provide reasoning
   - Indicate if you agree with AI recommendation
   - Check if you modified the AI's recommendation
5. Submit the review

### Backend - Review Endpoint

```bash
POST /api/issues/123/review
Content-Type: application/json

{
  "takenAction": "RETRY_PAYMENT",
  "reasoning": "Customer payment method updated",
  "agreedWithAi": true,
  "modifiedAiRecommendation": false
}
```

Response:

```json
{
  "id": 456,
  "decisionSource": "HUMAN",
  "finalAction": "RETRY_PAYMENT",
  "originalAiRecommendation": "AUTO_RESOLVE",
  "originalAiConfidence": 0.85,
  "reasoning": "Customer payment method updated",
  "isHumanOverride": true,
  "decidedAt": "2026-01-15T10:30:00Z"
}
```

### Brevy Agent - Viewing Metrics

The agent prints metrics summary every minute and on shutdown:

```
================================================================================
📊 LEARNING METRICS SUMMARY
================================================================================
Total Reviews: 50
Overall Accuracy: 88.0%
Agreed: 44 | Disagreed: 6 | Modified: 3

📈 By Confidence Range:
   High (≥90%):   20 reviews, 95.0% accuracy
   Medium (70-89%): 25 reviews, 84.0% accuracy
   Low (<70%):    5 reviews, 80.0% accuracy

📋 By Issue Type:
   PAYMENT_FAILURE: 30 reviews, 90.0% accuracy
   CHARGEBACK: 20 reviews, 85.0% accuracy

🎯 By AI Recommendation:
   AUTO_RESOLVE: 25 reviews, 92.0% accuracy
   HUMAN_REVIEW: 25 reviews, 84.0% accuracy
================================================================================
```

## Configuration

### Spring Application Configuration

The `review-feedback` Kafka binding is configured in `application.yml`:

```yaml
spring:
  cloud:
    stream:
      bindings:
        reviewFeedback-out-0:
          destination: review-feedback
          content-type: application/json
          group: brevy-payments
```

### Kafka Topic

- **Name**: `review-feedback`
- **Auto-created**: Yes (via `KAFKA_AUTO_CREATE_TOPICS_ENABLE: true`)
- **Content Type**: application/json
- **Partitions**: 1 (default)
- **Replication Factor**: 1 (dev/test)

## Database Schema

### Decision Table

```sql
CREATE TABLE decision (
    id BIGINT PRIMARY KEY,
    decision_source VARCHAR(50) NOT NULL,      -- AI or HUMAN
    final_action VARCHAR(50) NOT NULL,
    original_ai_recommendation VARCHAR(50),
    original_ai_confidence DOUBLE,
    reasoning TEXT,
    is_human_override BOOLEAN,
    decided_at TIMESTAMP,
    issue_id BIGINT UNIQUE
);
```

### Issue Updates

- Status changes to `RESOLVED` after review
- `decision_id` is set to link to Decision record
- `updated_at` timestamp is updated

## Frontend Routes

- `/issue` - Issue list (shows "Review" button for reviewable issues)
- `/issue/:id` - Issue detail (shows "Submit Review" button)
- `/issue/:id/review` - Review modal dialog

## Learning Insights

The agent provides real-time learning insights:

### When Human Disagrees with AI

```
💡 Learning Insights:
   ⚠️  AI was incorrect - recommended AUTO_RESOLVE, human chose RETRY_PAYMENT
   📝 Human reasoning: Customer payment method updated
   🎯 Suggestion: Medium confidence (75.0%) needed review - appropriate routing
```

### When Human Agrees but Confidence was Low

```
💡 Learning Insights:
   ✅ AI was correct - validated AUTO_RESOLVE
   🎯 Suggestion: Low confidence (65.0%) but correct - could increase confidence for similar cases
```

## Best Practices

1. **Always Provide Reasoning**: When disagreeing with AI, provide detailed reasoning to help the agent learn
2. **Track Modified Recommendations**: Indicate if you modified the AI's recommendation, even if you generally agreed
3. **Review Metrics Regularly**: Monitor learning metrics to ensure the AI is improving over time
4. **Confidence Thresholds**: Adjust confidence thresholds based on observed accuracy rates

## Future Enhancements

- [ ] Active learning: Prioritize review of cases where AI is most uncertain
- [ ] Confidence score adjustment based on historical accuracy
- [ ] Pattern recognition from human feedback
- [ ] A/B testing different confidence thresholds
- [ ] Automated retraining based on feedback data
- [ ] Dashboard for visualizing learning metrics
- [ ] Alert system for accuracy drops below threshold

## Testing

### Manual Testing

1. Create an issue with status `HUMAN_REVIEW_REQUIRED`
2. Navigate to the issue and click "Submit Review"
3. Fill out the form and submit
4. Check Brevy Agent logs for feedback processing
5. Verify metrics are updated correctly

### Integration Testing

See test files:

- Backend: `IssueResourceIT.java` (to be created)
- Frontend: `issue-review-dialog.spec.tsx` (to be created)

## Troubleshooting

### Review button not showing

- Verify issue status is `HUMAN_REVIEW_REQUIRED`
- Verify no existing decision is present

### Kafka message not received

- Check Kafka is running: `docker ps | grep kafka`
- Verify topic exists: `docker exec kafka kafka-topics --list --bootstrap-server localhost:9092`
- Check Brevy Agent logs for connection errors

### Metrics not updating

- Verify ReviewFeedbackConsumer is running
- Check for JSON parsing errors in logs
- Verify message format matches ReviewFeedbackEventDTO

## Support

For questions or issues, please refer to:

- [Kafka Integration Guide](KAFKA-INTEGRATION-GUIDE.md)
- [MCP Setup Guide](MCP-SETUP-GUIDE.md)
- [Architecture Documentation](Brevy Agent/docs/ARCHITECTURE.md)
