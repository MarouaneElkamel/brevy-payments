# Payment Resolution Agent

An AI-powered agent that automatically resolves payment issues using Anthropic's Claude with MCP (Model Context Protocol) integration. The agent analyzes payment issues against documented policies, calculates confidence scores, and routes decisions based on confidence thresholds.

## Overview

This system processes payment issues by:

1. **Listening** to a Kafka queue for new payment issues
2. **Gathering** relevant context (customer history, transaction details) via Brevy MCP server
3. **Analyzing** issues against business policies (from `policies.md`)
4. **Recommending** actions with confidence scoring
5. **Routing** based on confidence thresholds:
   - **≥90%**: Auto-execute immediately
   - **70-89%**: Execute but flag for async human review
   - **<70%**: Queue for human decision before execution

## 🚀 Quick Start with Docker

**Easiest way to run the agent:**

```bash
# 1. Make sure Kafka is running on localhost:9092

# 2. Create .env file with your credentials
cat > .env << EOF
ANTHROPIC_API_KEY=your_api_key_here
MCP_SERVER_URL=https://your-mcp-server-url/api/mcp
PAYMENT_AGENT_KAFKA_BROKERS=localhost:9092
EOF

# 3. Start the agent
docker-compose up
```

That's it! The agent will connect to your existing Kafka. See [DOCKER.md](DOCKER.md) for detailed usage.

## Architecture

```
┌─────────────────┐
│  Kafka Queue    │ → New payment issues
└────────┬────────┘
         │
         ↓
┌─────────────────────────────────────────────────────────┐
│           Payment Resolution Agent                       │
├─────────────────────────────────────────────────────────┤
│                                                          │
│  1. Kafka Consumer                                       │
│     └─> Receives issue ID                               │
│                                                          │
│  2. Context Gatherer (Brevy MCP Client)                 │
│     └─> Fetches issue, customer, transaction data       │
│                                                          │
│  3. Policy Analyzer                                      │
│     └─> Applies business rules from policies.md         │
│                                                          │
│  4. Confidence Scorer                                    │
│     ├─> Policy match (30%)                              │
│     ├─> Data quality (20%)                              │
│     ├─> Risk level (20%)                                │
│     ├─> Customer reliability (15%)                      │
│     ├─> Complexity (10%)                                │
│     └─> Historical precedent (5%)                       │
│                                                          │
│  5. Decision Router                                      │
│     ├─> ≥90%: Auto-execute                              │
│     ├─> 70-89%: Execute + flag for review               │
│     └─> <70%: Queue for human                           │
│                                                          │
└─────────────────────────────────────────────────────────┘
         │
         ↓
┌─────────────────┐
│  Brevy MCP      │ → Record decisions, update issues
└─────────────────┘
```

## Confidence Scoring System

The agent calculates confidence using a weighted combination of six factors:

### 1. Policy Match (30% weight)
**Question**: How well does this issue align with documented policies?

- **High score (0.85+)**: Clear, unambiguous policy guidance
  - Example: "Insufficient funds with max retries reached → escalate"
- **Medium score (0.60-0.84)**: Policy exists but requires interpretation
  - Example: "Missed installment within grace period but medium-risk customer"
- **Low score (<0.60)**: No clear policy or edge case
  - Example: "Unknown issue type not covered in policies"

### 2. Data Quality (20% weight)
**Question**: Do we have all the information needed to make a good decision?

- **High score (0.90+)**: All required fields present and valid
- **Medium score (0.70-0.89)**: Minor data gaps but workable
- **Low score (<0.70)**: Critical data missing (e.g., no tracking info for dispute)

Checked fields:
- Issue: type, reason
- Customer: risk score, lifetime spend, payment history
- Transaction: amount, status, failure reason
- Context-specific: tracking numbers for disputes, shipping status for refunds

### 3. Risk Level (20% weight) - **Inverted**
**Question**: What's the potential downside of getting this wrong?

Risk factors increase the score (bad):
- **Financial risk**: Amount > $1000 (+0.25), > $500 (+0.15)
- **Customer risk**: HIGH risk score (+0.30), MEDIUM (+0.15)
- **Payment failure rate**: >30% failure rate (+0.20)
- **Dispute history**: >2 disputes (+0.15)
- **Fraud indicators**: Unauthorized transaction claims (+0.40)
- **High-value customer**: Lifetime > $2000 (+0.10) - extra caution

The risk score is **inverted** when calculating confidence: high risk = low confidence.

### 4. Customer Reliability (15% weight)
**Question**: Can we trust this customer's payment behavior?

Positive indicators:
- LOW risk score (+0.30)
- High payment success rate (up to +0.25)
- No disputes (+0.15)
- High lifetime value (+0.15)
- Long account age (+0.10)

### 5. Complexity (10% weight) - **Inverted**
**Question**: How straightforward is this case?

Complexity factors:
- Merchant involvement (+0.15)
- Installment plans (+0.20)
- Dispute resolution (+0.25)
- Multiple retries (+0.15)
- Unclear/ambiguous reason (+0.30)

