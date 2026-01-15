# Human Review Loop - Quick Start Guide

## 🚀 Quick Start

### 1. Start the System

```bash
# Start Kafka, PostgreSQL, and Backend
cd src/main/docker
docker compose -f docker-compose-full.yml up -d

# Start the Brevy Agent (in a separate terminal)
cd "Brevy Agent"
npm start
```

### 2. Trigger a Review

When an AI recommendation has confidence < 70%, the issue status will be set to `HUMAN_REVIEW_REQUIRED`.

### 3. Submit a Review

**Via Web UI:**

1. Navigate to `http://localhost:8080/issue`
2. Find an issue with status `HUMAN_REVIEW_REQUIRED`
3. Click the yellow "Review" button
4. Fill out the review form:
   - **Action to Take**: Choose the action (RETRY_PAYMENT, REFUND, etc.)
   - **Reasoning**: Explain your decision (optional but recommended)
   - **Agree with AI**: Select Yes or No
   - **Modified**: Check if you modified the AI's recommendation
5. Click "Submit Review"

**Via API:**

```bash
curl -X POST http://localhost:8080/api/issues/123/review \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -d '{
    "takenAction": "RETRY_PAYMENT",
    "reasoning": "Customer payment method has been updated",
    "agreedWithAi": true,
    "modifiedAiRecommendation": false
  }'
```

### 4. Monitor Learning

The Brevy Agent console will show:

```
📝 REVIEW FEEDBACK RECEIVED
================================================================================
📊 Feedback Details:
   Issue ID: 123
   Issue Type: PAYMENT_FAILURE
   AI Recommendation: AUTO_RESOLVE
   AI Confidence: 65.0%
   Human Action: RETRY_PAYMENT
   Agreed with AI: ✅ Yes
   Modified: No

💡 Learning Insights:
   ✅ AI was correct - validated AUTO_RESOLVE
   🎯 Suggestion: Low confidence (65.0%) but correct - could increase confidence for similar cases
================================================================================

📊 LEARNING METRICS SUMMARY
================================================================================
Total Reviews: 10
Overall Accuracy: 90.0%
Agreed: 9 | Disagreed: 1 | Modified: 0

📈 By Confidence Range:
   High (≥90%):   3 reviews, 100.0% accuracy
   Medium (70-89%): 5 reviews, 80.0% accuracy
   Low (<70%):    2 reviews, 100.0% accuracy
================================================================================
```

## 📊 Review Decision Flow

```
Issue Status: HUMAN_REVIEW_REQUIRED
         │
         ▼
    Human Reviews
         │
         ├─── Agrees with AI ──────► Execute AI Recommendation
         │                            └─► Send Feedback to Agent
         │                                └─► Agent Learns: ✅ Correct
         │
         └─── Disagrees with AI ───► Execute Different Action
                                      └─► Send Feedback to Agent
                                          └─► Agent Learns: ❌ Incorrect
                                              └─► Adjust Future Predictions
```

## 🎯 Actions You Can Take

| Action           | Description                   |
| ---------------- | ----------------------------- |
| `RETRY_PAYMENT`  | Retry the failed payment      |
| `MODIFY_PLAN`    | Modify the payment plan       |
| `REFUND`         | Issue a refund                |
| `CANCEL_PLAN`    | Cancel the subscription/plan  |
| `REJECT_DISPUTE` | Reject the chargeback dispute |
| `NO_ACTION`      | Take no action                |

## 📈 What the AI Learns

The agent tracks:

1. **Overall Accuracy**: How often humans agree with AI recommendations
2. **Confidence Calibration**: Accuracy by confidence range (high/medium/low)
3. **Issue Type Performance**: Which types of issues the AI handles well
4. **Action Performance**: Which recommended actions are most accurate

## 🔍 Finding Issues to Review

**In the UI:**

- Issues with status `HUMAN_REVIEW_REQUIRED` show a yellow "Review" button
- The issue list displays the AI recommendation and confidence level

**Filter by Status:**

```
GET /api/issues?status.equals=HUMAN_REVIEW_REQUIRED
```

## 💡 Best Practices

### When to Agree with AI

✅ AI recommendation makes sense  
✅ Confidence level is reasonable  
✅ Evidence supports the decision

### When to Disagree

❌ AI missed important context  
❌ Recommendation doesn't fit the situation  
❌ Customer circumstances have changed

### Always Provide Reasoning When:

- You disagree with the AI
- You modify the recommendation
- The case is complex or unusual
- You want the AI to learn from this case

## 🐛 Troubleshooting

### Review Button Not Showing

- Check issue status is `HUMAN_REVIEW_REQUIRED`
- Verify no existing decision exists
- Refresh the page

### Can't Submit Review

- Ensure all required fields are filled
- Check network connection
- Verify you're authenticated

### Feedback Not Appearing in Agent Logs

- Check Brevy Agent is running
- Verify Kafka is up: `docker ps | grep kafka`
- Check agent console for connection errors

## 🔗 Related Documentation

- [Complete Human Review Loop Guide](HUMAN-REVIEW-LOOP.md)
- [Kafka Integration Guide](KAFKA-INTEGRATION-GUIDE.md)
- [Brevy Agent Architecture](Brevy Agent/docs/ARCHITECTURE.md)

## 📝 Example Scenarios

### Scenario 1: Low Confidence, Correct Recommendation

**AI Says**: "RETRY_PAYMENT (Confidence: 68%)"  
**Human Reviews**: Agrees, customer confirmed card is now valid  
**Result**: AI learns this pattern is reliable, may increase confidence in future

### Scenario 2: High Confidence, Incorrect Recommendation

**AI Says**: "AUTO_RESOLVE (Confidence: 92%)"  
**Human Reviews**: Disagrees, customer disputes the charge  
**Action**: REFUND  
**Result**: AI learns to be more cautious with dispute cases

### Scenario 3: Modified Recommendation

**AI Says**: "CANCEL_PLAN (Confidence: 75%)"  
**Human Reviews**: Agrees with concern, but chooses MODIFY_PLAN instead  
**Reasoning**: "Customer willing to continue with lower tier"  
**Result**: AI learns MODIFY_PLAN is a valid alternative to CANCEL_PLAN
