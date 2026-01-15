# Learning Persistence System

## Overview

The Brevy Payment Agent includes a **persistent learning system** that continuously improves decision-making accuracy by learning from human review feedback.

## How Learning Works

### 1. Data Collection

When humans review AI recommendations, feedback is:
- Sent to Kafka topic `review-feedback`
- Consumed by `ReviewFeedbackConsumer`
- Stored persistently in `data/learning-state.json`
- Appended to `data/feedback-history.jsonl` for historical analysis

### 2. Learning Storage

```
Brevy Agent/
└── data/
    ├── learning-state.json      # Current learning state (metrics + adjustments)
    └── feedback-history.jsonl   # Complete feedback history (line-delimited JSON)
```

**learning-state.json** contains:
- Overall metrics (total reviews, accuracy rate)
- Confidence adjustments by issue type and action
- Recent feedback (last 1000 reviews)
- Breakdown by confidence ranges

**feedback-history.jsonl** contains:
- Complete append-only log of all feedback
- One JSON object per line
- Used for historical analysis and retraining

### 3. Confidence Adjustment Calculation

The system calculates confidence adjustments based on accuracy:

```typescript
// If accuracy > 50%, confidence increases
// If accuracy < 50%, confidence decreases
// Adjustment range: -0.15 to +0.15

adjustment = (accuracy_rate - 0.5) * 0.3

// Example:
// 80% accuracy → (0.8 - 0.5) * 0.3 = +0.09 adjustment
// 30% accuracy → (0.3 - 0.5) * 0.3 = -0.06 adjustment
```

### 4. Applying Adjustments

When calculating confidence for a new issue:

```typescript
baseConfidence = calculateFromFactors(...)  // 0.75 (75%)

// Get learned adjustment based on:
// - Issue type (50% weight)
// - Recommended action (50% weight)
learningAdjustment = +0.05  // Learned from past accuracy

finalConfidence = baseConfidence + learningAdjustment
                = 0.75 + 0.05
                = 0.80 (80%)
```

## Architecture

```
┌──────────────────────────────────────────────────────────────┐
│                    Human Review Feedback                      │
│              (via Kafka: review-feedback topic)               │
└──────────────────────┬───────────────────────────────────────┘
                       │
                       ▼
          ┌────────────────────────┐
          │ ReviewFeedbackConsumer │
          └────────┬───────────────┘
                   │
                   ▼
          ┌────────────────────────┐
          │  LearningPersistence   │
          │  - recordFeedback()    │
          │  - recalculate         │
          │    Adjustments()       │
          │  - save to disk        │
          └────────┬───────────────┘
                   │
          ┌────────┴────────────────────────┐
          │                                  │
          ▼                                  ▼
┌─────────────────────┐          ┌──────────────────┐
│  learning-state     │          │  feedback-       │
│  .json              │          │  history.jsonl   │
│  (auto-saved every  │          │  (append-only    │
│   30 seconds)       │          │   log)           │
└─────────────────────┘          └──────────────────┘
          │
          │ Loaded on startup
          ▼
┌───────────────────────────┐
│  ConfidenceScorer         │
│  - getConfidenceAdjust... │
│  - applies learned        │
│    adjustments to base    │
│    confidence scores      │
└───────────────────────────┘
          │
          ▼
┌───────────────────────────┐
│  PaymentResolutionAgent   │
│  - Uses adjusted          │
│    confidence for routing │
└───────────────────────────┘
```

## Learning Metrics Tracked

### Overall Metrics
- **Total Reviews**: Number of human reviews processed
- **Accuracy Rate**: % of times human agreed with AI
- **Agreement Count**: Number of times human agreed
- **Disagreement Count**: Number of times human disagreed
- **Modification Count**: Number of times human modified recommendation

### By Confidence Range
- **High (≥90%)**: Metrics for high-confidence predictions
- **Medium (70-89%)**: Metrics for medium-confidence predictions
- **Low (<70%)**: Metrics for low-confidence predictions

### By Issue Type
Accuracy rate for each issue type:
- `PAYMENT_FAILURE`
- `CHARGEBACK`
- `SUBSCRIPTION_ISSUE`
- `INSTALLMENT_MISSED`
- etc.

### By Action Type
Accuracy rate for each recommended action:
- `AUTO_RESOLVE`
- `HUMAN_REVIEW`
- `ESCALATE`

## Minimum Samples Requirement

The system requires **minimum 5 samples** before applying adjustments:
- Prevents overfitting to small sample sizes
- Ensures statistical significance
- Gradually refines as more data is collected

## Data Persistence

### Auto-Save
Learning state is automatically saved every 30 seconds to prevent data loss.

### Graceful Shutdown
On shutdown (SIGINT/SIGTERM), the system:
1. Saves final learning state
2. Prints final metrics summary
3. Ensures all feedback is written to disk

### Startup
On startup, the system:
1. Loads existing learning state
2. Prints current accuracy metrics
3. Shows learning insights
4. Continues learning from where it left off

## Example Learning Session

