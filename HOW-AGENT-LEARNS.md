# How the Agent Keeps Learning

## TL;DR

The agent **persists learning** through:

1. 📝 **JSON file storage** (`data/learning-state.json`) - saved every 30 seconds
2. 📊 **Feedback history** (`data/feedback-history.jsonl`) - complete append-only log
3. 🎯 **Confidence adjustments** - applied based on historical accuracy
4. 🔄 **Automatic reload** - learning state loaded on restart

## The Complete Learning Cycle

### Step 1: Human Reviews AI Decision

```
Issue #123: PAYMENT_FAILURE
AI Says: "RETRY_PAYMENT (Confidence: 75%)"
Human Reviews: Agrees ✅
```

### Step 2: Feedback Sent to Kafka

```json
{
  "issueId": 123,
  "issueType": "PAYMENT_FAILURE",
  "aiRecommendation": "AUTO_RESOLVE",
  "aiConfidence": 0.75,
  "humanAction": "RETRY_PAYMENT",
  "agreedWithAi": true,
  "reviewedAt": "2026-01-15T10:30:00Z"
}
```

### Step 3: Agent Processes Feedback

```typescript
// ReviewFeedbackConsumer receives feedback
await persistence.recordFeedback(feedback);

// Updates metrics
totalReviews: 126 (was 125)
accuracyRate: 87.3% (was 87.2%)

// Recalculates confidence adjustments
// PAYMENT_FAILURE accuracy: 92.5% (37/40 reviews)
// Adjustment: (0.925 - 0.5) * 0.3 = +0.1275 → capped at +0.15
confidenceAdjustments.byIssueType.PAYMENT_FAILURE = +0.09
```

### Step 4: Saved to Disk

```bash
# Auto-saved every 30 seconds
Brevy Agent/data/learning-state.json

# Also appended to history
Brevy Agent/data/feedback-history.jsonl
```

### Step 5: Applied to Future Issues

Next time a PAYMENT_FAILURE issue arrives:

```typescript
// Base confidence from factors
baseConfidence = 0.72  // 72%

// Get learned adjustment
learningAdjustment = +0.09  // From past 92.5% accuracy

// Final confidence
finalConfidence = 0.72 + 0.09 = 0.81  // 81%

// This might change routing:
// 72% → HUMAN_REVIEW_REQUIRED (< 70% threshold... wait, 72% > 70)
// 81% → FLAG_FOR_REVIEW (70-89% range)
```

## Persistence Architecture

```
┌─────────────────────────────────────────────┐
│        PERSISTENT STORAGE (Disk)             │
├─────────────────────────────────────────────┤
│                                              │
│  📁 Brevy Agent/data/                       │
│  ├── 📄 learning-state.json                 │
│  │   └── Current metrics & adjustments      │
│  │       (auto-saved every 30 seconds)      │
│  │                                           │
│  └── 📄 feedback-history.jsonl              │
│      └── Complete feedback log              │
│          (append-only, never deleted)       │
│                                              │
└──────────────┬──────────────────────────────┘
               │
               │ On Startup: LOAD
               │ On Feedback: SAVE
               │ On Shutdown: SAVE
               │
               ▼
    ┌──────────────────────┐
    │  LearningPersistence │
    │  (In-Memory State)   │
    ├──────────────────────┤
    │ • totalReviews       │
    │ • accuracyRate       │
    │ • adjustments Map    │
    │ • recentFeedback[]   │
    └──────────┬───────────┘
               │
               │ Provides adjustments to
               ▼
      ┌────────────────┐
      │ ConfidenceScorer│
      ├────────────────┤
      │ calculateConf...│
      │ + learning      │
      │   adjustment    │
      └────────┬───────┘
               │
               ▼
        Decision with
        improved confidence
```

## What Gets Stored

### learning-state.json

```json
{
  "version": "1.0.0",
  "lastUpdated": "2026-01-15T10:30:00Z",
  "totalReviews": 125,
  "accuracyRate": 0.872,

  "confidenceAdjustments": {
    "byIssueType": {
      "PAYMENT_FAILURE": +0.09, // 92.5% accuracy
      "CHARGEBACK": -0.04 // 45% accuracy
    },
    "byActionType": {
      "AUTO_RESOLVE": +0.07, // 90% accuracy
      "HUMAN_REVIEW": +0.02 // 85% accuracy
    }
  },

  "metrics": {
    "overall": {
      "agreed": 109,
      "disagreed": 16
    },
    "byConfidenceRange": {
      "high": { "total": 40, "agreed": 38, "rate": 0.95 },
      "medium": { "total": 60, "agreed": 51, "rate": 0.85 },
      "low": { "total": 25, "agreed": 20, "rate": 0.8 }
    },
    "byIssueType": {
      "PAYMENT_FAILURE": { "total": 40, "agreed": 37, "rate": 0.925 },
      "CHARGEBACK": { "total": 35, "agreed": 16, "rate": 0.457 }
    }
  },

  "recentFeedback": [
    /* Last 1000 reviews for pattern analysis */
  ]
}
```

### feedback-history.jsonl

```jsonl
{"issueId":1,"issueType":"PAYMENT_FAILURE",...}
{"issueId":2,"issueType":"CHARGEBACK",...}
{"issueId":3,"issueType":"PAYMENT_FAILURE",...}
...
```

## Survivability

### Scenario 1: Agent Restart