The complexity score is **inverted** when calculating confidence: high complexity = low confidence.

### 6. Historical Precedent (5% weight)
**Question**: Have we seen similar cases before?

- **High score (0.85+)**: Common, well-established patterns (declined payments)
- **Medium score (0.60-0.84)**: Frequent but variable (refunds, installments)
- **Low score (<0.60)**: Rare or unique cases (specific disputes)

### Example Calculation

```
Issue: Insufficient funds, 2nd retry, low-risk customer, $150 transaction

Factors:
- Policy match: 0.90 (clear retry policy)
- Data quality: 1.00 (all data present)
- Risk level: 0.15 (low amount, low-risk customer) → inverted to 0.85
- Customer reliability: 0.80 (good history)
- Complexity: 0.15 (simple retry) → inverted to 0.85
- Precedent: 0.90 (common case)

Confidence = (0.90 × 0.30) + (1.00 × 0.20) + (0.85 × 0.20) + 
             (0.80 × 0.15) + (0.85 × 0.10) + (0.90 × 0.05)
           = 0.270 + 0.200 + 0.170 + 0.120 + 0.085 + 0.045
           = 0.890 = 89%

Result: Execute with flag for review (70-89%)
```

## Policy Application

The agent implements these policies from `policies.md`:

### Declined Payments
- **Insufficient funds**: Auto-retry up to 3 times with 2-day delays
- **Expired card**: No retry, request updated payment method immediately

### Missed Installments
- **Grace period**: 7 days before escalation
- **Auto-resolve criteria**: ≤3 days overdue + LOW risk + retry succeeds
- **Escalation**: >7 days OR multiple plans in default

### Disputes
- **Unauthorized transactions**: Always escalate immediately (fraud)
- **Item not received**: 
  - Auto-resolve if tracking confirms delivery 3+ days ago
  - Escalate if amount >$200 OR high-value customer OR merchant issues

### Refunds
- **Changed mind**: 
  - Auto-refund if ≤14 days + not shipped
  - Escalate if >14 days OR already shipped
  - Installment plans: refund paid, cancel remaining

## Installation

```bash
# Install dependencies
npm install

# Build TypeScript
npm run build
```

## Configuration

### Environment Variables

```bash
# Required
ANTHROPIC_API_KEY=your_api_key_here

# Optional Kafka configuration
KAFKA_BROKERS=localhost:9092           # Comma-separated list
KAFKA_TOPIC=payment-issues             # Topic to consume from
KAFKA_GROUP_ID=payment-resolution-agent-group
```

### Confidence Thresholds

Edit `src/types.ts` to adjust thresholds:

```typescript
export const DEFAULT_CONFIG: AgentConfig = {
  autoExecuteThreshold: 0.90,    // ≥90%: Auto-execute
  flagForReviewThreshold: 0.70,  // 70-89%: Execute with flag
  humanDecisionThreshold: 0.70,  // <70%: Human decision required
  // ... other config
};
```

## Usage

### Daemon Mode (Kafka Consumer)

Start the agent to continuously process issues from Kafka:

```bash
npm start
```

This will:
1. Connect to Kafka
2. Subscribe to the payment issues topic
3. Process each new issue automatically
4. Continue running until stopped (Ctrl+C)

### Single Issue Mode

Process a specific issue by ID (useful for testing):

```bash
npm run process 123
```

This will:
1. Fetch issue #123 and its context
2. Analyze and generate recommendation
3. Execute or queue based on confidence
4. Print detailed output and exit

## Example Output

```
================================================================================
Processing Issue #42
================================================================================

[Step 1] Gathering context...
[MCP] Gathering context for issue 42...
[MCP] Context gathered: Issue #42, Customer #15, Transaction #89

Issue:
  ID: 42
  Type: DECLINED_PAYMENT
  Reason: INSUFFICIENT_FUNDS
  Status: PENDING
  Priority: MEDIUM
  Auto Retry Count: 1

Customer:
  ID: 15
  Name: John Doe
  Email: john@example.com
  Risk Score: LOW
  Lifetime Spend: $1,250.00
  Payment History: 45 successful, 3 failed, 0 disputes

Transaction:
  ID: 89
  Amount: $49.99 USD
  Status: FAILED
  Payment Method: visa_1234

[Step 2] Analyzing against policies...
Policy recommendation: AUTO_RESOLVE
Policy action: RETRY_PAYMENT
Policy reasoning: Insufficient funds: Retry 2 of 3. Policy allows auto-retry with 2-day delay.

[Step 3] Calculating confidence...

Confidence Score: 91.5%

Confidence Breakdown:
  Policy Match: 90.0% - Clear policy: Within retry limit, can auto-retry
  Data Quality: 100.0% - All required data present and valid
  Risk Level: 15.0% - Low risk: no significant risk factors
  Customer Reliability: 85.0% - low risk, no disputes, high lifetime value
  Complexity: 15.0% - Simple case: standard payment issue
  Precedent: 90.0% - Common issue type with established handling patterns

[Step 4] Recording AI recommendation...
[MCP] Updating issue 42 AI recommendation: AUTO_RESOLVE (91.5% confidence)

[Step 5] Routing decision...
Route: AUTO_EXECUTE

[Execution] Auto-executing decision...
[MCP] Creating decision for issue 42: RETRY_PAYMENT (AI)
[MCP] Resolving issue 42
✓ Decision executed successfully

================================================================================
Issue #42 Processing Complete
================================================================================
```

