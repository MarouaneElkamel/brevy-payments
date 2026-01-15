/**
 * Types for Payment Issue Resolution Agent
 */

// Issue data structures from Brevy MCP
export interface Issue {
  id: number;
  status: 'PENDING' | 'PROCESSING' | 'AUTO_RESOLVED' | 'HUMAN_REVIEW_REQUIRED' | 'ESCALATED' | 'RESOLVED';
  priority: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  issueType: string;
  reason: string;
  customerId: number;
  transactionId: number;
  createdAt: string;
  updatedAt: string;
  aiRecommendation?: 'AUTO_RESOLVE' | 'HUMAN_REVIEW' | 'ESCALATE';
  aiConfidence?: number;
  aiReasoning?: string;
  autoRetryCount: number;
}

export interface Customer {
  id: number;
  email: string;
  name: string;
  riskScore: 'LOW' | 'MEDIUM' | 'HIGH';
  lifetimeSpend: number;
  paymentHistory: {
    successfulPayments: number;
    failedPayments: number;
    disputes: number;
  };
  createdAt: string;
}

export interface Transaction {
  id: number;
  amount: number;
  currency: string;
  status: 'PENDING' | 'COMPLETED' | 'FAILED' | 'REFUNDED' | 'DISPUTED';
  paymentMethod: string;
  customerId: number;
  createdAt: string;
  failureReason?: string;
  metadata?: Record<string, any>;
}

export interface Decision {
  id?: number;
  issueId: number;
  decisionSource: 'AI' | 'HUMAN';
  finalAction: 'RETRY_PAYMENT' | 'MODIFY_PLAN' | 'REFUND' | 'CANCEL_PLAN' | 'REJECT_DISPUTE' | 'NO_ACTION';
  reasoning: string;
  isHumanOverride: boolean;
  originalAiRecommendation?: 'AUTO_RESOLVE' | 'HUMAN_REVIEW' | 'ESCALATE';
  originalAiConfidence?: number;
}

// Agent decision structures
export interface AgentRecommendation {
  action: Decision['finalAction'];
  recommendation: 'AUTO_RESOLVE' | 'HUMAN_REVIEW' | 'ESCALATE';
  confidence: number;
  reasoning: string;
  confidenceFactors: ConfidenceFactors;
}

export interface ConfidenceFactors {
  // Policy alignment (0-1)
  policyMatch: number;
  policyMatchReason: string;

  // Data quality (0-1)
  dataCompleteness: number;
  dataQualityReason: string;

  // Risk assessment (0-1, lower is better for confidence)
  riskLevel: number;
  riskReason: string;

  // Customer context (0-1)
  customerReliability: number;
  customerReason: string;

  // Issue complexity (0-1, lower is simpler)
  complexityScore: number;
  complexityReason: string;

  // Historical precedent (0-1)
  precedentStrength: number;
  precedentReason: string;
}

export interface IssueContext {
  issue: Issue;
  customer: Customer;
  transaction: Transaction;
  relatedTransactions?: Transaction[];
}

// Kafka message structure
export interface PaymentIssueMessage {
  issueId: number;
  timestamp: string;
  eventType: 'ISSUE_CREATED' | 'ISSUE_UPDATED';
}

// Configuration
export interface AgentConfig {
  autoExecuteThreshold: number; // >= 90%
  flagForReviewThreshold: number; // >= 70%
  humanDecisionThreshold: number; // < 70%
  maxRetries: number;
  retryDelayDays: number;
  highValueCustomerThreshold: number; // $2000
  disputeEscalationThreshold: number; // $200
  installmentGracePeriodDays: number; // 7
  refundEligibilityDays: number; // 14
}

export const DEFAULT_CONFIG: AgentConfig = {
  autoExecuteThreshold: 0.90,
  flagForReviewThreshold: 0.70,
  humanDecisionThreshold: 0.70,
  maxRetries: 3,
  retryDelayDays: 2,
  highValueCustomerThreshold: 2000,
  disputeEscalationThreshold: 200,
  installmentGracePeriodDays: 7,
  refundEligibilityDays: 14,
};
