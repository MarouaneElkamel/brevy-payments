# Confidence Scoring System - Design Document

## Overview

The confidence scoring system is the heart of the payment resolution agent. It determines how confidently the AI can recommend an action, which directly controls routing:

- **≥90%**: Auto-execute (no human needed)
- **70-89%**: Execute with async review flag
- **<70%**: Require human decision before execution

## Core Philosophy

### The Multi-Factor Approach

Rather than relying on a single metric, we combine six complementary dimensions:

1. **Policy Match** - "Do we have clear rules for this?"
2. **Data Quality** - "Do we have the information we need?"
3. **Risk Level** - "What could go wrong?"
4. **Customer Reliability** - "Can we trust this customer?"
5. **Complexity** - "How straightforward is this case?"
6. **Historical Precedent** - "Have we seen this before?"

Each factor answers a different question about the decision quality. Together, they provide a holistic confidence assessment.

## Factor Weights: The Rationale

### Why These Weights?

```
Policy Match:         30%  ← Highest weight
Data Quality:         20%
Risk Level:           20%
Customer Reliability: 15%
Complexity:           10%
Historical Precedent:  5%  ← Lowest weight
```

#### Policy Match (30%) - The North Star

**Rationale**: If we have clear, documented policy guidance, that should be the primary driver of confidence. Policies are written specifically to handle these situations.

**Example**:
- "Insufficient funds with 3 retries exhausted → escalate" = 0.95 policy match
- This high score should heavily influence overall confidence

**Why 30%**: Strong enough to be decisive, but not overwhelming. A perfect policy match (1.0) combined with poor data quality (0.3) should still result in medium confidence (~0.65), not high confidence.

#### Data Quality (20%) - The Foundation

**Rationale**: Even with perfect policy guidance, we can't make good decisions without good data. Missing customer risk scores, transaction amounts, or tracking information creates blind spots.

**Example**:
- Policy says "auto-resolve if tracking confirms delivery"
- But if we have no tracking info → data quality = 0.6
- Should significantly reduce confidence

**Why 20%**: Essential but not as critical as policy. We can sometimes make reasonable decisions with imperfect data, especially for low-risk scenarios.

#### Risk Level (20%) - The Safety Check

**Rationale**: Higher risk scenarios demand more caution, regardless of policy clarity. A $10 refund for a reliable customer is different from a $5,000 dispute for a new customer.

**Inverted**: High risk (0.8) becomes low contribution (0.2) to confidence.

**Example**:
- High-value customer ($5,000 lifetime) + large transaction ($1,200) + fraud claim
- Risk score = 0.85 → contributes 0.15 to confidence
- Ensures high-stakes decisions get human review

**Why 20%**: Equal to data quality. Risk management is fundamental to payment processing. Missing this can be costly.

#### Customer Reliability (15%) - The Trust Factor

**Rationale**: Historical behavior is predictive. A customer with 100 successful payments, no disputes, and 3 years of account history is more trustworthy than a brand new customer with 2 failed payments.

**Example**:
- Customer A: LOW risk, 98% success rate, $5,000 lifetime, no disputes → 0.90
- Customer B: HIGH risk, 60% success rate, $50 lifetime, 2 disputes → 0.25
- Customer A's case can be handled with higher confidence

**Why 15%**: Important but not decisive. Even unreliable customers deserve fair treatment based on policy. This factor should influence but not dominate.

#### Complexity (10%) - The Difficulty Modifier

**Rationale**: Simple cases are easier to handle correctly. "Retry insufficient funds" is straightforward. "Multi-party installment dispute with conflicting tracking" is complex.

**Inverted**: High complexity (0.7) becomes low contribution (0.3) to confidence.

**Example**:
- Simple: Single declined payment, clear reason, no dependencies → 0.15 complexity
- Complex: Installment plan, merchant involved, multiple retries, unclear reason → 0.75 complexity
- Simple cases should have higher confidence, all else equal

**Why 10%**: A useful modifier but not fundamental. Complex cases can still have clear policies and good data.

#### Historical Precedent (5%) - The Experience Bonus

**Rationale**: Having seen similar cases before is helpful, but shouldn't be required. Novel situations can still have clear policies and good data.

**Example**:
- Common: Insufficient funds payment → seen 1000s of times → 0.90
- Rare: Specific multi-currency dispute scenario → seen 5 times → 0.40
- The difference shouldn't dramatically change confidence if policy is clear

**Why 5%**: Nice to have, not essential. In a mature system with comprehensive policies, this becomes less important. It's the smallest weight by design.