## Project Structure

```
payment-resolution-agent/
├── src/
│   ├── types.ts                 # TypeScript interfaces and types
│   ├── confidence-scorer.ts     # Confidence calculation engine
│   ├── policy-analyzer.ts       # Business rule application
│   ├── mcp-client.ts           # Brevy MCP server client
│   ├── payment-agent.ts        # Main agent orchestrator
│   ├── kafka-consumer.ts       # Kafka message consumer
│   └── index.ts                # Entry point and CLI
├── package.json
├── tsconfig.json
└── README.md
```

## Key Design Decisions

### 1. Weighted Confidence Scoring
Rather than a simple average, we use weighted factors that reflect real-world importance:
- **Policy match is king** (30%): If policy is clear, confidence should be high
- **Data and risk are equally critical** (20% each): Can't decide without data, can't risk mistakes
- **Customer reliability matters** (15%): Trusted customers = higher confidence
- **Complexity and precedent are modifiers** (10%, 5%): Useful but not decisive

### 2. Multi-Tier Routing
Three tiers instead of binary (auto/manual):
- **90%+**: Full automation - clearly correct decisions
- **70-89%**: Execute with oversight - probably right, but double-check later
- **<70%**: Human first - too uncertain to automate

This maximizes throughput while maintaining safety.

### 3. Transparent Reasoning
Every decision includes:
- The policy rule that was applied
- The confidence score breakdown
- Key factors that influenced the score
- Full context about the issue, customer, and transaction

This enables:
- Debugging when things go wrong
- Training humans who review flagged cases
- Continuous improvement of policies

### 4. Fail-Safe Defaults
- Unknown issue types → escalate
- Missing critical data → lower confidence
- High financial risk → require human review
- "When in doubt, escalate" (policy guideline)

## Testing

### Manual Testing with Mock Data

```typescript
import { PaymentResolutionAgent } from './src/payment-agent';

const agent = new PaymentResolutionAgent();

// Test with issue ID
const result = await agent.processIssue(123);
console.log(result);
```

### Testing Confidence Factors

```typescript
import { ConfidenceScorer } from './src/confidence-scorer';
import { IssueContext } from './src/types';

const scorer = new ConfidenceScorer();

const mockContext: IssueContext = {
  issue: { /* ... */ },
  customer: { /* ... */ },
  transaction: { /* ... */ },
};

const factors = scorer.generateConfidenceFactors(mockContext);
const confidence = scorer.calculateConfidence(mockContext, factors);

console.log('Confidence:', confidence);
console.log('Factors:', factors);
```

## Monitoring and Observability

The agent logs:
- Each issue processed with full context
- Confidence scores and breakdowns
- Routing decisions (auto/flag/queue)
- Execution results
- Errors and exceptions

Key metrics to monitor:
- **Auto-execute rate**: % of issues resolved without human involvement
- **Flag rate**: % requiring async review
- **Human queue rate**: % requiring upfront human decision
- **Average confidence**: Overall quality indicator
- **Error rate**: Technical failures

## Future Enhancements

1. **Historical Learning**: Query past decisions to improve precedent scoring
2. **A/B Testing**: Test confidence threshold adjustments
3. **Feedback Loop**: Use human override decisions to refine policies
4. **Cost Tracking**: Monitor API usage and optimize calls
5. **Real-time Dashboard**: Visualize agent performance
6. **Multi-model Support**: Add GPT-4 or other models for comparison
7. **Explainability UI**: Show decision trees visually

## Troubleshooting

### Agent not connecting to Kafka
- Check `KAFKA_BROKERS` environment variable
- Verify Kafka is running: `docker ps` or check service status
- Check network connectivity

### MCP tool calls failing
- Verify `ANTHROPIC_API_KEY` is set correctly
- Check that Brevy MCP server is running and accessible
- Review API rate limits

### Low confidence scores
- Review the confidence breakdown in logs
- Check if data is incomplete (missing fields)
- Verify policies match your actual issue types
- Consider adjusting factor weights in `confidence-scorer.ts`

### Too many escalations
- Lower the human decision threshold (e.g., 0.60 instead of 0.70)
- Review policy match logic - may be too conservative
- Check if data quality issues are causing low scores

## License

MIT

## Contributing

Contributions welcome! Please:
1. Fork the repository
2. Create a feature branch
3. Add tests for new functionality
4. Submit a pull request

## Support

For issues, questions, or feature requests, please open a GitHub issue.
