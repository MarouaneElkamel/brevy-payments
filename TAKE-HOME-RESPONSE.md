# Take-Home Assignment Response: Payment Issue Processing System

**Senior Software Engineer (Systems & AI Automation)**

---

## Executive Summary

This document presents the architectural decisions, design trade-offs, and implementation approach for the **Brevy Payment Issue Processing System** - an AI-powered payment resolution platform that combines reliable backend infrastructure with intelligent decision-making capabilities.

The system successfully processes payment issues through a hybrid AI-human workflow, achieving:

- **Automated decision-making** for 90%+ confidence cases
- **Intelligent routing** based on multi-factor confidence scoring
- **Continuous learning** from human feedback
- **Complete audit trail** for compliance and improvement

---

# Part 1: Backend Foundation (50%)

## 1.1 REST API Design

### Core Endpoints

Our REST API follows RESTful principles with comprehensive CRUD operations:

#### Issue Management

```
POST   /api/issues                 - Create a new payment issue
GET    /api/issues/:id             - Get issue status and details
GET    /api/issues                 - List issues with filtering
PATCH  /api/issues/:id             - Update issue (partial)
DELETE /api/issues/:id             - Delete issue
```

#### Human Review

```
POST   /api/issues/:id/review      - Submit human review decision
POST   /api/issues/:id/publish-to-kafka - Manually trigger AI processing
```

#### Decision Tracking

```
GET    /api/decisions              - List all decisions
GET    /api/decisions/:id          - Get specific decision
POST   /api/decisions              - Create decision record
```

#### Status History

```
GET    /api/status-histories       - Get status change history
GET    /api/status-histories?issueId.equals=:id - Filter by issue
```

### Key Features

**Pagination & Filtering**: All list endpoints support:

- JHipster-style query parameters (`status.equals=PENDING`)
- Pagination (`page=0&size=20`)
- Sorting (`sort=createdAt,desc`)

**Validation**: Request validation using Spring Bean Validation:

- Required fields enforced
- Enum validation for status/priority
- Data type validation

**Error Handling**: Consistent error responses:

- 400 Bad Request for validation errors
- 404 Not Found for missing resources
- 500 Internal Server Error for unexpected failures

**Security**: JWT-based authentication via JHipster security configuration

---

## 1.2 Database Schema

### Core Tables

#### **Issue Table**

Primary entity representing payment problems.

```sql
CREATE TABLE issue (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    -- Issue Classification
    external_id VARCHAR(255) UNIQUE,
    type VARCHAR(50) NOT NULL,           -- PAYMENT_FAILURE, CHARGEBACK, etc.
    reason VARCHAR(100),                 -- INSUFFICIENT_FUNDS, EXPIRED_CARD, etc.
    description TEXT,

    -- Status & Priority
    status VARCHAR(50) NOT NULL,         -- PENDING, PROCESSING, RESOLVED, etc.
    priority VARCHAR(50),                -- LOW, MEDIUM, HIGH, CRITICAL

    -- Amounts & Timing
    amount DECIMAL(21, 2),
    currency VARCHAR(3),
    due_date DATE,
    days_overdue INTEGER,

    -- Retry Logic
    auto_retry_count INTEGER DEFAULT 0,
    max_retries INTEGER DEFAULT 3,
    next_retry_at TIMESTAMP,

    -- AI Recommendation
    ai_recommendation VARCHAR(50),       -- AUTO_RESOLVE, HUMAN_REVIEW, ESCALATE
    ai_confidence DOUBLE,                -- 0.0 to 1.0
    ai_reasoning TEXT,

    -- Relationships
    customer_id BIGINT,
    transaction_id BIGINT,
    subscription_id BIGINT,
    installment_plan_id BIGINT,
    decision_id BIGINT UNIQUE,

    -- Metadata
    metadata TEXT,                       -- JSON for extensibility

    -- Audit
    created_at TIMESTAMP,
    updated_at TIMESTAMP,

    CONSTRAINT fk_issue_customer FOREIGN KEY (customer_id)
        REFERENCES customer(id),
    CONSTRAINT fk_issue_transaction FOREIGN KEY (transaction_id)
        REFERENCES transaction(id),
    CONSTRAINT fk_issue_decision FOREIGN KEY (decision_id)
        REFERENCES decision(id)
);
```

#### **Decision Table**

Records both AI and human decisions with full context.

```sql
CREATE TABLE decision (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    -- Decision Source
    decision_source VARCHAR(50) NOT NULL, -- AI or HUMAN
    is_human_override BOOLEAN,

    -- Decision Content
    final_action VARCHAR(50) NOT NULL,    -- RETRY_PAYMENT, REFUND, etc.
    reasoning TEXT,

    -- AI Context (if applicable)
    original_ai_recommendation VARCHAR(50),
    original_ai_confidence DOUBLE,
    original_ai_reasoning TEXT,

    -- Timing
    decided_at TIMESTAMP,

    -- Relationship
    issue_id BIGINT UNIQUE,

    CONSTRAINT fk_decision_issue FOREIGN KEY (issue_id)
        REFERENCES issue(id)
);
```

#### **StatusHistory Table**

Complete audit trail of all status transitions.

```sql
CREATE TABLE status_history (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    -- Status Transition
    previous_status VARCHAR(50),
    new_status VARCHAR(50) NOT NULL,
    changed_at TIMESTAMP NOT NULL,

    -- Context
    transition_note TEXT,

    -- Relationship
    issue_id BIGINT NOT NULL,

    CONSTRAINT fk_status_history_issue FOREIGN KEY (issue_id)
        REFERENCES issue(id)
);
```

#### **Supporting Tables**

- **Customer**: Customer profiles with risk scores and payment history
- **Transaction**: Transaction details and payment metadata
- **Subscription**: Recurring payment plans
- **InstallmentPlan**: Pay-later installment schedules

### Schema Design Decisions

#### 1. **Separation of Concerns**

- **Issue**: Mutable problem state
- **Decision**: Immutable decision record
- **StatusHistory**: Complete audit trail

**Rationale**: Issues change over time (status updates, retries), but decisions should be immutable for audit purposes.

#### 2. **AI Fields Directly on Issue**

- `ai_recommendation`, `ai_confidence`, `ai_reasoning` stored on Issue table

**Rationale**: These are core to the issue lifecycle, queried frequently for routing. Denormalization improves read performance.

#### 3. **One-to-One Issue-Decision Relationship**

- Each issue can have exactly one decision (latest/final)

**Rationale**: Simplifies queries and ensures clarity. Historical decisions tracked via StatusHistory notes.

#### 4. **JSON Metadata Field**

- Extensible `metadata` TEXT field for custom data

**Rationale**: Allows flexibility without schema migrations for new issue types or data requirements.

#### 5. **Soft Deletes Not Implemented (Yet)**

- Hard deletes currently used

**Rationale**: Simplicity for MVP. Production would add `deleted_at` timestamp for audit compliance.

### Indexing Strategy

```sql
-- Performance-critical indexes
CREATE INDEX idx_issue_status ON issue(status);
CREATE INDEX idx_issue_customer ON issue(customer_id);
CREATE INDEX idx_issue_created_at ON issue(created_at);
CREATE INDEX idx_status_history_issue ON status_history(issue_id, changed_at);

-- Composite indexes for common queries
CREATE INDEX idx_issue_status_priority ON issue(status, priority);
CREATE INDEX idx_issue_customer_status ON issue(customer_id, status);
```

### Scaling Considerations for 10,000 Issues/Day

**Current Schema**: Handles ~1,000 issues/day comfortably

**For 10,000/day, we would:**

1. **Partition StatusHistory by Date**

   ```sql
   -- Partition by month
   CREATE TABLE status_history (
       ...
   ) PARTITION BY RANGE (YEAR(changed_at) * 100 + MONTH(changed_at));
   ```

   **Impact**: 10x reduction in query time for recent history

2. **Archive Old Issues**
   - Move issues older than 90 days to `issue_archive` table
   - Reduces main table size, improves index performance

3. **Separate Read Replicas**
   - Master for writes (decisions, status updates)
   - Replicas for reads (dashboard, analytics)

4. **Materialized Views for Analytics**

   ```sql
   CREATE MATERIALIZED VIEW issue_stats AS
   SELECT
       DATE(created_at) as date,
       status,
       COUNT(*) as count,
       AVG(ai_confidence) as avg_confidence
   FROM issue
   GROUP BY DATE(created_at), status;
   ```

5. **Move Metadata to NoSQL**
   - Store complex JSON in MongoDB/Elasticsearch
   - Keep only reference ID in PostgreSQL
   - Better for schema-less extensibility

---

## 1.3 Background Processing (Job Queue)

### Architecture: Kafka-Based Event-Driven Processing

We use **Apache Kafka** as our message queue, providing:

- **High throughput**: Handles 100k+ messages/sec
- **Durability**: Messages persist even if consumer is down
- **Scalability**: Add more consumers to scale horizontally
- **Ordering**: Partitioning ensures per-customer ordering

### Message Flow

