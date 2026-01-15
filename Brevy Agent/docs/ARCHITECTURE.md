# System Architecture

## High-Level Overview

```
┌──────────────────────────────────────────────────────────────────────────┐
│                          External Systems                                 │
├──────────────────────────────────────────────────────────────────────────┤
│                                                                           │
│  ┌─────────────┐         ┌──────────────┐         ┌─────────────┐      │
│  │   Kafka     │         │   Brevy      │         │  Anthropic  │      │
│  │   Queue     │────────▶│  MCP Server  │────────▶│    API      │      │
│  │             │         │              │         │             │      │
│  └─────────────┘         └──────────────┘         └─────────────┘      │
│       │                         ▲                                        │
│       │ Issues                  │ Data                                   │
│       │                         │                                        │
└───────┼─────────────────────────┼────────────────────────────────────────┘
        │                         │
        ▼                         │
┌──────────────────────────────────────────────────────────────────────────┐
│                   Payment Resolution Agent                                │
├──────────────────────────────────────────────────────────────────────────┤
│                                                                           │
│  ┌────────────────────────────────────────────────────────────────────┐ │
│  │  1. Kafka Consumer (kafka-consumer.ts)                             │ │
│  │     • Subscribes to payment-issues topic                           │ │
│  │     • Receives ISSUE_CREATED events                                │ │
│  │     • Extracts issue ID from message                               │ │
│  └────────────┬───────────────────────────────────────────────────────┘ │
│               │                                                           │
│               ▼                                                           │
│  ┌────────────────────────────────────────────────────────────────────┐ │
│  │  2. MCP Client (mcp-client.ts)                                     │ │
│  │     • gatherIssueContext(issueId)                                  │ │
│  │     • Fetches: Issue, Customer, Transaction                        │ │
│  │     • Uses Anthropic SDK with MCP tools                            │ │
│  └────────────┬───────────────────────────────────────────────────────┘ │
│               │                                                           │
│               ▼                                                           │
│  ┌────────────────────────────────────────────────────────────────────┐ │
│  │  3. Policy Analyzer (policy-analyzer.ts)                           │ │
│  │     • analyzeIssue(context)                                        │ │
│  │     • Applies business rules from policies.md                      │ │
│  │     • Returns: action, recommendation, reasoning                   │ │
│  └────────────┬───────────────────────────────────────────────────────┘ │
│               │                                                           │
│               ▼                                                           │
│  ┌────────────────────────────────────────────────────────────────────┐ │
│  │  4. Confidence Scorer (confidence-scorer.ts)                       │ │
│  │     • generateConfidenceFactors(context)                           │ │
│  │     • Calculates 6 factors:                                        │ │
│  │       - Policy Match (30%)                                         │ │
│  │       - Data Quality (20%)                                         │ │
│  │       - Risk Level (20%)                                           │ │
│  │       - Customer Reliability (15%)                                 │ │
│  │       - Complexity (10%)                                           │ │
│  │       - Precedent (5%)                                             │ │
│  │     • Returns: confidence score (0-1)                              │ │
│  └────────────┬───────────────────────────────────────────────────────┘ │
│               │                                                           │
│               ▼                                                           │
│  ┌────────────────────────────────────────────────────────────────────┐ │
│  │  5. Decision Router (payment-agent.ts)                             │ │
│  │     • Route based on confidence:                                   │ │
│  │       - ≥90%: AUTO_EXECUTE → Execute immediately                   │ │
│  │       - 70-89%: FLAG_FOR_REVIEW → Execute + flag                   │ │
│  │       - <70%: HUMAN_DECISION → Queue for human                     │ │
│  └────────────┬───────────────────────────────────────────────────────┘ │
│               │                                                           │
│               ▼                                                           │
│  ┌────────────────────────────────────────────────────────────────────┐ │
│  │  6. Execution & Recording (payment-agent.ts + mcp-client.ts)      │ │
│  │     • updateIssueAiRecommendation()                                │ │
│  │     • createDecision()                                             │ │
│  │     • updateIssueStatus()                                          │ │
│  │     • resolveIssue() (if auto-resolved)                            │ │
│  └────────────────────────────────────────────────────────────────────┘ │
│                                                                           │
└──────────────────────────────────────────────────────────────────────────┘
```

