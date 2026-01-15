# Status History Tracking for Human Reviews

## Overview

The system now automatically creates StatusHistory entries whenever a human reviews or overrides an AI decision. This provides a complete audit trail of all status changes.

## What Was Added

### Backend Changes

1. **HumanReviewService.java** - Updated to create StatusHistory entries
   - Injects `StatusHistoryRepository`
   - Creates StatusHistory record when review is submitted
   - Tracks transition from previous status to RESOLVED
   - Includes detailed transition notes

### StatusHistory Entry Format

When a human reviews/overrides a decision, a StatusHistory entry is created with:

```java
StatusHistory {
  previousStatus: HUMAN_REVIEW_REQUIRED (or current status)
  newStatus: RESOLVED
  changedAt: timestamp
  transitionNote: "Human override: Changed from AI decision (NO_ACTION) to RETRY_PAYMENT.
                   Reviewer reasoning: Customer has updated payment method"
  issue: Issue reference
}
```

### Transition Notes

The system creates different notes based on the action:

**For New Reviews** (no prior decision):

```
"Human review: Action taken: RETRY_PAYMENT. Reviewer reasoning: Customer confirmed..."
```

**For Overrides** (overriding AI decision):

```
"Human override: Changed from AI decision (NO_ACTION) to RETRY_PAYMENT.
 Reviewer reasoning: Customer has updated payment method"
```

## Example Flow

### Step 1: Issue Needs Review

```
Issue #123
Status: HUMAN_REVIEW_REQUIRED
Decision: AI Decision (NO_ACTION, isHumanOverride: false)
```

### Step 2: Human Overrides

```http
POST /api/issues/123/review
{
  "takenAction": "RETRY_PAYMENT",
  "reasoning": "Customer confirmed payment method is valid",
  "agreedWithAi": false,
  "modifiedAiRecommendation": true
}
```

### Step 3: System Creates Records

**Decision Updated:**

```
Decision #1001
  decisionSource: HUMAN
  finalAction: RETRY_PAYMENT
  isHumanOverride: true
  decidedAt: 2026-01-15T10:30:00Z
```

**Status Updated:**

```
Issue #123
  status: RESOLVED (was HUMAN_REVIEW_REQUIRED)
  updatedAt: 2026-01-15T10:30:00Z
```

**StatusHistory Created:**

```
StatusHistory #5001
  previousStatus: HUMAN_REVIEW_REQUIRED
  newStatus: RESOLVED
  changedAt: 2026-01-15T10:30:00Z
  transitionNote: "Human override: Changed from AI decision (NO_ACTION) to RETRY_PAYMENT.
                   Reviewer reasoning: Customer confirmed payment method is valid"
  issue: Issue #123
```

## API Usage

### Query Status History for an Issue

```http
GET /api/status-histories?issueId.equals=123&sort=changedAt,desc
```

Response:

```json
[
  {
    "id": 5001,
    "previousStatus": "HUMAN_REVIEW_REQUIRED",
    "newStatus": "RESOLVED",
    "changedAt": "2026-01-15T10:30:00Z",
    "transitionNote": "Human override: Changed from AI decision (NO_ACTION) to RETRY_PAYMENT...",
    "issue": {
      "id": 123
    }
  },
  {
    "id": 5000,
    "previousStatus": "PENDING",
    "newStatus": "HUMAN_REVIEW_REQUIRED",
    "changedAt": "2026-01-15T09:00:00Z",
    "transitionNote": "Status updated via MCP",
    "issue": {
      "id": 123
    }
  }
]
```

### Complete Audit Trail

For a complete audit trail of an issue:

1. **Status History** - All status transitions
2. **Decision** - Final human or AI decision with override flag
3. **Review Feedback** - Sent to Kafka for AI learning

## Deployment

### To Apply Changes:

1. **Backend is already compiled** ✅

   ```bash
   ./mvnw clean compile -DskipTests
   ```

2. **Restart the Backend**:

   ```bash
   # If using docker-compose
   cd src/main/docker
   docker-compose -f docker-compose-full.yml restart app

   # Or if running locally
   ./mvnw spring-boot:run
   ```

3. **Frontend** - No changes needed (already deployed)

## Testing

### Test the Status History Creation:

```bash
# 1. Authenticate
TOKEN=$(curl -s -X POST http://localhost:8080/api/authenticate \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin"}' | jq -r '.id_token')

# 2. Find an issue needing review
curl -s "http://localhost:8080/api/issues?status.equals=HUMAN_REVIEW_REQUIRED" \
  -H "Authorization: Bearer $TOKEN" | jq '.[0] | {id, status}'

# 3. Submit review (use the ID from step 2)
curl -X POST http://localhost:8080/api/issues/2/review \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "takenAction": "RETRY_PAYMENT",
    "reasoning": "Test review submission",
    "agreedWithAi": true,
    "modifiedAiRecommendation": false
  }'

# 4. Check status history
curl -s "http://localhost:8080/api/status-histories?issueId.equals=2&sort=id,desc" \
  -H "Authorization: Bearer $TOKEN" | jq '.[0]'
```

Expected output:

```json
{
  "id": 1055,
  "previousStatus": "HUMAN_REVIEW_REQUIRED",
  "newStatus": "RESOLVED",
  "changedAt": "2026-01-15T18:00:00Z",
  "transitionNote": "Human review: Action taken: RETRY_PAYMENT. Reviewer reasoning: Test review submission"
}
```

## Benefits

1. **Complete Audit Trail** - Every status change is logged
2. **Human Decision Tracking** - Know when and why humans intervened
3. **Override Detection** - Clear distinction between AI and human decisions
4. **Reasoning Preservation** - Human explanations are stored
5. **Compliance** - Meets audit requirements for decision-making

## Frontend Display

The status history can be displayed in the frontend to show:

- Timeline of issue progression
- All status transitions
- Human interventions and reasoning
- AI vs Human decision comparison

## Future Enhancements

- [ ] Add user ID to status history (who made the change)
- [ ] Show status history timeline in UI
- [ ] Filter/search by transition types
- [ ] Analytics on most common transitions
- [ ] Alert on unusual status patterns

## Troubleshooting

### Status History Not Created

1. **Check backend logs** for errors during save
2. **Verify transaction completed** - StatusHistory save is within @Transactional
3. **Restart backend** to pick up compiled changes
4. **Check database** directly:
   ```sql
   SELECT * FROM status_history WHERE issue_id = 2 ORDER BY id DESC LIMIT 5;
   ```

### Old Status History Format

If you see only "Status updated via MCP" entries, those are from the MCP client updating statuses. The new format includes "Human review:" or "Human override:" prefix.

## Related Documentation

- [Human Review Loop](HUMAN-REVIEW-LOOP.md) - Complete review system
- [How Agent Learns](HOW-AGENT-LEARNS.md) - AI learning from feedback
- [Quick Start Guide](HUMAN-REVIEW-QUICKSTART.md) - Getting started