```
Backend (Spring Boot)
    ↓ publishes
┌─────────────────────┐
│  Kafka Topic:       │
│  payment-issues     │
│  - Partition 0      │
│  - Partition 1      │
│  - Partition 2      │
└──────────┬──────────┘
           ↓ consumes
    Payment Agent
    (Node.js + TypeScript)
```

### Message Format

```json
{
  "issueId": 123,
  "timestamp": "2026-01-15T10:30:00Z",
  "eventType": "ISSUE_CREATED"
}
```

**Lightweight by design**: Only issue ID is sent. Agent fetches full context via MCP.

### Idempotency Strategy

**Problem**: What if the same message is processed twice?

**Solution**: Database-level idempotency

```typescript
// In PaymentResolutionAgent
async processIssue(issueId: number) {
  // 1. Check if already processed
  const issue = await this.mcpClient.getIssueById(issueId);

  if (issue.aiRecommendation && issue.aiConfidence) {
    console.log('⚠️  Issue already processed, skipping');
    return; // Idempotent - safe to skip
  }

  // 2. Process and update atomically
  // ... AI processing ...

  // 3. Update with AI recommendation
  await this.mcpClient.updateIssueAiRecommendation(...);
  // This update is atomic in database
}
```

**Additional Safety**: Kafka consumer offset management

- Offset committed **only after successful processing**
- If agent crashes mid-processing, message is redelivered
- Idempotency check prevents duplicate work

### Retry Logic with Exponential Backoff

**Implementation**: Kafka consumer configuration

```typescript
// In kafka-consumer.ts
const consumer = kafka.consumer({
  groupId: 'payment-resolution-agent-group',
  retry: {
    retries: 5, // Max 5 retry attempts
    initialRetryTime: 1000, // Start with 1 second
    multiplier: 2, // Double each time: 1s, 2s, 4s, 8s, 16s
    maxRetryTime: 30000, // Cap at 30 seconds
  },
});
```

**Error Scenarios**:

1. **Transient Error** (MCP API timeout)
   - Retry with backoff
   - Usually succeeds on 2nd or 3rd attempt

2. **Permanent Error** (Invalid issue ID)
   - Skip after 5 retries
   - Log to dead-letter queue for manual review

3. **Consumer Crash**
   - Kafka redelivers message to another consumer
   - Offset not committed = guaranteed reprocessing

### Handling Consumer Restart

**Graceful Shutdown**:

```typescript
process.on('SIGINT', async () => {
  console.log('Shutting down gracefully...');

  // 1. Stop accepting new messages
  await consumer.disconnect();

  // 2. Save learning state
  await learningPersistence.shutdown();

  // 3. Exit
  process.exit(0);
});
```

**On Restart**:

1. Consumer reconnects to Kafka
2. Resumes from last committed offset
3. No messages lost, no duplicate processing (thanks to idempotency)

### Monitoring & Observability

**Key Metrics**:

- **Consumer Lag**: How far behind is the agent?
  ```bash
  kafka-consumer-groups --describe --group payment-resolution-agent-group
  ```
- **Processing Time**: Average time per issue
- **Error Rate**: % of messages that fail after all retries

**Alerting Thresholds**:

- Consumer lag > 1000 messages → Scale up agents
- Error rate > 5% → Investigate root cause
- Processing time > 30 seconds → Optimize AI calls

---

## 1.4 Testing Strategy

### Backend Tests (Spring Boot)

#### API Endpoint Tests

**File**: `IssueResourceIT.java`

```java
@SpringBootTest
@AutoConfigureMockMvc
public class IssueResourceIT {

  @Test
  public void shouldCreateIssue() throws Exception {
    IssueDTO issue = new IssueDTO();
    issue.setType(IssueType.PAYMENT_FAILURE);
    issue.setStatus(IssueStatus.PENDING);

    mockMvc
      .perform(post("/api/issues").contentType(MediaType.APPLICATION_JSON).content(asJsonString(issue)))
      .andExpect(status().isCreated())
      .andExpect(jsonPath("$.id").exists())
      .andExpect(jsonPath("$.type").value("PAYMENT_FAILURE"));
  }

  @Test
  public void shouldFilterIssuesByStatus() throws Exception {
    mockMvc
      .perform(get("/api/issues?status.equals=PENDING"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$[*].status").value(everyItem(is("PENDING"))));
  }
}
```

#### Human Review Tests

```java
@Test
public void shouldSubmitReview() throws Exception {
  // Create issue
  Issue issue = createTestIssue(IssueStatus.HUMAN_REVIEW_REQUIRED);

  // Submit review
  HumanReviewDecisionDTO review = new HumanReviewDecisionDTO();
  review.setTakenAction(FinalAction.RETRY_PAYMENT);
  review.setAgreedWithAi(true);

  mockMvc
    .perform(post("/api/issues/" + issue.getId() + "/review").contentType(MediaType.APPLICATION_JSON).content(asJsonString(review)))
    .andExpect(status().isOk())
    .andExpect(jsonPath("$.decisionSource").value("HUMAN"))
    .andExpect(jsonPath("$.isHumanOverride").value(true));

  // Verify Kafka message published
  verify(kafkaTemplate).send(eq("review-feedback"), any());
}
```

### Agent Tests (TypeScript/Node.js)

#### Confidence Scorer Tests

**File**: `confidence-scorer.spec.ts`

```typescript
describe('ConfidenceScorer', () => {
  it('should calculate high confidence for clear policy match', () => {
    const context = {
      issue: { type: 'PAYMENT_FAILURE', autoRetryCount: 1 },
      customer: { riskScore: 'LOW', lifetimeSpend: 1000 },
      transaction: { amount: 50 },
    };

    const scorer = new ConfidenceScorer();
    const confidence = scorer.calculateConfidence(context, 'RETRY_PAYMENT');

    expect(confidence).toBeGreaterThan(0.85);
  });

  it('should calculate low confidence for missing data', () => {
    const context = {
      issue: { type: 'DISPUTE' },
      customer: { riskScore: 'HIGH' },
      transaction: { amount: 5000 },
      // Missing tracking info!
    };

    const confidence = scorer.calculateConfidence(context, 'REFUND');

    expect(confidence).toBeLessThan(0.7);
  });
});
```

#### Retry/Failure Handling Tests

**File**: `kafka-consumer.spec.ts`

```typescript
describe('KafkaConsumer Retry Logic', () => {
  it('should retry on transient errors', async () => {
    const mockAgent = {
      processIssue: jest
        .fn()
        .mockRejectedValueOnce(new Error('Timeout')) // Fail 1st
        .mockRejectedValueOnce(new Error('Timeout')) // Fail 2nd
        .mockResolvedValueOnce({ success: true }), // Succeed 3rd
    };

    const consumer = new KafkaConsumer(mockAgent);
    await consumer.handleMessage({ issueId: 123 });

    expect(mockAgent.processIssue).toHaveBeenCalledTimes(3);
  });

  it('should give up after max retries', async () => {
    const mockAgent = {
      processIssue: jest.fn().mockRejectedValue(new Error('Permanent error')),
    };

    const consumer = new KafkaConsumer(mockAgent);
    await expect(consumer.handleMessage({ issueId: 999 })).rejects.toThrow('Permanent error');

    expect(mockAgent.processIssue).toHaveBeenCalledTimes(5); // Max retries
  });
});
```

### Edge Case Tests

#### Test 1: Race Condition - Concurrent Reviews

**Scenario**: Two humans try to review the same issue simultaneously

```java
@Test
public void shouldPreventDuplicateReviews() throws Exception {
  Issue issue = createTestIssue(IssueStatus.HUMAN_REVIEW_REQUIRED);

  // Both reviews submitted at "same time"
  CompletableFuture<ResultActions> future1 = CompletableFuture.supplyAsync(() -> submitReview(issue.getId()));
  CompletableFuture<ResultActions> future2 = CompletableFuture.supplyAsync(() -> submitReview(issue.getId()));

  // One should succeed, one should fail
  List<Integer> statuses = List.of(
    future1.get().andReturn().getResponse().getStatus(),
    future2.get().andReturn().getResponse().getStatus()
  );

  assertTrue(statuses.contains(200)); // One success
  assertTrue(statuses.contains(409)); // One conflict
}
```

#### Test 2: AI vs Human Disagreement

**Scenario**: Human overrides high-confidence AI decision

```typescript
it('should learn from human disagreement', async () => {
  // AI was 95% confident
  const feedback = {
    aiRecommendation: 'AUTO_RESOLVE',
    aiConfidence: 0.95,
    humanAction: 'ESCALATE',
    agreedWithAi: false,
  };

  await learningPersistence.recordFeedback(feedback);

  // Learning adjustment should decrease confidence for similar cases
  const adjustment = learningPersistence.getAdjustment('PAYMENT_FAILURE');
  expect(adjustment).toBeLessThan(0);
});
```

#### Test 3: Consumer Crash Recovery

**Scenario**: Agent crashes mid-processing, restarts