```
📚 Starting Review Feedback Consumer...
   Brokers: localhost:9092
   Topic: review-feedback
   Group ID: review-feedback-learner-group

📂 Initializing learning persistence...
✓ Loaded existing learning state (125 reviews)
📖 Loaded learning history: 125 reviews, 87.2% accuracy

💡 Current Learning Insights:
   • Overall accuracy: 87.2%
   • Best performing issue type: PAYMENT_FAILURE (92.5%)
   • Worst performing issue type: CHARGEBACK (78.0%)
   • High confidence accuracy: 95.0%
   • Medium confidence accuracy: 85.0%
   • Low confidence accuracy: 75.0%

✓ Connected to Kafka
✓ Subscribed to topic: review-feedback
✓ Review feedback consumer ready
```

### Processing Feedback

```
================================================================================
📝 REVIEW FEEDBACK RECEIVED
================================================================================
📊 Feedback Details:
   Issue ID: 456
   Issue Type: PAYMENT_FAILURE
   AI Recommendation: AUTO_RESOLVE
   AI Confidence: 75.0%
   Human Action: RETRY_PAYMENT
   Agreed with AI: ✅ Yes
   Modified: No

💡 Learning Insights:
   ✅ AI was correct - validated AUTO_RESOLVE

📈 Updated Confidence Adjustments:
   PAYMENT_FAILURE: +0.08 (increased from +0.06)
   AUTO_RESOLVE: +0.07 (increased from +0.05)

💾 Saved to: data/learning-state.json
================================================================================
```

### Applied to New Issues

```
[Step 3] Calculating confidence...

Base Confidence: 72.0%

Learned Adjustments:
   Issue Type (PAYMENT_FAILURE): +0.08
   Action (AUTO_RESOLVE): +0.07
   Combined Adjustment: +0.075

Final Confidence: 79.5% (72.0% + 7.5%)

Confidence Score: 79.5%
```

## Inspecting Learning State

### View Current State

```bash
cat "Brevy Agent/data/learning-state.json"
```

```json
{
  "version": "1.0.0",
  "lastUpdated": "2026-01-15T10:30:00Z",
  "totalReviews": 125,
  "accuracyRate": 0.872,
  "confidenceAdjustments": {
    "byIssueType": {
      "dataType": "Map",
      "value": [
        ["PAYMENT_FAILURE", 0.08],
        ["CHARGEBACK", -0.04]
      ]
    },
    "byActionType": {
      "dataType": "Map",
      "value": [
        ["AUTO_RESOLVE", 0.07],
        ["HUMAN_REVIEW", 0.02]
      ]
    }
  },
  "metrics": {
    "overall": {
      "agreed": 109,
      "disagreed": 16,
      "modified": 8
    },
    "byConfidenceRange": {
      "high": { "total": 40, "agreed": 38, "rate": 0.95 },
      "medium": { "total": 60, "agreed": 51, "rate": 0.85 },
      "low": { "total": 25, "agreed": 20, "rate": 0.80 }
    }
  }
}
```

### View Feedback History

```bash
tail -n 10 "Brevy Agent/data/feedback-history.jsonl"
```

Each line is a complete feedback event in JSON format.

## Exporting Learning Data

```typescript
const persistence = new LearningPersistence();
await persistence.initialize();
await persistence.exportData('./exports/learning-2026-01-15.json');
```

Creates a timestamped export with complete state and metrics for analysis.

## Configuration

### Storage Location

Default: `./data` (relative to Brevy Agent directory)

Can be customized:
```typescript
const persistence = new LearningPersistence('/path/to/storage');
```

### Auto-Save Interval

Default: 30 seconds

Configured in `learning-persistence.ts`:
```typescript
private readonly SAVE_INTERVAL_MS = 30000;
```

### Recent Feedback Buffer

Default: Last 1000 reviews

Configured in `learning-persistence.ts`:
```typescript
private readonly MAX_RECENT_FEEDBACK = 1000;
```

## Best Practices

1. **Backup Learning State**: Regularly backup `data/` directory
2. **Monitor Accuracy Trends**: Watch for decreasing accuracy over time
3. **Review Adjustments**: Periodically inspect confidence adjustments
4. **Minimum Samples**: Don't trust adjustments until ≥5 samples
5. **Cap Adjustments**: System caps at ±15% to prevent overconfidence

## Troubleshooting

### Learning State Not Loading

Check:
- File exists at `Brevy Agent/data/learning-state.json`
- File has valid JSON
- Permissions allow reading

### Adjustments Not Applied

Verify:
- LearningPersistence is passed to PaymentResolutionAgent
- PaymentResolutionAgent passes it to ConfidenceScorer
- recommendedAction is passed to calculateConfidence()

### Data Not Persisting

Check:
- Auto-save interval is running
- shutdown() is called on SIGINT/SIGTERM
- Disk has write permissions

## Future Enhancements

- [ ] Machine learning model training from feedback data
- [ ] Active learning (prioritize uncertain cases for review)
- [ ] Anomaly detection (flag unusual patterns)
- [ ] A/B testing different confidence thresholds
- [ ] Automated retraining schedules
- [ ] Dashboard for visualizing learning trends