## Data Flow

```
┌──────────────┐
│ Kafka Topic  │  New payment issue created
│              │
└──────┬───────┘
       │
       │ {"issueId": 42, "eventType": "ISSUE_CREATED", ...}
       │
       ▼
┌──────────────────┐
│ Kafka Consumer   │  Receives message, extracts issueId
│                  │
└──────┬───────────┘
       │
       │ issueId: 42
       │
       ▼
┌──────────────────┐
│   MCP Client     │  Fetch context
│                  │
└──────┬───────────┘
       │
       │ MCP Tool Calls:
       │ • getIssueById(42)
       │ • getCustomerById(issue.customerId)
       │ • getTransactionById(issue.transactionId)
       │
       ▼
┌──────────────────────────────────────────────────┐
│                Issue Context                      │
├──────────────────────────────────────────────────┤
│  issue: {                                        │
│    id, type, reason, status, priority,           │
│    customerId, transactionId, autoRetryCount     │
│  }                                               │
│  customer: {                                     │
│    id, name, email, riskScore, lifetimeSpend,    │
│    paymentHistory: {successful, failed, disputes}│
│  }                                               │
│  transaction: {                                  │
│    id, amount, currency, status, paymentMethod,  │
│    failureReason, metadata                       │
│  }                                               │
└──────┬───────────────────────────────────────────┘
       │
       ├──────────────┐
       │              │
       ▼              ▼
┌──────────────┐  ┌─────────────────┐
│   Policy     │  │   Confidence    │
│   Analyzer   │  │     Scorer      │
│              │  │                 │
└──────┬───────┘  └────────┬────────┘
       │                   │
       │ Policy Result     │ Confidence Factors
       │ • action          │ • policyMatch: 0.90
       │ • recommendation  │ • dataQuality: 1.00
       │ • reasoning       │ • riskLevel: 0.15
       │                   │ • customerRel: 0.85
       │                   │ • complexity: 0.15
       │                   │ • precedent: 0.90
       │                   │
       │                   │ Confidence: 0.898
       │                   │
       └────────┬──────────┘
                │
                ▼
       ┌────────────────┐
       │  Agent         │  Combine policy + confidence
       │  Recommendation│
       └────────┬───────┘
                │
                │ AgentRecommendation {
                │   action: "RETRY_PAYMENT",
                │   recommendation: "AUTO_RESOLVE",
                │   confidence: 0.898,
                │   reasoning: "Policy: retry 2 of 3...",
                │   confidenceFactors: {...}
                │ }
                │
                ▼
       ┌────────────────┐
       │    Router      │  confidence >= 0.90?
       │                │
       └────────┬───────┘
                │
                ├─────────────────┬─────────────────┐
                │                 │                 │
         ≥90%   │          70-89% │           <70%  │
                │                 │                 │
                ▼                 ▼                 ▼
       ┌────────────┐    ┌───────────────┐  ┌───────────┐
       │ AUTO_      │    │ FLAG_FOR_     │  │  HUMAN_   │
       │ EXECUTE    │    │ REVIEW        │  │  DECISION │
       └─────┬──────┘    └───────┬───────┘  └─────┬─────┘
             │                   │                 │
             │                   │                 │
             ▼                   ▼                 ▼
       Execute now      Execute + Flag       Queue only
       Resolve issue    Status: HUMAN_REV    Status: HUMAN_REV
                        Note: "Async review"  Note: "Human first"
```

## Component Details

### 1. Kafka Consumer (`kafka-consumer.ts`)