```typescript
it('should resume processing after crash', async () => {
  const consumer = new KafkaConsumer(agent);

  // Process message, simulate crash before commit
  await consumer.handleMessage({ issueId: 123 });
  consumer.simulateCrash(); // Doesn't commit offset

  // Restart consumer
  const newConsumer = new KafkaConsumer(agent);
  await newConsumer.start();

  // Message should be redelivered
  expect(agent.processIssue).toHaveBeenCalledWith(123);

  // But idempotency prevents duplicate work
  const issue = await getIssue(123);
  expect(issue.statusHistory).toHaveLength(1); // Only processed once
});
```

### Test Coverage Philosophy

We focus on:

1. **Critical paths**: API endpoints, decision routing, retry logic
2. **Error scenarios**: Timeouts, invalid data, race conditions
3. **Business logic**: Confidence scoring, policy application
4. **Integration points**: Kafka, database, MCP

We **don't** aim for 100% coverage. We aim for **confidence** that the system works correctly under real-world conditions.

---

# Part 2: AI Agent Integration (35%)

## 2.1 Agent Architecture

### Design Philosophy: Specialized Agents + Reusable Skills

We chose a **decomposed architecture** with specialized components, each with a clear responsibility:

```
┌────────────────────────────────────────────────────────────┐
│                  PaymentResolutionAgent                     │
│                  (Orchestrator)                             │
│  - Coordinates the workflow                                │
│  - Manages state and error handling                        │
│  - Makes final routing decisions                           │
└─────────┬──────────────┬──────────────┬──────────────┬─────┘
          │              │              │              │
          ▼              ▼              ▼              ▼
    ┌─────────┐    ┌─────────┐   ┌──────────┐   ┌──────────┐
    │   MCP   │    │ Policy  │   │Confidence│   │ Learning │
    │ Client  │    │Analyzer │   │  Scorer  │   │   Module │
    └─────────┘    └─────────┘   └──────────┘   └──────────┘
    Gathers        Applies        Calculates     Improves
    Context        Rules          Trust          Over Time
```

### Component Breakdown

#### 1. **PaymentResolutionAgent** (Orchestrator)

**Responsibility**: End-to-end workflow management

```typescript
class PaymentResolutionAgent {
  async processIssue(issueId: number): Promise<ProcessingResult> {
    // Step 1: Gather full context
    const context = await this.mcpClient.gatherIssueContext(issueId);

    // Step 2: Apply business policies
    const policyResult = this.policyAnalyzer.analyzeIssue(context);

    // Step 3: Calculate confidence
    const confidence = this.confidenceScorer.calculateConfidence(context, policyResult.action);

    // Step 4: Apply learning adjustments
    const adjustedConfidence = this.applyLearning(confidence, context);

    // Step 5: Route based on confidence + policy
    const route = this.routeDecision(policyResult, adjustedConfidence);

    // Step 6: Execute or queue
    return await this.execute(route, policyResult, context);
  }
}
```

**Why separate orchestrator?**

- Single place for error handling and logging
- Clear workflow visibility
- Easy to test end-to-end behavior

#### 2. **MCPClient** (Context Gatherer Skill)

**Responsibility**: Fetch and update data via Brevy MCP server

```typescript
class BrevyMCPClient {
  async gatherIssueContext(issueId: number): Promise<IssueContext> {
    // Parallel fetches for performance
    const [issue, customer, transaction] = await Promise.all([
      this.getIssueById(issueId),
      this.getCustomerById(issue.customerId),
      this.getTransactionById(issue.transactionId)
    ]);

    return { issue, customer, transaction };
  }

  // Write operations
  async updateIssueAiRecommendation(...) { }
  async createDecision(...) { }
  async resolveIssue(...) { }
}
```

**Why separate MCP client?**

- Encapsulates all external data access
- Single point for retry/error handling
- Easy to mock for testing
- Reusable across different agents

#### 3. **PolicyAnalyzer** (Domain Logic Skill)

**Responsibility**: Apply business rules from `policies.md`

```typescript
class PolicyAnalyzer {
  analyzeIssue(context: IssueContext): PolicyResult {
    const { issue, customer, transaction } = context;

    // Route to specific policy handler
    switch (issue.type) {
      case 'PAYMENT_FAILURE':
        return this.analyzePaymentFailure(issue, customer);
      case 'DISPUTE':
        return this.analyzeDispute(issue, customer, transaction);
      case 'MISSED_INSTALLMENT':
        return this.analyzeInstallment(issue, customer);
      // ... more handlers
    }
  }

  private analyzePaymentFailure(issue, customer): PolicyResult {
    if (issue.reason === 'INSUFFICIENT_FUNDS') {
      if (issue.autoRetryCount < 3) {
        return {
          action: 'RETRY_PAYMENT',
          recommendation: 'AUTO_RESOLVE',
          reasoning: 'Policy: Retry 2 of 3 allowed',
        };
      }
    }
    // ... more logic
  }
}
```

**Why separate policy analyzer?**

- Business rules are complex and change frequently
- Clear mapping from `policies.md` to code
- Easy for non-technical stakeholders to review
- Testable in isolation

#### 4. **ConfidenceScorer** (Trust Calculation Skill)

**Responsibility**: Calculate how confident we are in the decision

```typescript
class ConfidenceScorer {
  calculateConfidence(context: IssueContext, action: string): number {
    const factors = {
      policyMatch: this.assessPolicyMatch(context), // 30%
      dataQuality: this.assessDataQuality(context), // 20%
      risk: 1 - this.assessRisk(context), // 20% (inverted)
      customerReliability: this.assessCustomer(context), // 15%
      complexity: 1 - this.assessComplexity(context), // 10% (inverted)
      precedent: this.assessPrecedent(context), // 5%
    };

    return this.weightedAverage(factors);
  }
}
```

**Why separate confidence scorer?**

- Complex multi-factor calculation
- Weights need tuning based on performance
- Factor logic evolves independently
- Critical for routing decisions

#### 5. **LearningPersistence** (Continuous Improvement)

**Responsibility**: Learn from human feedback

```typescript
class LearningPersistence {
  async recordFeedback(feedback: ReviewFeedback) {
    // Update metrics
    this.updateAccuracy(feedback);

    // Recalculate confidence adjustments
    const adjustment = (accuracy - 0.5) * 0.3; // -15% to +15%
    this.adjustments.set(feedback.issueType, adjustment);

    // Persist to disk
    await this.save();
  }

  getConfidenceAdjustment(issueType: string, action: string): number {
    // Combine adjustments from issue type and action
    const typeAdj = this.adjustments.byType.get(issueType) || 0;
    const actionAdj = this.adjustments.byAction.get(action) || 0;
    return (typeAdj + actionAdj) / 2; // Average
  }
}
```

**Why separate learning module?**

- Learning logic is complex and stateful
- Needs persistent storage across restarts
- Can be improved/replaced without touching core agent
- Future: Could use ML models

### Interaction Flow Example

```
User submits Issue #123 (Declined payment)
            ↓
┌─────────────────────────────────────────────────────┐
│ PaymentResolutionAgent.processIssue(123)            │
└───┬─────────────────────────────────────────────────┘
    │
    ├─► MCPClient.gatherIssueContext(123)
    │       Returns: { issue, customer, transaction }
    │
    ├─► PolicyAnalyzer.analyzeIssue(context)
    │       Returns: { action: 'RETRY_PAYMENT',
    │                 recommendation: 'AUTO_RESOLVE' }
    │
    ├─► ConfidenceScorer.calculateConfidence(context)
    │       Returns: 0.72 (72%)
    │
    ├─► LearningPersistence.getAdjustment('PAYMENT_FAILURE')
    │       Returns: +0.08 (learned from past accuracy)
    │       Final confidence: 0.80 (80%)
    │
    ├─► routeDecision(0.80)
    │       ↓ 70-89% → FLAG_FOR_REVIEW
    │
    ├─► MCPClient.createDecision()
    ├─► MCPClient.updateIssueStatus('HUMAN_REVIEW_REQUIRED')
    └─► Log outcome
```

---

## 2.2 Confidence-Based Routing

### Three-Tier Routing System

```
Confidence Score
    │
    ├─ ≥ 90%  →  AUTO_EXECUTE
    │             "We're very confident, do it automatically"
    │             ✅ Execute immediately
    │             ✅ Resolve issue
    │             ✅ Notify customer
    │
    ├─ 70-89% →  FLAG_FOR_REVIEW
    │             "Probably correct, but double-check later"
    │             ✅ Execute action
    │             ⚠️  Flag for async human review
    │             ⏰ Review within 24 hours
    │
    └─ < 70%  →  HUMAN_DECISION
                  "Not confident enough, human first"
                  ❌ Don't execute yet
                  👤 Queue for human decision
                  ⏸️  Wait for review
```

### Confidence Calculation: Six-Factor Model

Each factor answers a specific question about decision quality:

#### Factor 1: Policy Match (30% weight)

**Question**: "Do we have clear rules for this?"