```
1. Agent stops (gracefully or crash)
2. learning-state.json remains on disk
3. Agent starts again
4. Loads learning-state.json
5. Continues with same adjustments
```

### Scenario 2: Server Reboot

```
1. Entire server reboots
2. File system persists
3. Agent starts with Docker
4. Loads learning state from disk
5. No learning lost
```

### Scenario 3: Deployment Update

```
1. Deploy new agent version
2. Mount same data/ volume
3. New agent loads existing state
4. Learning continues seamlessly
```

## Real-World Example

### Day 1: Initial State

```
Total Reviews: 0
Accuracy: N/A
Adjustments: None applied (< 5 samples)
```

### Day 7: After 50 Reviews

```
Total Reviews: 50
Accuracy: 86%

Adjustments Applied:
  PAYMENT_FAILURE: +0.08 (90% accurate)
  CHARGEBACK: -0.03 (40% accurate)

Effect: PAYMENT_FAILURE issues now get +8% confidence
        CHARGEBACK issues now get -3% confidence
```

### Day 30: After 200 Reviews

```
Total Reviews: 200
Accuracy: 88%

Refined Adjustments:
  PAYMENT_FAILURE: +0.10 (92% accurate)
  CHARGEBACK: -0.06 (35% accurate)
  INSTALLMENT_MISSED: +0.05 (85% accurate)

Effect: Confidence scoring is now significantly more accurate
        Fewer issues require human review
        When human review needed, it's truly necessary
```

### After System Restart

```
✓ Loaded existing learning state (200 reviews)
📖 Loaded learning history: 200 reviews, 88.0% accuracy

💡 Current Learning Insights:
   • Overall accuracy: 88.0%
   • Best performing issue type: PAYMENT_FAILURE (92.0%)
   • Worst performing issue type: CHARGEBACK (35.0%)

All 200 reviews remembered!
All adjustments applied immediately!
```

## How to Verify Learning Persists

### Before Restart

```bash
# Check current state
cat "Brevy Agent/data/learning-state.json" | jq '.totalReviews'
# Output: 125
```

### Restart Agent

```bash
# Stop
docker stop brevy-agent

# Start
docker start brevy-agent
```

### After Restart

```bash
# Check agent logs
docker logs brevy-agent | grep "Loaded learning history"
# Output: 📖 Loaded learning history: 125 reviews, 87.2% accuracy

# Verify state file unchanged
cat "Brevy Agent/data/learning-state.json" | jq '.totalReviews'
# Output: 125 (same as before!)
```

## Implementation Details

### Auto-Save (Every 30 Seconds)

```typescript
// In LearningPersistence
private startAutoSave(): void {
  this.saveTimer = setInterval(async () => {
    await this.save(); // Writes to disk
  }, 30000); // 30 seconds
}
```

### Graceful Shutdown

```typescript
// In index.ts
process.on('SIGINT', async () => {
  await feedbackConsumer.stop(); // Calls persistence.shutdown()
  // persistence.shutdown() saves final state
});
```

### Load on Startup

```typescript
// In LearningPersistence.initialize()
const stateData = await fs.readFile(this.stateFile, 'utf-8');
this.state = JSON.parse(stateData);
console.log(`✓ Loaded ${this.state.totalReviews} reviews`);
```

## Key Differences from In-Memory Only

| Feature                 | In-Memory Only | With Persistence             |
| ----------------------- | -------------- | ---------------------------- |
| **Survives Restart**    | ❌ No          | ✅ Yes                       |
| **Long-term Learning**  | ❌ No          | ✅ Yes                       |
| **Historical Analysis** | ❌ No          | ✅ Yes                       |
| **Backup & Recovery**   | ❌ No          | ✅ Yes                       |
| **Performance**         | ⚡ Fastest     | ⚡ Fast (disk I/O every 30s) |

## Docker Volume Mounting

To ensure learning persists with Docker:

```yaml
# docker-compose.yml
services:
  brevy-agent:
    image: brevy-agent:latest
    volumes:
      - ./brevy-agent-data:/app/data # Mount data directory
```

Now learning state survives:

- Container restarts
- Container removal & recreation
- Host server reboots
- Docker updates

## Monitoring Learning Progress

```bash
# Watch learning in real-time
tail -f "Brevy Agent/data/feedback-history.jsonl"

# Count total reviews
wc -l "Brevy Agent/data/feedback-history.jsonl"

# Check current accuracy
cat "Brevy Agent/data/learning-state.json" | jq '.accuracyRate'

# See adjustments
cat "Brevy Agent/data/learning-state.json" | jq '.confidenceAdjustments'
```

## Summary

The agent **DOES keep learning** across restarts through:

1. **Persistent Storage**: JSON files on disk
2. **Auto-Save**: Every 30 seconds + on shutdown
3. **Auto-Load**: On startup
4. **Confidence Adjustments**: Applied to all future decisions
5. **Historical Analysis**: Complete feedback log maintained

The learning is **NOT** just observational - it **actively improves** decision-making by adjusting confidence scores based on past accuracy!

## Learn More

- [Complete Learning Persistence Documentation](Brevy Agent/docs/LEARNING-PERSISTENCE.md)
- [Human Review Loop Guide](HUMAN-REVIEW-LOOP.md)
- [Quick Start Guide](HUMAN-REVIEW-QUICKSTART.md)