## Worked Examples

### Example 1: High Confidence Auto-Execute

**Scenario**: Insufficient funds, 2nd retry attempt, low-risk customer

```
Issue:
- Type: DECLINED_PAYMENT
- Reason: INSUFFICIENT_FUNDS  
- Retry count: 1
- Amount: $49.99

Customer:
- Risk: LOW
- Lifetime: $1,250
- Success rate: 93%
- Disputes: 0

Scoring:
- Policy Match: 0.90 (clear retry policy: "up to 3 retries")
- Data Quality: 1.00 (all data present)
- Risk Level: 0.15 (low amount, low-risk customer) → inverted: 0.85
- Customer Reliability: 0.85 (good history)
- Complexity: 0.15 (simple retry) → inverted: 0.85
- Precedent: 0.90 (very common case)

Confidence Calculation:
= (0.90 × 0.30) + (1.00 × 0.20) + (0.85 × 0.20) + (0.85 × 0.15) + (0.85 × 0.10) + (0.90 × 0.05)
= 0.270 + 0.200 + 0.170 + 0.128 + 0.085 + 0.045
= 0.898 = 89.8%

Result: Execute with flag for review (just missed 90% threshold)
Reasoning: Very strong case, but the 1% buffer below 90% ensures an extra review for safety
```

### Example 2: Medium Confidence - Execute with Review

**Scenario**: Missed installment within grace period, medium-risk customer

```
Issue:
- Type: MISSED_INSTALLMENT
- Days overdue: 5
- Amount: $150

Customer:
- Risk: MEDIUM
- Lifetime: $800
- Success rate: 78%
- Disputes: 1

Scoring:
- Policy Match: 0.80 (policy exists, but requires assessment)
- Data Quality: 0.95 (minor gaps)
- Risk Level: 0.30 (medium risk, moderate amount) → inverted: 0.70
- Customer Reliability: 0.60 (medium reliability)
- Complexity: 0.35 (installment = more complex) → inverted: 0.65
- Precedent: 0.75 (fairly common)

Confidence:
= (0.80 × 0.30) + (0.95 × 0.20) + (0.70 × 0.20) + (0.60 × 0.15) + (0.65 × 0.10) + (0.75 × 0.05)
= 0.240 + 0.190 + 0.140 + 0.090 + 0.065 + 0.038
= 0.763 = 76.3%

Result: Execute with flag for review (70-89% range)
Reasoning: Reasonable confidence but not bulletproof. Execute the retry but have a human check it later.
```

### Example 3: Low Confidence - Human Decision Required

**Scenario**: Item not received dispute, missing tracking info, high-value customer

```
Issue:
- Type: DISPUTE
- Reason: ITEM_NOT_RECEIVED
- Amount: $450

Customer:
- Risk: LOW
- Lifetime: $3,500
- Success rate: 95%
- Disputes: 0 (first dispute)

Missing Data:
- No tracking number
- No delivery confirmation

Scoring:
- Policy Match: 0.75 (policy exists but requires tracking)
- Data Quality: 0.65 (critical tracking info missing)
- Risk Level: 0.40 (high-value customer + moderate amount) → inverted: 0.60
- Customer Reliability: 0.90 (excellent history)
- Complexity: 0.50 (dispute resolution = complex) → inverted: 0.50
- Precedent: 0.60 (moderate)

Confidence:
= (0.75 × 0.30) + (0.65 × 0.20) + (0.60 × 0.20) + (0.90 × 0.15) + (0.50 × 0.10) + (0.60 × 0.05)
= 0.225 + 0.130 + 0.120 + 0.135 + 0.050 + 0.030
= 0.690 = 69.0%

Result: Queue for human decision (<70%)
Reasoning: Missing critical data (tracking) for a dispute with a high-value customer. Policy requires tracking to auto-resolve. Human should investigate and obtain tracking info.
```

### Example 4: Very Low Confidence - Immediate Escalation

**Scenario**: Fraud claim (unauthorized transaction)