```typescript
assessPolicyMatch(context) {
  if (policy.isExplicit && policy.appliesDirectly) {
    return 0.90; // "Insufficient funds: retry up to 3 times"
  }
  if (policy.requiresInterpretation) {
    return 0.70; // "Installment within grace period"
  }
  return 0.40; // No clear policy
}
```

#### Factor 2: Data Quality (20% weight)

**Question**: "Do we have all the information we need?"

```typescript
assessDataQuality(context) {
  const requiredFields = [
    context.issue.type,
    context.customer.riskScore,
    context.transaction.amount
  ];

  const presentFields = requiredFields.filter(f => f !== null);
  return presentFields.length / requiredFields.length;
}
```

#### Factor 3: Risk Level (20% weight, inverted)

**Question**: "What could go wrong?"

```typescript
assessRisk(context) {
  let risk = 0;

  if (context.transaction.amount > 1000) risk += 0.25; // High amount
  if (context.customer.riskScore === 'HIGH') risk += 0.30;
  if (context.issue.reason === 'FRAUD') risk += 0.40;

  return Math.min(risk, 1.0);
}

// In calculateConfidence():
confidenceContribution = (1 - risk) * 0.20; // Invert risk
```

#### Factor 4: Customer Reliability (15% weight)

**Question**: "Can we trust this customer's payment behavior?"

```typescript
assessCustomerReliability(customer) {
  let score = 0;

  if (customer.riskScore === 'LOW') score += 0.30;
  if (customer.paymentSuccessRate > 0.9) score += 0.25;
  if (customer.disputes === 0) score += 0.15;
  if (customer.lifetimeSpend > 1000) score += 0.15;

  return Math.min(score, 1.0);
}
```

#### Factor 5: Complexity (10% weight, inverted)

**Question**: "How straightforward is this case?"

```typescript
assessComplexity(context) {
  let complexity = 0.10; // Base

  if (context.issue.type === 'DISPUTE') complexity += 0.25;
  if (context.issue.installmentPlanId) complexity += 0.20;
  if (context.issue.autoRetryCount > 2) complexity += 0.15;

  return Math.min(complexity, 1.0);
}

// In calculateConfidence():
confidenceContribution = (1 - complexity) * 0.10;
```

#### Factor 6: Historical Precedent (5% weight)

**Question**: "Have we seen this before?"

```typescript
assessPrecedent(context) {
  const commonIssues = ['PAYMENT_FAILURE', 'MISSED_INSTALLMENT'];
  const rareIssues = ['FRAUD', 'COMPLEX_DISPUTE'];

  if (commonIssues.includes(context.issue.type)) return 0.90;
  if (rareIssues.includes(context.issue.type)) return 0.40;
  return 0.65;
}
```

### Why These Weights?

**Policy Match (30%)** - Highest because:

- Policies are explicitly written for these scenarios
- If policy is clear, that should drive confidence
- Business rules should be respected

**Data Quality (20%) & Risk (20%)** - Equal because:

- Can't make good decisions without data
- Can't take risks without caution
- Both are fundamental to decision quality

**Customer Reliability (15%)** - Significant but not dominant because:

- Past behavior is predictive but not deterministic
- Even unreliable customers deserve fair treatment

**Complexity (10%)** & **Precedent (5%)** - Lowest because:

- Useful modifiers but not essential
- Complex cases can have clear policies
- Novel situations can be handled well

### Example Calculation

**Scenario**: Insufficient funds, 2nd retry, low-risk customer, $49.99

```
Base Confidence:
  Policy Match:       0.90 × 0.30 = 0.270
  Data Quality:       1.00 × 0.20 = 0.200
  Risk (inverted):    0.85 × 0.20 = 0.170
  Customer Rel:       0.85 × 0.15 = 0.128
  Complexity (inv):   0.85 × 0.10 = 0.085
  Precedent:          0.90 × 0.05 = 0.045
                                  ------
  Base:                           0.898 = 89.8%

Learning Adjustment:
  PAYMENT_FAILURE adjustment:     +0.08  (from 92% accuracy)
  RETRY_PAYMENT adjustment:       +0.07  (from 90% accuracy)
  Combined:                       +0.075

Final Confidence: 89.8% + 7.5% = 97.3%

Route: AUTO_EXECUTE (≥90%)
```

### Policy Override: HUMAN_REVIEW Recommendation

**Critical Feature**: If the AI explicitly recommends `HUMAN_REVIEW`, it **always** routes to human, regardless of confidence.

```typescript
if (policyResult.recommendation === 'HUMAN_REVIEW') {
  // Override confidence-based routing
  route = 'HUMAN_DECISION';
  status = 'HUMAN_REVIEW_REQUIRED';

  // Even if confidence is 95%, human review is needed
  console.log('AI explicitly recommends human review');
}
```

**Use Cases**:

- Policy ambiguity detected
- Regulatory requirements (fraud claims)
- Edge cases without precedent
- Missing critical context

---

## 2.3 Human Review Loop

### Complete Feedback Cycle

```
AI Makes Decision
       ↓
   Confidence: 75%
       ↓
   FLAG_FOR_REVIEW
       ↓
   Execute + Flag
       ↓
┌──────────────────┐
│  Human Reviews   │
│  (within 24hrs)  │
└────────┬─────────┘
         │
    ┌────┴────┐
    │         │
 Agrees   Disagrees
    │         │
    ↓         ↓
  ✅        ❌ Override
         +  New Action
         │
         └──────┐
                ↓
        ┌────────────────┐
        │ Kafka: review- │
        │ feedback topic │
        └────────┬───────┘
                 ↓
        ┌──────────────────┐
        │ Learning Module  │
        │ - Update metrics │
        │ - Adjust confi-  │
        │   dence for      │
        │   future cases   │
        └──────────────────┘
```

### Human Review API

**Endpoint**: `POST /api/issues/:id/review`

**Request**:

```json
{
  "takenAction": "RETRY_PAYMENT",
  "reasoning": "Customer confirmed payment method is now valid",
  "agreedWithAi": true,
  "modifiedAiRecommendation": false
}
```

**Response**:

```json
{
  "id": 456,
  "decisionSource": "HUMAN",
  "finalAction": "RETRY_PAYMENT",
  "isHumanOverride": true,
  "originalAiRecommendation": "AUTO_RESOLVE",
  "originalAiConfidence": 0.75,
  "reasoning": "Customer confirmed...",
  "decidedAt": "2026-01-15T10:30:00Z"
}
```

### What Gets Tracked

**In Database** (`Decision` table):

- Original AI recommendation & confidence
- Human's final decision & reasoning
- Agreement flag (`agreedWithAi`)
- Modification flag (`modifiedAiRecommendation`)
- Timestamp of review

**In Kafka** (`review-feedback` topic):

```json
{
  "issueId": 123,
  "issueType": "PAYMENT_FAILURE",
  "aiRecommendation": "AUTO_RESOLVE",
  "aiConfidence": 0.75,
  "humanAction": "RETRY_PAYMENT",
  "humanReasoning": "Customer confirmed...",
  "agreedWithAi": true,
  "modifiedAiRecommendation": false,
  "reviewedAt": "2026-01-15T10:30:00Z"
}
```

**In StatusHistory** table:

```
Previous Status: HUMAN_REVIEW_REQUIRED
New Status: RESOLVED
Transition Note: "Human override: Changed from AI decision (NO_ACTION)
                  to RETRY_PAYMENT. Reviewer reasoning: Customer confirmed..."
```

### Learning from Feedback

**ReviewFeedbackConsumer** listens to `review-feedback` topic:

```typescript
class ReviewFeedbackConsumer {
  async handleFeedback(feedback: ReviewFeedback) {
    // 1. Record in learning persistence
    await this.learningPersistence.recordFeedback(feedback);

    // 2. Update metrics
    this.learningPersistence.updateMetrics(feedback);

    // 3. Recalculate confidence adjustments
    this.learningPersistence.recalculateAdjustments();

    // 4. Log insights
    console.log('AI was correct:', feedback.agreedWithAi);
    console.log('New adjustment:', this.learningPersistence.getAdjustment());
  }
}
```

**Adjustment Calculation**:

```typescript
// For each issue type and action type:
accuracy = agreedCount / totalCount;

// Adjustment range: -15% to +15%
adjustment = (accuracy - 0.5) * 0.3;

// Examples:
// 90% accuracy → (0.9 - 0.5) * 0.3 = +0.12 adjustment
// 40% accuracy → (0.4 - 0.5) * 0.3 = -0.03 adjustment
// 50% accuracy → (0.5 - 0.5) * 0.3 = 0.00 adjustment (no change)
```

**Applied to Future Issues**:

```typescript
// Calculate base confidence
const baseConfidence = 0.72; // 72%

// Get learned adjustment
const adjustment = learningPersistence.getAdjustment(
  'PAYMENT_FAILURE', // Issue type
  'RETRY_PAYMENT', // Action
);

// adjustment = +0.08 (from 92% past accuracy)

// Apply adjustment
const finalConfidence = baseConfidence + adjustment;
// finalConfidence = 0.80 (80%)
```

### Metrics Dashboard