**Responsibilities:**
- Connect to Kafka cluster
- Subscribe to `payment-issues` topic
- Process incoming messages
- Handle errors and retries
- Graceful shutdown

**Key Methods:**
- `start()`: Connect and begin consuming
- `stop()`: Disconnect gracefully
- `handleMessage()`: Process each message

**Message Format:**
```json
{
  "issueId": 42,
  "timestamp": "2025-01-14T10:30:00Z",
  "eventType": "ISSUE_CREATED"
}
```

### 2. MCP Client (`mcp-client.ts`)

**Responsibilities:**
- Interface with Brevy MCP server
- Fetch issue, customer, transaction data
- Update issue status and recommendations
- Create decision records
- Resolve issues

**Key Methods:**
- `gatherIssueContext(issueId)`: Fetch all related data
- `getIssueById(id)`: Fetch specific issue
- `getCustomerById(id)`: Fetch customer details
- `getTransactionById(id)`: Fetch transaction details
- `updateIssueAiRecommendation()`: Record AI's analysis
- `createDecision()`: Create decision record
- `resolveIssue()`: Mark issue as resolved

**MCP Tools Used:**
- `brevy:getIssueById`
- `brevy:getCustomerById`
- `brevy:getTransactionById`
- `brevy:updateIssueAiRecommendation`
- `brevy:createDecision`
- `brevy:resolveIssue`

### 3. Policy Analyzer (`policy-analyzer.ts`)

**Responsibilities:**
- Apply business rules from `policies.md`
- Determine appropriate action
- Generate reasoning

**Key Methods:**
- `analyzeIssue(context)`: Main entry point
- `analyzeInsufficientFunds()`: Handle declined payments
- `analyzeExpiredCard()`: Handle expired cards
- `analyzeMissedInstallment()`: Handle overdue installments
- `analyzeUnauthorizedTransaction()`: Handle fraud claims
- `analyzeItemNotReceived()`: Handle item disputes
- `analyzeChangedMind()`: Handle refund requests

**Output:**
```typescript
{
  action: "RETRY_PAYMENT" | "MODIFY_PLAN" | "REFUND" | ...,
  recommendation: "AUTO_RESOLVE" | "HUMAN_REVIEW" | "ESCALATE",
  reasoning: "Policy explanation..."
}
```

### 4. Confidence Scorer (`confidence-scorer.ts`)

**Responsibilities:**
- Assess 6 confidence factors
- Calculate weighted confidence score
- Provide detailed reasoning for each factor

**Key Methods:**
- `generateConfidenceFactors(context)`: Calculate all factors
- `calculateConfidence(context, factors)`: Weighted average
- `assessPolicyMatch()`: How well policy applies
- `assessDataQuality()`: Data completeness
- `assessRisk()`: Financial/reputational risk
- `assessCustomerReliability()`: Customer trustworthiness
- `assessComplexity()`: Issue complexity
- `assessPrecedent()`: Historical patterns

**Factor Weights:**
```
Policy Match:         30%
Data Quality:         20%
Risk Level:           20% (inverted)
Customer Reliability: 15%
Complexity:           10% (inverted)
Precedent:             5%
```

### 5. Payment Agent (`payment-agent.ts`)

**Responsibilities:**
- Orchestrate entire workflow
- Combine policy + confidence
- Route decisions
- Execute or queue
- Error handling

**Key Methods:**
- `processIssue(issueId)`: Main workflow
- `executeDecision()`: Record and execute
- `routeDecision()`: Route based on confidence
- `buildComprehensiveReasoning()`: Combine insights

**Workflow Steps:**
1. Gather context (MCP)
2. Analyze policies
3. Calculate confidence
4. Update issue with AI recommendation
5. Route decision
6. Execute or queue

## Configuration

### Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `ANTHROPIC_API_KEY` | Anthropic API key | (required) |
| `KAFKA_BROKERS` | Kafka broker list | `localhost:9092` |
| `KAFKA_TOPIC` | Topic to consume | `payment-issues` |
| `KAFKA_GROUP_ID` | Consumer group | `payment-resolution-agent-group` |