```
Issue:
- Type: DISPUTE
- Reason: UNAUTHORIZED_TRANSACTION
- Amount: $895

Customer:
- Risk: MEDIUM (flagged due to claim)
- Lifetime: $1,200
- Success rate: 85%

Scoring:
- Policy Match: 0.98 (absolute policy: "always escalate fraud")
- Data Quality: 0.85 (good data)
- Risk Level: 0.80 (fraud = high risk) → inverted: 0.20
- Customer Reliability: 0.65 (impacted by claim)
- Complexity: 0.60 (fraud investigation = complex) → inverted: 0.40
- Precedent: 0.60 (moderate - varies significantly)

Confidence:
= (0.98 × 0.30) + (0.85 × 0.20) + (0.20 × 0.20) + (0.65 × 0.15) + (0.40 × 0.10) + (0.60 × 0.05)
= 0.294 + 0.170 + 0.040 + 0.098 + 0.040 + 0.030
= 0.672 = 67.2%

Result: Queue for human decision
BUT: Policy override triggers immediate escalation regardless of confidence
Reasoning: Even though 67% is close to threshold, fraud claims have explicit "always escalate" policy
```

## Calibration Guidelines

### How to Adjust Weights

If you observe:

**Too many false auto-executes (wrong decisions at 90%+)**
- Increase weight on Risk Level (20% → 25%)
- Decrease weight on Precedent (5% → 3%)
- Review Policy Match scoring - may be too lenient

**Too many escalations (valid cases going to humans)**
- Decrease weight on Complexity (10% → 7%)
- Increase weight on Customer Reliability (15% → 18%)
- Lower the auto-execute threshold (90% → 85%)

**Inconsistent decisions**
- Increase weight on Policy Match (30% → 35%)
- Improve policy documentation coverage
- Add more granular risk tiers

### Threshold Tuning

The routing thresholds can be adjusted based on your risk tolerance:

**Conservative** (prefer human review):
```
Auto-execute: ≥95%
Flag for review: 80-94%
Human decision: <80%
```

**Balanced** (default):
```
Auto-execute: ≥90%
Flag for review: 70-89%
Human decision: <70%
```

**Aggressive** (maximize automation):
```
Auto-execute: ≥85%
Flag for review: 65-84%
Human decision: <65%
```

## Common Pitfalls and Solutions

### Pitfall 1: All Cases Scoring 70-80%

**Problem**: No clear winners or losers, everything in the middle.

**Diagnosis**: Weights are too balanced, or individual factors aren't discriminating enough.

**Solution**:
- Review factor scoring logic - are we using the full 0-1 range?
- Consider increasing Policy Match weight (30% → 40%)
- Add more granular tiers within each factor

### Pitfall 2: High Confidence on Bad Decisions

**Problem**: Agent is over-confident on cases that should escalate.

**Diagnosis**: Policy Match or Precedent scores are too high for edge cases.

**Solution**:
- Make Policy Match scoring more strict
- Increase Risk Level weight
- Add explicit "when in doubt, escalate" logic
- Review actual policy coverage vs. issue types

### Pitfall 3: Low Confidence on Obvious Cases

**Problem**: Simple, clear cases scoring under 70%.

**Diagnosis**: Too many factors pulling down the score.

**Solution**:
- Review Data Quality scoring - are we penalizing too much?
- Check if Complexity is overestimating simple cases
- Consider "policy override" rules for slam-dunk cases

## Factor Independence

Each factor should measure a distinct dimension:

✅ **Good**: Factors are independent
- Low-risk customer (Customer Reliability) with complex issue (Complexity)
- Clear policy (Policy Match) but missing data (Data Quality)

❌ **Bad**: Factors correlate too much
- Customer Reliability heavily depends on Risk Level
- Policy Match is essentially Precedent
- Complexity is implied by Data Quality

**Mitigation**: Each factor has explicit, non-overlapping criteria in the code.

## Future Enhancements

### Machine Learning Calibration

Once you have historical data:
1. Collect (issue, factors, confidence, outcome)
2. Train a classifier: was the decision correct?
3. Use ML to learn optimal weights
4. Periodically retune based on new data

### Dynamic Thresholds

Adjust thresholds based on:
- Time of day (higher threshold during off-hours)
- System load (lower threshold when humans are busy)
- Recent accuracy (increase threshold after errors)

### Contextual Factors

Add domain-specific factors:
- Seasonal trends (holiday refunds)
- Merchant reputation scores
- Fraud detection signals
- A/B test group assignments

## Conclusion

The confidence scoring system is designed to be:
- **Transparent**: Each factor has clear meaning and logic
- **Tunable**: Weights can be adjusted based on observed performance
- **Defensive**: Multiple safety checks prevent overconfidence
- **Practical**: Balances automation efficiency with decision quality

The goal is not perfect accuracy (impossible), but **appropriate confidence calibration**: high confidence should correlate with correct decisions, and low confidence should correlate with cases that genuinely need human judgment.