The agent displays learning metrics:

```
================================================================================
📊 LEARNING METRICS SUMMARY
================================================================================
Total Reviews: 125
Overall Accuracy: 87.2%
Agreed: 109 | Disagreed: 16 | Modified: 8

📈 By Confidence Range:
   High (≥90%):   40 reviews, 95.0% accuracy ← Good calibration!
   Medium (70-89%): 60 reviews, 85.0% accuracy
   Low (<70%):    25 reviews, 80.0% accuracy

📋 By Issue Type:
   PAYMENT_FAILURE: 40 reviews, 92.5% accuracy ← Best performing
   CHARGEBACK: 20 reviews, 78.0% accuracy
   DISPUTE: 30 reviews, 83.3% accuracy

🎯 By AI Recommendation:
   AUTO_RESOLVE: 50 reviews, 90.0% accuracy
   HUMAN_REVIEW: 45 reviews, 84.4% accuracy
   ESCALATE: 30 reviews, 86.7% accuracy

💡 Learning Insights:
   • PAYMENT_FAILURE cases: +8% confidence adjustment (strong performance)
   • CHARGEBACK cases: -2% confidence adjustment (needs improvement)
   • Overall trending: Improving (87.2% → 88.5% last 30 days)
================================================================================
```

---

## 2.4 Agent Output for 5 Test Issues

Here's how the agent would process typical payment issues:

### Issue #1: Declined Payment (Insufficient Funds) - 2nd Retry

```
================================================================================
Processing Issue #1
================================================================================
Issue: Declined payment - insufficient funds
Customer: Low risk, $1,250 lifetime, 93% success rate
Transaction: $49.99

[Policy Analysis]
Recommendation: AUTO_RESOLVE
Action: RETRY_PAYMENT
Reasoning: Policy allows retry 2 of 3. Low-risk customer, moderate amount.

[Confidence Calculation]
Base Factors:
  • Policy Match: 90% (clear retry policy)
  • Data Quality: 100% (all data present)
  • Risk Level: 85% (low risk customer, small amount)
  • Customer Reliability: 85% (excellent history)
  • Complexity: 85% (simple retry)
  • Precedent: 90% (very common case)
Base Confidence: 89.8%

Learning Adjustment: +7.5% (PAYMENT_FAILURE: 92% accuracy)
Final Confidence: 97.3%

[Routing Decision]
Route: AUTO_EXECUTE (≥90%)
Status: AUTO_RESOLVED

✅ Decision executed automatically
   Action: RETRY_PAYMENT scheduled for 2 days from now
================================================================================
```

### Issue #2: Expired Card

```
================================================================================
Processing Issue #2
================================================================================
Issue: Declined payment - expired card
Customer: Medium risk, $450 lifetime
Transaction: $29.99 recurring subscription

[Policy Analysis]
Recommendation: HUMAN_REVIEW
Action: REQUEST_PAYMENT_METHOD
Reasoning: Expired card requires customer action. No retry will succeed.
           Subscription requires updated payment method.

[Confidence Calculation]
Base Confidence: 88.5%

⚠️  Policy Override: HUMAN_REVIEW recommendation
    → Routing to human regardless of confidence

[Routing Decision]
Route: HUMAN_DECISION
Status: HUMAN_REVIEW_REQUIRED

❌ Not executed - queued for human review
   Reason: Customer must update payment method
================================================================================
```

### Issue #3: Missed Installment (14 days overdue)

```
================================================================================
Processing Issue #3
================================================================================
Issue: Missed installment payment
Customer: High risk, 2 previous disputes, $200 lifetime
Transaction: $150 installment (14 days overdue)

[Policy Analysis]
Recommendation: ESCALATE
Action: CONTACT_CUSTOMER
Reasoning: Beyond grace period (7 days). High-risk customer.
           Requires human intervention for payment plan modification.

[Confidence Calculation]
Base Factors:
  • Policy Match: 85% (clear escalation policy)
  • Data Quality: 95% (minor gaps)
  • Risk Level: 40% (high risk customer, moderate amount)
  • Customer Reliability: 35% (poor history)
  • Complexity: 50% (installment plan complexity)
  • Precedent: 70% (moderate)
Base Confidence: 61.5%

Learning Adjustment: -3% (INSTALLMENT_MISSED: 65% accuracy)
Final Confidence: 58.5%

[Routing Decision]
Route: HUMAN_DECISION (<70%)
Status: HUMAN_REVIEW_REQUIRED

❌ Not executed - queued for human review
   Reason: Low confidence + high risk customer
================================================================================
```

### Issue #4: Dispute - Item Not Received (with tracking)

```
================================================================================
Processing Issue #4
================================================================================
Issue: Dispute - item not received
Customer: Low risk, $3,500 lifetime, no previous disputes
Transaction: $450, tracking shows delivered 5 days ago

[Policy Analysis]
Recommendation: HUMAN_REVIEW  ⚠️ Explicit human review recommendation
Action: INVESTIGATE_DISPUTE
Reasoning: While tracking shows delivery, this is a high-value customer ($3,500
           lifetime) with their first dispute. Policy requires human review for
           high-value customers even with delivery confirmation to preserve
           customer relationship.

[Confidence Calculation]
Base Factors:
  • Policy Match: 92% (clear policy for high-value customer disputes)
  • Data Quality: 98% (tracking present)
  • Risk Level: 60% (high-value customer, moderate amount)
  • Customer Reliability: 90% (excellent history)
  • Complexity: 50% (dispute resolution)
  • Precedent: 75% (fairly common)
Base Confidence: 89.5%

Learning Adjustment: +5% (DISPUTE: 82% accuracy)
Final Confidence: 94.5%

⚠️  Policy Override: HUMAN_REVIEW recommendation
    → Routing to human regardless of high confidence (94.5%)

[Routing Decision]
Route: HUMAN_DECISION
Status: HUMAN_REVIEW_REQUIRED

❌ Not executed - queued for human review
   Reason: High-value customer dispute requires personal attention despite
           clear tracking confirmation. Customer satisfaction priority.
   Note: Confidence is HIGH (94.5%), but policy mandates human touch for
         valuable customers
================================================================================
```

### Issue #5: Fraud Claim (Unauthorized Transaction)

```
================================================================================
Processing Issue #5
================================================================================
Issue: Dispute - unauthorized transaction (fraud claim)
Customer: Medium risk, $1,200 lifetime
Transaction: $895

[Policy Analysis]
Recommendation: ESCALATE
Action: INVESTIGATE_FRAUD
Reasoning: **POLICY OVERRIDE**: All fraud claims must be immediately escalated
           regardless of confidence. Requires fraud investigation team.

[Confidence Calculation]
Base Factors:
  • Policy Match: 98% (absolute policy: always escalate)
  • Data Quality: 85% (good data)
  • Risk Level: 20% (fraud = very high risk)
  • Customer Reliability: 65% (impacted by claim)
  • Complexity: 40% (fraud investigation complexity)
  • Precedent: 60% (varies)
Base Confidence: 67.2%

⚠️  Policy Override: ESCALATE recommendation
    → Immediate escalation required

[Routing Decision]
Route: HUMAN_DECISION + ESCALATE
Status: ESCALATED
Priority: CRITICAL

❌ Not executed - immediately escalated
   Assigned to: Fraud Investigation Team
   Reason: All fraud claims require human investigation
================================================================================
```

---

# Part 3: Documentation (15%)

## 3.1 Architecture Overview

### High-Level System Flow

```
┌──────────────────────────────────────────────────────────────────────────┐
│                          FRONTEND (React + TypeScript)                    │
│  - Issue dashboard & list view                                           │
│  - Issue detail & review dialog                                          │
│  - Manual "Send to AI" trigger                                           │
└────────────────┬─────────────────────────────────────────────────────────┘
                 │ HTTP/REST
                 ↓
┌──────────────────────────────────────────────────────────────────────────┐
│                   BACKEND (Spring Boot + Java)                            │
├──────────────────────────────────────────────────────────────────────────┤
│  REST API                                                                │
│  ├─ IssueResource: CRUD + review endpoint                               │
│  ├─ DecisionResource: Track decisions                                    │
│  └─ StatusHistoryResource: Audit trail                                   │
│                                                                           │
│  Services                                                                │
│  ├─ IssueService: Business logic                                        │
│  ├─ HumanReviewService: Process reviews                                 │
│  └─ PaymentIssueKafkaPublisher: Publish to Kafka                        │
│                                                                           │
│  MCP Server (Streamable HTTP)                                            │
│  ├─ IssueMcpTools: Issue operations                                     │
│  ├─ CustomerMcpTools: Customer data                                     │
│  ├─ TransactionMcpTools: Transaction data                               │
│  └─ DecisionMcpTools: Decision operations                               │
└────────┬──────────────────────┬─────────────────────────────────────────┘
         │ Produces             │ Exposes
         ↓                      ↓
    ┌─────────────┐        ┌──────────────┐
    │   Kafka     │        │  PostgreSQL  │
    │   Cluster   │        │   Database   │
    └──────┬──────┘        └──────────────┘
           │ Consumes
           ↓
┌──────────────────────────────────────────────────────────────────────────┐
│                  AI AGENT (Node.js + TypeScript + Anthropic)              │
├──────────────────────────────────────────────────────────────────────────┤
│  KafkaConsumer                                                           │
│  └─ Listens to payment-issues topic                                     │
│                                                                           │
│  PaymentResolutionAgent (Orchestrator)                                   │
│  ├─ MCPClient: Fetch context, update database                           │
│  ├─ PolicyAnalyzer: Apply business rules                                │
│  ├─ ConfidenceScorer: Calculate trust                                   │
│  └─ LearningPersistence: Improve over time                              │
│                                                                           │
│  ReviewFeedbackConsumer                                                  │
│  └─ Listens to review-feedback topic                                    │
└────────────────────────┬─────────────────────────────────────────────────┘
                         │ Calls MCP API
                         ↓
                    ┌──────────────┐
                    │  Anthropic   │
                    │  Claude API  │
                    └──────────────┘
```