### Confidence Thresholds

Configured in `src/types.ts`:

```typescript
export const DEFAULT_CONFIG: AgentConfig = {
  autoExecuteThreshold: 0.90,    // ≥90%: auto-execute
  flagForReviewThreshold: 0.70,  // 70-89%: execute + flag
  humanDecisionThreshold: 0.70,  // <70%: human decision
  
  // Policy parameters
  maxRetries: 3,
  retryDelayDays: 2,
  highValueCustomerThreshold: 2000,
  disputeEscalationThreshold: 200,
  installmentGracePeriodDays: 7,
  refundEligibilityDays: 14,
};
```

## Scalability Considerations

### Horizontal Scaling

The agent is stateless and can be scaled horizontally:

```
┌─────────────┐
│   Kafka     │
│   Topic     │
└──────┬──────┘
       │
       ├──────────────┬──────────────┐
       │              │              │
       ▼              ▼              ▼
┌──────────┐   ┌──────────┐   ┌──────────┐
│ Agent 1  │   │ Agent 2  │   │ Agent 3  │
│          │   │          │   │          │
└──────────┘   └──────────┘   └──────────┘
```

**Kafka ensures:**
- Messages distributed across partitions
- Each message processed by exactly one agent
- No duplicate processing

### Performance Optimizations

1. **Batch MCP Calls**: Fetch multiple entities in parallel
2. **Cache Policies**: Load policies.md once at startup
3. **Connection Pooling**: Reuse Anthropic API connections
4. **Async Processing**: Non-blocking I/O throughout

### Monitoring Points

```
┌──────────────────────┐
│  Kafka Consumer      │ → Messages/sec, Lag
└──────────┬───────────┘
           │
           ▼
┌──────────────────────┐
│  MCP Client          │ → API latency, Error rate
└──────────┬───────────┘
           │
           ▼
┌──────────────────────┐
│  Policy Analyzer     │ → Cache hit rate
└──────────┬───────────┘
           │
           ▼
┌──────────────────────┐
│  Confidence Scorer   │ → Avg confidence, Distribution
└──────────┬───────────┘
           │
           ▼
┌──────────────────────┐
│  Decision Router     │ → Route percentages
└──────────┬───────────┘
           │
           ▼
┌──────────────────────┐
│  Execution           │ → Success rate, Override rate
└──────────────────────┘
```

## Error Handling

### Error Types and Responses

| Error | Response | Impact |
|-------|----------|--------|
| Kafka connection lost | Retry with backoff | Processing stops until reconnected |
| MCP API failure | Escalate issue | Issue marked for human review |
| Invalid issue data | Skip and log | Continue processing next message |
| Anthropic API error | Retry once, then escalate | Temporary pause, then continue |
| Database write failure | Retry, then escalate | Decision not persisted |

### Recovery Mechanisms

1. **Kafka Offset Management**: Only commit after successful processing
2. **Idempotency**: Safe to reprocess same issue
3. **Circuit Breaker**: Pause after repeated failures
4. **Dead Letter Queue**: Move failed messages for manual review

## Security Considerations

1. **API Key Management**: Store `ANTHROPIC_API_KEY` in secrets manager
2. **Network Security**: Use TLS for all external connections
3. **Data Privacy**: Log only non-PII data
4. **Access Control**: MCP server authentication
5. **Audit Trail**: All decisions logged with reasoning

## Future Enhancements

1. **Machine Learning**: Learn optimal weights from historical data
2. **A/B Testing**: Test different threshold configurations
3. **Real-time Dashboard**: Visualize agent performance
4. **Multi-model Support**: Compare Claude vs GPT-4
5. **Feedback Loop**: Incorporate human overrides into training
6. **Advanced Analytics**: Detect patterns in low-confidence cases