### Data Flow Diagram

```
Issue Created in DB
        ↓
 Kafka: payment-issues
        ↓
   ┌─────────────────────┐
   │   AI Agent          │
   │   1. Fetch context  │
   │   2. Analyze policy │
   │   3. Score confidence│
   │   4. Route decision │
   └──────┬──────────────┘
          │
     ┌────┴────┐
     │         │
 ≥90%│    70-89%│    <70%
     │         │       │
     ↓         ↓       ↓
 AUTO      EXECUTE   QUEUE
 EXECUTE   + FLAG    FOR
           REVIEW    HUMAN
     │         │       │
     └────┬────┴───────┘
          ↓
    Update DB via MCP
    - AI recommendation
    - Confidence score
    - Decision record
    - Status change
          ↓
    ┌─────────────┐
    │   Human     │
    │  Reviews    │
    │  (if needed)│
    └──────┬──────┘
           │
    Kafka: review-feedback
           ↓
    ┌─────────────────┐
    │  Learning       │
    │  Module         │
    │  - Track acc    │
    │  - Adjust conf  │
    │  - Persist      │
    └─────────────────┘
```

### Where State Lives

| State                | Storage          | Lifetime     | Why                             |
| -------------------- | ---------------- | ------------ | ------------------------------- |
| **Issue data**       | PostgreSQL       | Permanent    | Source of truth, needs ACID     |
| **Decision records** | PostgreSQL       | Permanent    | Audit trail, compliance         |
| **Status history**   | PostgreSQL       | Permanent    | Complete audit, never delete    |
| **Kafka messages**   | Kafka            | 7 days       | Event stream, reprocessable     |
| **Learning state**   | JSON file (disk) | Persistent   | Survives restarts, backupable   |
| **Agent in-memory**  | Node.js process  | Session only | Performance, cleared on restart |

### Component Connections

**Backend → Kafka**: Spring Cloud Stream

```yaml
spring:
  cloud:
    stream:
      bindings:
        kafkaProducer-out-0:
          destination: payment-issues
```

**Agent → Kafka**: KafkaJS

```typescript
const kafka = new Kafka({ brokers: ['localhost:9092'] });
const consumer = kafka.consumer({ groupId: 'payment-agent' });
```

**Agent → Backend**: MCP over HTTP

```typescript
const anthropic = new Anthropic({
  apiKey: process.env.ANTHROPIC_API_KEY,
});

const result = await anthropic.mcp.request({
  uri: 'brevy://getIssueById',
  params: { id: 123 },
});
```

**Frontend → Backend**: Axios HTTP client

```typescript
axios.post('/api/issues/123/review', reviewData);
```

---

## 3.2 Trade-offs & Decisions

### Question 1: Database Schema Trade-offs

#### What We Chose

**Normalized relational schema** with:

- Issue, Customer, Transaction, Decision, StatusHistory tables
- Foreign key constraints for referential integrity
- One-to-one Issue-Decision relationship
- AI fields denormalized onto Issue table

#### Trade-offs

**✅ Advantages:**

- **Data integrity**: Foreign keys prevent orphaned records
- **Query simplicity**: JOIN operations are straightforward
- **ACID compliance**: Transactions ensure consistency
- **Standard tooling**: ORMs (Hibernate) work well
- **Audit trail**: StatusHistory provides complete history

**❌ Disadvantages:**

- **JOIN overhead**: Complex queries require multiple JOINs
- **Schema rigidity**: Changes require migrations
- **Vertical scaling**: Single database is a bottleneck
- **Denormalization maintenance**: AI fields must stay in sync

#### What Would Change at 10,000 Issues/Day

**Current**: ~1,000 issues/day, single PostgreSQL instance

**At 10,000/day** (~120 issues/hour):

**1. Time-Series Partitioning**

```sql
CREATE TABLE status_history (
    ...
) PARTITION BY RANGE (EXTRACT(YEAR FROM changed_at) * 100 +
                       EXTRACT(MONTH FROM changed_at));

-- Create partitions
CREATE TABLE status_history_202601
  PARTITION OF status_history
  FOR VALUES FROM (202601) TO (202602);
```

**Impact**:

- 80% faster queries on recent history
- Old data archived without slowing current queries

**2. Read Replicas**

```
     [Master DB]
         │ Replication
         ├─► [Read Replica 1] (Dashboard queries)
         └─► [Read Replica 2] (Analytics)
```

**Impact**:

- Write performance unaffected
- Read throughput increases 3x

**3. Separate Metadata Storage**

```
PostgreSQL: Structured data (issue, customer, transaction)
MongoDB: Semi-structured metadata (custom fields, extensibility)
```

**Impact**:

- Schema flexibility for edge cases
- PostgreSQL focused on core workflow

**4. Caching Layer**

```
[Redis Cache]
  ├─ Customer risk scores (TTL: 1 hour)
  ├─ Recent issues (TTL: 15 min)
  └─ Decision counts (TTL: 5 min)
```

**Impact**:

- 90% of reads served from cache
- Database load reduced significantly

**5. Materialized Views for Dashboards**

```sql
CREATE MATERIALIZED VIEW issue_summary AS
SELECT
    DATE(created_at) as date,
    status,
    COUNT(*) as count,
    AVG(ai_confidence) as avg_confidence
FROM issue
GROUP BY DATE(created_at), status;

-- Refresh every 5 minutes
REFRESH MATERIALIZED VIEW CONCURRENTLY issue_summary;
```

**Impact**:

- Dashboard queries 100x faster
- Real-time data acceptable with 5-min lag

#### Cost-Benefit Analysis

| Optimization       | Dev Cost | Ops Cost | Performance Gain   | When Needed |
| ------------------ | -------- | -------- | ------------------ | ----------- |
| Partitioning       | 2 weeks  | Low      | 80% query speed    | 5,000/day   |
| Read replicas      | 1 week   | Medium   | 3x read throughput | 3,000/day   |
| Metadata to NoSQL  | 4 weeks  | High     | Flexibility        | As needed   |
| Redis caching      | 2 weeks  | Medium   | 90% read reduction | 5,000/day   |
| Materialized views | 1 week   | Low      | 100x dashboard     | 10,000/day  |

**Recommended sequence**:

1. **3,000/day**: Add read replicas + Redis cache
2. **5,000/day**: Implement partitioning
3. **10,000/day**: Add materialized views
4. **As needed**: Move metadata to NoSQL

---

### Question 2: Queue Design Trade-offs

#### What We Chose

**Apache Kafka** as the message queue with:

- Event-driven architecture
- At-least-once delivery
- Consumer group for scaling
- 7-day retention

#### How System Handles Crash Mid-Processing

**Scenario**: Agent processes Issue #123, crashes after policy analysis but before updating database.

**Recovery Flow**:

```
1. Agent crashes
   └─► Offset NOT committed (because processing incomplete)

2. Kafka still holds message (7-day retention)

3. Agent restarts (or another agent picks up)
   └─► Kafka redelivers message from last committed offset

4. Agent processes Issue #123 again
   ├─► Idempotency check: "Has this issue been processed?"
   │   ├─ YES: Skip (no-op)
   │   └─ NO: Process normally
   └─► Processing completes
       └─► Offset committed

5. Message won't be redelivered again
```

**Key Mechanisms**:

**1. Offset Management**

```typescript
await consumer.run({
  eachMessage: async ({ message }) => {
    try {
      await agent.processIssue(issueId);
      // Offset auto-committed ONLY on success
    } catch (error) {
      // Offset NOT committed on failure
      // Message will be redelivered
      throw error;
    }
  },
});
```

**2. Idempotency Check**

```typescript
async processIssue(issueId: number) {
  const issue = await mcpClient.getIssueById(issueId);

  // Already processed?
  if (issue.aiRecommendation && issue.aiConfidence) {
    console.log('Already processed, skipping');
    return; // Safe to skip
  }

  // ... continue processing ...
}
```

**3. Database Atomicity**

```java
@Transactional
public void updateIssueWithRecommendation(...) {
    // All-or-nothing: Either all updates succeed or none do
    issue.setAiRecommendation(recommendation);
    issue.setAiConfidence(confidence);
    issue.setAiReasoning(reasoning);
    issueRepository.save(issue);
}
```

#### What Happens If AI API Down for 1 Hour

**Immediate Impact**:

- New issues queued in Kafka (not processed)
- Consumer keeps attempting with backoff

**Retry Strategy**:

```typescript
const retryConfig = {
  retries: 10, // Try 10 times
  initialRetryTime: 1000, // Start with 1 second
  multiplier: 2, // Double each time: 1s, 2s, 4s, 8s, 16s, 32s...
  maxRetryTime: 300000, // Cap at 5 minutes
};
```

**Timeline**:

```
0:00 - AI API goes down
0:01 - First retry (1s wait)
0:03 - Second retry (2s wait)
0:07 - Third retry (4s wait)
0:15 - Fourth retry (8s wait)
...
0:45 - Retry #8 reaches 5-minute cap, continues at 5-min intervals

[AI API comes back online after 1 hour]

1:00 - Next retry succeeds
1:01 - Agent catches up on queued messages (processes at ~100/min)
1:15 - All caught up (assuming 1,500 messages queued)
```

**Consumer Lag Dashboard**:

```
Time    | Consumer Lag | Status
--------|--------------|--------
0:00    | 0            | ✅ Normal
0:15    | 150          | ⚠️  Building up
0:30    | 600          | ⚠️  Still down
1:00    | 1,500        | 🚨 Peak lag
1:05    | 1,000        | 🔄 Recovering
1:15    | 0            | ✅ Caught up
```

**Mitigation Strategies**:

**1. Circuit Breaker Pattern**

```typescript
const circuitBreaker = new CircuitBreaker(callAnthropicAPI, {
  timeout: 10000, // 10s timeout
  errorThresholdPercentage: 50,
  resetTimeout: 30000, // Try again after 30s
});

if (circuitBreaker.isOpen()) {
  // Skip AI processing, route to human directly
  await mcpClient.updateIssueStatus(issueId, 'HUMAN_REVIEW_REQUIRED');
}
```

**2. Fallback to Rules-Only Mode**

```typescript
try {
  // Try AI-powered processing
  const result = await anthropic.process(issue);
} catch (error) {
  // Fallback: Use policy analyzer only (no AI)
  console.warn('AI unavailable, using policy-only mode');
  const policyResult = policyAnalyzer.analyzeIssue(context);

  // Conservative routing: Lower confidence threshold
  const confidence = 0.65; // Conservative estimate
  return routeWithFallback(policyResult, confidence);
}
```

**3. Horizontal Scaling**

```
Add more consumers to share the load:

Consumer Group: payment-agent
├─ Agent 1 (processes partition 0)
├─ Agent 2 (processes partition 1)
└─ Agent 3 (processes partition 2)

Throughput: 300 issues/min (3x improvement)
```

#### Trade-offs: Kafka vs Alternatives

| Queue                  | Pros                                                         | Cons                                                                 | When to Use                |
| ---------------------- | ------------------------------------------------------------ | -------------------------------------------------------------------- | -------------------------- |
| **Kafka** (our choice) | • High throughput<br>• Durable<br>• Replayable<br>• Scalable | • Complex setup<br>• Overkill for low volume<br>• Requires Zookeeper | Production, high volume    |
| **RabbitMQ**           | • Simple setup<br>• Good tooling<br>• Flexible routing       | • Lower throughput<br>• Messages deleted after consume               | Mid-scale, complex routing |
| **AWS SQS**            | • Managed service<br>• No ops overhead<br>• Cheap            | • Cloud vendor lock-in<br>• Limited throughput<br>• Network latency  | Simple use case, AWS shops |
| **Redis Streams**      | • Very fast<br>• Simple<br>• Low latency                     | • Not durable<br>• Limited features<br>• Single point of failure     | Real-time, low latency     |
| **Database Queue**     | • No extra service<br>• ACID guarantees<br>• Simple          | • Performance bottleneck<br>• Polling overhead<br>• Not scalable     | MVP, small scale           |

**Why we chose Kafka**:

- ✅ Handles 10,000+ issues/day easily
- ✅ Durable (messages persist across restarts)
- ✅ Horizontally scalable (add more consumers)
- ✅ Replayable (debugging, reprocessing)
- ✅ Industry standard for event-driven systems

---

### Question 3: Agent Architecture Trade-offs

#### What We Built: Decomposed Architecture

```
PaymentResolutionAgent (Orchestrator)
    ├─ MCPClient (Context gathering)
    ├─ PolicyAnalyzer (Business rules)
    ├─ ConfidenceScorer (Trust calculation)
    └─ LearningPersistence (Continuous improvement)
```

#### Alternative: Single Monolithic Agent

A colleague suggests: **"Why not use a single agent with no decomposition? Let Claude handle everything in one prompt."**

**Their Approach**:

```typescript
class SingleAgent {
  async processIssue(issueId: number) {
    const prompt = `
      You are a payment resolution agent. Process this issue:
      
      Issue ID: ${issueId}
      
      Instructions:
      1. Fetch the issue, customer, and transaction data
      2. Analyze against our policies
      3. Decide on an action
      4. Estimate your confidence (0-100%)
      5. Route based on confidence
      
      Return JSON with your decision.
    `;

    const result = await claude.complete(prompt);
    return JSON.parse(result);
  }
}
```

#### Trade-off Analysis

| Aspect                | Decomposed (Our Choice)               | Monolithic Single Agent           |
| --------------------- | ------------------------------------- | --------------------------------- |
| **Code Clarity**      | ✅ Each component has clear role      | ❌ Everything in one prompt       |
| **Testability**       | ✅ Test each component independently  | ❌ End-to-end testing only        |
| **Debugging**         | ✅ Pinpoint exact failure point       | ❌ Black box, hard to debug       |
| **Policy Updates**    | ✅ Edit PolicyAnalyzer code           | ❌ Rewrite entire prompt          |
| **Confidence Tuning** | ✅ Adjust weights in ConfidenceScorer | ❌ Rephrase prompt, hope it works |
| **Performance**       | ✅ Cache policies, optimize calls     | ❌ Every issue = full LLM call    |
| **Cost**              | ✅ Smaller, focused prompts           | ❌ Large prompts = higher cost    |
| **Explainability**    | ✅ See each calculation step          | ❌ "Claude said 78%, trust it"    |
| **Learning**          | ✅ Structured feedback loop           | ❌ Hard to incorporate feedback   |

#### Specific Scenario: Policy Change

**Scenario**: Business wants to change the installment grace period from 7 days to 10 days.

**With Decomposed Architecture**:

```typescript
// File: policy-analyzer.ts
class PolicyAnalyzer {
  private readonly INSTALLMENT_GRACE_PERIOD_DAYS = 10; // Changed from 7

  private analyzeInstallment(issue, customer) {
    if (issue.daysOverdue <= this.INSTALLMENT_GRACE_PERIOD_DAYS) {
      // ... rest of logic unchanged
    }
  }
}

// Test update
it('should use 10-day grace period', () => {
  const issue = { daysOverdue: 9 };
  const result = analyzer.analyzeInstallment(issue, customer);
  expect(result.recommendation).toBe('AUTO_RESOLVE');
});
```

**Time to implement**: 5 minutes + 2 minutes testing = **7 minutes**

**With Monolithic Agent**:

```typescript
const prompt = `
  You are a payment resolution agent...
  
  Policies:
  - Installment grace period: 10 days (was 7 days) ← Changed here
  - [200 more lines of policies]
  ...
`;

// Test manually with several issues
// Check if Claude interprets the new policy correctly
// Realize edge cases are handled inconsistently
// Rephrase prompt to be more explicit
// Test again...
```

**Time to implement**: 30 minutes of prompt engineering + 1 hour of testing edge cases = **90 minutes**

#### Hybrid Approach: Best of Both Worlds?

**What if we used decomposition but kept Claude in the loop for complex reasoning?**

```typescript
class HybridAgent {
  async processIssue(issueId: number) {
    // 1. Structured components handle data and clear policies
    const context = await mcpClient.gatherContext(issueId);
    const policyResult = policyAnalyzer.analyzeIssue(context);

    // 2. If policy is ambiguous, ask Claude
    if (policyResult.confidence < 0.7) {
      const claudeOpinion = await this.askClaude(context, policyResult);
      policyResult.reasoning += claudeOpinion.reasoning;
      policyResult.confidence = claudeOpinion.confidence;
    }

    // 3. Continue with structured confidence scoring
    const confidence = confidenceScorer.calculate(context, policyResult);
    return this.route(confidence, policyResult);
  }

  private async askClaude(context, policyResult) {
    const prompt = `
      Context: ${JSON.stringify(context)}
      Initial Policy Analysis: ${policyResult.reasoning}
      
      This is an ambiguous case. Please provide:
      1. Additional reasoning for the recommendation
      2. Refined confidence estimate (0-100%)
    `;

    return await claude.complete(prompt);
  }
}
```

**This hybrid approach**:

- ✅ Uses Claude's reasoning for truly ambiguous cases
- ✅ Keeps structure for clear policies
- ✅ More explainable than pure monolithic
- ❌ More complex than pure decomposed
- ❌ Higher cost (more Claude calls)

#### Our Final Reasoning: Why Decomposed

**We chose decomposed architecture because**:

1. **Explainability**: Every decision can be traced through clear steps
2. **Maintainability**: Business rules change frequently; code is easier to update than prompts
3. **Cost**: Smaller, focused prompts cost less than large context prompts
4. **Testing**: Each component can be unit tested independently
5. **Performance**: Cached policies, optimized database queries
6. **Debugging**: When something fails, we know exactly where

**When would monolithic work better?**

- Extremely simple use case (< 5 policies)
- Policies rarely change
- Budget for high LLM costs
- Don't need detailed explanations
- One-person team (no collaboration needed)

**That's not our situation**, so decomposed architecture wins.

---

## 3.3 What We'd Do Differently (With More Time)

Prioritized list of improvements:

### Priority 1: Production Readiness (2-3 weeks)

**1. Comprehensive Monitoring**

- **Grafana dashboards** for:
  - Agent throughput, confidence distribution
  - Kafka consumer lag, error rates
  - Database query performance
  - MCP API latency
- **AlertManager rules**:
  - Consumer lag > 1000 messages
  - Error rate > 5%
  - AI API failures
  - Database connection pool exhaustion

**2. Structured Logging**

```typescript
// Replace console.log with structured logging
logger.info('Issue processed', {
  issueId: 123,
  confidence: 0.89,
  route: 'FLAG_FOR_REVIEW',
  processingTimeMs: 1250,
  mcpCallsCount: 3,
});
```

**3. Distributed Tracing**

- Implement OpenTelemetry
- Trace requests from frontend → backend → Kafka → agent → MCP

**4. Load Testing**

```bash
# Simulate 10,000 issues/day
k6 run --vus 50 --duration 30m load-test.js
```

---

### Priority 2: AI Improvements (3-4 weeks)

**1. Active Learning**

- Prioritize review of uncertain cases (confidence 60-75%)
- "The agent wants to learn about this case"

**2. Multi-Model Comparison**

- Run Claude + GPT-4 in parallel
- Compare recommendations
- Flag disagreements for human review

**3. Confidence Calibration**

- Periodic analysis: Does 80% confidence = 80% accuracy?
- Adjust factor weights based on data

**4. Policy Version Control**

```typescript
// Track which policy version was used
decision.policyVersion = 'v2.3.1';
decision.policyChangelog = 'Updated installment grace period';
```

---

### Priority 3: User Experience (2 weeks)

**1. Real-Time Updates (WebSockets)**

```typescript
// Frontend gets live updates as agent processes
ws.on('issue_processing', update => {
  setStatus(`Agent is ${update.step}...`);
  setProgress(update.progress);
});
```

**2. Confidence Visualization**

```
Issue #123: Payment Failure

AI Confidence: 89%
────────────────────────────────────
Policy Match:       ████████░ 90%
Data Quality:       ██████████ 100%
Risk:               ████████░ 85%
Customer Rel:       ████████░ 85%
Complexity:         ████████░ 85%
Precedent:          █████████ 90%
────────────────────────────────────
Learning Adj:       +7.5%
Final:              ████████░ 97%
```

**3. Review Queue Dashboard**

```
┌─────────────────────────────────────┐
│  Issues Awaiting Review             │
├─────────────────────────────────────┤
│  High Priority:        3            │
│  Medium Priority:     12            │
│  Low Priority:         7            │
│                                      │
│  Oldest waiting:    2.5 hours       │
│  Avg review time:     8 minutes     │
└─────────────────────────────────────┘
```

---

### Priority 4: Scalability (4 weeks)

**1. Agent Clustering**

```yaml
# Kubernetes deployment
apiVersion: apps/v1
kind: Deployment
metadata:
  name: payment-agent
spec:
  replicas: 5  # Scale to 5 instances
  ...
```

**2. Database Optimizations**

- Read replicas for dashboard queries
- Partitioning for StatusHistory
- Redis cache for customer risk scores

**3. Async Decision Execution**

```typescript
// Don't block Kafka consumer on slow operations
await queue.enqueue({
  type: 'EXECUTE_DECISION',
  issueId: 123,
  action: 'RETRY_PAYMENT',
});

// Separate worker processes decisions
worker.process('EXECUTE_DECISION', async job => {
  await executeDecision(job.data);
});
```

---

### Priority 5: Advanced Features (6+ weeks)

**1. A/B Testing Framework**

```typescript
const variant = getExperiment('confidence-threshold');
if (variant === 'A') {
  threshold = 0.9; // Control
} else if (variant === 'B') {
  threshold = 0.85; // Test: more automation
}

trackExperiment('confidence-threshold', variant, outcome);
```

**2. Simulation Mode**

```bash
# Replay historical issues with new policies
npm run simulate -- --date 2025-12-01 --policy-version v3.0.0

# See how new logic would have performed
Simulated 1,000 issues:
  Auto-executed: 750 (was 600) ← +25%
  Human reviews: 150 (was 300) ← -50%
  Accuracy: 91% (was 87%) ← +4%
```

**3. Natural Language Policy Updates**

```
Product Manager: "We need to extend the refund window to 30 days"

System translates to:
- Update PolicyAnalyzer.REFUND_ELIGIBILITY_DAYS = 30
- Generate test cases
- Show impact simulation
- Deploy with one click
```

**4. Fraud Detection Integration**

```typescript
// Call external fraud detection service
const fraudScore = await fraudAPI.assess({
  customerId: customer.id,
  transactionId: transaction.id,
});

if (fraudScore > 0.8) {
  // Override policy, immediate escalation
  return {
    recommendation: 'ESCALATE',
    reasoning: `Fraud score ${fraudScore} exceeds threshold`,
  };
}
```

---

## Conclusion

This payment issue processing system demonstrates:

**✅ Solid Backend Foundation**

- RESTful API with comprehensive endpoints
- Well-designed normalized database schema
- Kafka-based reliable background processing
- Thoughtful error handling and idempotency

**✅ Intelligent AI Integration**

- Decomposed agent architecture with clear responsibilities
- Multi-factor confidence scoring (policy, data, risk, customer, complexity, precedent)
- Three-tier routing (auto-execute, flag for review, human decision)
- Continuous learning from human feedback

**✅ Production-Ready Design**

- Complete audit trail (StatusHistory)
- Human review loop with feedback
- Graceful error handling and recovery
- Monitoring and observability considerations
- **Resilient Kafka integration with exponential backoff retry**

**🔄 Room for Growth**

- Scalability optimizations (partitioning, replicas, caching)
- Advanced AI features (active learning, multi-model comparison)
- Enhanced UX (real-time updates, visualization)
- A/B testing and simulation capabilities

The system successfully balances **automation efficiency** with **decision quality**, ensuring that high-confidence cases are resolved quickly while uncertain cases receive appropriate human oversight. The learning loop enables continuous improvement, making the system more accurate over time.

### Kafka Resilience & Backoff Implementation

The system implements a robust retry mechanism for Kafka message publishing:

- **Exponential Backoff**: Automatically retries failed Kafka publishes with increasing delays (1s, 2s, 4s, 8s, 10s)
- **Configurable Retries**: Up to 5 attempts before failure
- **Metrics & Monitoring**: Comprehensive metrics (success rate, retry count, latency) via Micrometer
- **Two Delivery Modes**:
  - Critical messages: Throws exception after all retries fail
  - Best-effort messages: Logs failures without blocking application flow
- **Production-Ready**: Handles transient Kafka outages gracefully

See `KAFKA-BACKOFF-IMPLEMENTATION.md` for detailed documentation.

---

## Repository Structure

```
brevy-payments/
├── src/main/java/com/brevy/payments/
│   ├── web/rest/             # REST API endpoints
│   ├── service/              # Business logic
│   ├── repository/           # Data access
│   ├── mcp/                  # MCP server tools
│   └── domain/               # Entities
├── src/main/resources/
│   └── config/liquibase/     # Database migrations
├── Brevy Agent/
│   ├── index.ts              # Agent entry point
│   ├── payment-agent.ts      # Main orchestrator
│   ├── policy-analyzer.ts    # Business rules
│   ├── confidence-scorer.ts  # Trust calculation
│   ├── mcp-client.ts         # MCP integration
│   ├── kafka-consumer.ts     # Event consumer
│   ├── learning-persistence.ts # Continuous learning
│   └── docs/                 # Architecture docs
└── [This Document]
    TAKE-HOME-RESPONSE.md
```

---

## Questions?

Thank you for reviewing this submission. I'm happy to discuss any architectural decisions, trade-offs, or implementation details in more depth.

**Contact**: [Your Contact Information]

**Live Demo**: [Demo URL if applicable]

**Video Walkthrough**: [Loom link if created]
