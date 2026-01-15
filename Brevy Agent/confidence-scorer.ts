/**
 * Confidence Scoring Engine
 * 
 * Calculates confidence scores based on multiple factors:
 * - Policy alignment: How well does the issue match documented policies?
 * - Data quality: Is all necessary context available?
 * - Risk level: What's the financial and reputational risk?
 * - Customer reliability: Is this a trusted customer?
 * - Complexity: How straightforward is this case?
 * - Historical precedent: Have we seen similar cases?
 */

import {
  IssueContext,
  ConfidenceFactors,
  AgentConfig,
  DEFAULT_CONFIG,
} from './types';
import { LearningPersistence } from './learning-persistence';

export class ConfidenceScorer {
  constructor(
    private config: AgentConfig = DEFAULT_CONFIG,
    private learningPersistence?: LearningPersistence
  ) {}

  /**
   * Calculate overall confidence score (0-1)
   * Uses weighted average of all factors + learned adjustments
   */
  calculateConfidence(
    context: IssueContext,
    factors: ConfidenceFactors,
    recommendedAction?: string
  ): number {
    const weights = {
      policyMatch: 0.30,        // Most important: clear policy guidance
      dataCompleteness: 0.20,   // Need good data to decide
      riskLevel: 0.20,          // Risk inversely affects confidence
      customerReliability: 0.15, // Customer history matters
      complexityScore: 0.10,    // Simple cases = higher confidence
      precedentStrength: 0.05,  // Nice to have but not critical
    };

    // Risk is inverted (low risk = high confidence contribution)
    const riskContribution = 1 - factors.riskLevel;

    // Complexity is inverted (low complexity = high confidence contribution)
    const complexityContribution = 1 - factors.complexityScore;

    const baseScore =
      factors.policyMatch * weights.policyMatch +
      factors.dataCompleteness * weights.dataCompleteness +
      riskContribution * weights.riskLevel +
      factors.customerReliability * weights.customerReliability +
      complexityContribution * weights.complexityScore +
      factors.precedentStrength * weights.precedentStrength;

    // Apply learned adjustments if available
    let learningAdjustment = 0;
    if (this.learningPersistence && recommendedAction) {
      learningAdjustment = this.learningPersistence.getConfidenceAdjustment(
        context.issue.issueType,
        recommendedAction,
        context.transaction?.amount
      );
    }

    const adjustedScore = baseScore + learningAdjustment;

    return Math.max(0, Math.min(1, adjustedScore));
  }

  /**
   * Assess how well the issue matches documented policies
   */
  assessPolicyMatch(context: IssueContext): {
    score: number;
    reason: string;
  } {
    const { issue, customer, transaction } = context;
    const issueType = issue.issueType.toUpperCase();
    const reason = issue.reason?.toUpperCase() || '';

    // Declined payments - insufficient funds
    if (issueType.includes('DECLINED') && reason.includes('INSUFFICIENT_FUNDS')) {
      const hasRetries = issue.autoRetryCount > 0;
      const maxRetriesReached = issue.autoRetryCount >= this.config.maxRetries;

      if (maxRetriesReached) {
        return {
          score: 0.95,
          reason: 'Clear policy: Max retries reached, requires human decision',
        };
      }

      if (hasRetries && issue.autoRetryCount < this.config.maxRetries) {
        return {
          score: 0.90,
          reason: 'Clear policy: Within retry limit, can auto-retry',
        };
      }

      return {
        score: 0.85,
        reason: 'Policy exists: First insufficient funds attempt',
      };
    }

    // Declined payments - expired card
    if (issueType.includes('DECLINED') && reason.includes('EXPIRED_CARD')) {
      return {
        score: 0.95,
        reason: 'Clear policy: Expired card requires customer action, no retry',
      };
    }

    // Missed installments
    if (issueType.includes('INSTALLMENT') || issueType.includes('MISSED_PAYMENT')) {
      const daysOverdue = this.calculateDaysOverdue(issue.createdAt);
      const isLowRisk = customer.riskScore === 'LOW';

      if (daysOverdue <= 3 && isLowRisk) {
        return {
          score: 0.92,
          reason: 'Clear policy: Within grace period, low risk customer, can auto-resolve',
        };
      }

      if (daysOverdue > this.config.installmentGracePeriodDays) {
        return {
          score: 0.88,
          reason: 'Clear policy: Beyond grace period, requires escalation',
        };
      }

      return {
        score: 0.80,
        reason: 'Moderate policy match: Within grace period but needs assessment',
      };
    }

    // Disputes - unauthorized transaction
    if (issueType.includes('DISPUTE') && reason.includes('UNAUTHORIZED')) {
      return {
        score: 0.98,
        reason: 'Absolute policy: Fraud claims always escalate immediately',
      };
    }

    // Disputes - item not received
    if (issueType.includes('DISPUTE') && reason.includes('NOT_RECEIVED')) {
      const amount = transaction.amount;
      const isHighValue = customer.lifetimeSpend > this.config.highValueCustomerThreshold;
      const isLargeDispute = amount > this.config.disputeEscalationThreshold;

      if (isHighValue || isLargeDispute) {
        return {
          score: 0.90,
          reason: 'Clear policy: High-value customer or large dispute, escalate',
        };
      }

      // Would need tracking info to auto-resolve - handled in data completeness
      return {
        score: 0.75,
        reason: 'Policy exists but requires tracking confirmation',
      };
    }

    // Refund requests
    if (issueType.includes('REFUND') && reason.includes('CHANGED_MIND')) {
      const daysFromPurchase = this.calculateDaysFromPurchase(transaction.createdAt);
      const hasShipped = transaction.metadata?.shipped === true;

      if (daysFromPurchase <= this.config.refundEligibilityDays && !hasShipped) {
        return {
          score: 0.93,
          reason: 'Clear policy: Within window, not shipped, auto-refund eligible',
        };
      }

      return {
        score: 0.85,
        reason: 'Clear policy: Outside window or shipped, requires escalation',
      };
    }

    // Unknown issue type - low confidence
    return {
      score: 0.40,
      reason: `Issue type "${issueType}" not covered by documented policies`,
    };
  }

  /**
   * Assess data completeness and quality
   */
  assessDataQuality(context: IssueContext): {
    score: number;
    reason: string;
  } {
    const { issue, customer, transaction } = context;
    const missingFields: string[] = [];
    let score = 1.0;

    // Check issue data
    if (!issue.reason || issue.reason.trim() === '') {
      missingFields.push('issue reason');
      score -= 0.20;
    }

    if (!issue.issueType || issue.issueType.trim() === '') {
      missingFields.push('issue type');
      score -= 0.25;
    }

    // Check customer data
    if (!customer.riskScore) {
      missingFields.push('customer risk score');
      score -= 0.15;
    }

    if (customer.lifetimeSpend === undefined || customer.lifetimeSpend < 0) {
      missingFields.push('customer lifetime spend');
      score -= 0.10;
    }

    // Check transaction data
    if (!transaction.amount || transaction.amount <= 0) {
      missingFields.push('transaction amount');
      score -= 0.15;
    }

    if (!transaction.status) {
      missingFields.push('transaction status');
      score -= 0.10;
    }

    // For disputes, check if we have tracking info
    if (issue.issueType.toUpperCase().includes('DISPUTE')) {
      if (!transaction.metadata?.trackingNumber) {
        missingFields.push('tracking information');
        score -= 0.15;
      }
    }

    score = Math.max(0, score);

    if (missingFields.length === 0) {
      return {
        score: 1.0,
        reason: 'All required data present and valid',
      };
    }

    return {
      score,
      reason: `Missing or invalid: ${missingFields.join(', ')}`,
    };
  }

  /**
   * Assess risk level
   */
  assessRisk(context: IssueContext): {
    score: number;
    reason: string;
  } {
    const { issue, customer, transaction } = context;
    const risks: string[] = [];
    let riskScore = 0.0; // 0 = no risk, 1 = high risk

    // Financial risk
    const amount = transaction.amount;
    if (amount > 1000) {
      riskScore += 0.25;
      risks.push(`high amount ($${amount})`);
    } else if (amount > 500) {
      riskScore += 0.15;
      risks.push(`medium amount ($${amount})`);
    }

    // Customer risk
    if (customer.riskScore === 'HIGH') {
      riskScore += 0.30;
      risks.push('high-risk customer');
    } else if (customer.riskScore === 'MEDIUM') {
      riskScore += 0.15;
      risks.push('medium-risk customer');
    }

    // Payment history risk
    if (customer.paymentHistory) {
      const failureRate =
        customer.paymentHistory.failedPayments /
        (customer.paymentHistory.successfulPayments +
          customer.paymentHistory.failedPayments);

      if (failureRate > 0.3) {
        riskScore += 0.20;
        risks.push(`high failure rate (${(failureRate * 100).toFixed(0)}%)`);
      }

      if (customer.paymentHistory.disputes > 2) {
        riskScore += 0.15;
        risks.push(`multiple disputes (${customer.paymentHistory.disputes})`);
      }
    }

    // Issue-specific risks
    if (issue.issueType.toUpperCase().includes('FRAUD') || 
        issue.issueType.toUpperCase().includes('UNAUTHORIZED')) {
      riskScore += 0.40;
      risks.push('fraud-related issue');
    }

    // High-value customer protection
    if (customer.lifetimeSpend > this.config.highValueCustomerThreshold) {
      riskScore += 0.10;
      risks.push(`high-value customer ($${customer.lifetimeSpend} lifetime)`);
    }

    riskScore = Math.min(1.0, riskScore);

    if (riskScore < 0.2) {
      return {
        score: riskScore,
        reason: 'Low risk: ' + (risks.length > 0 ? risks.join(', ') : 'no significant risk factors'),
      };
    }

    return {
      score: riskScore,
      reason: 'Risk factors: ' + risks.join(', '),
    };
  }

  /**
   * Assess customer reliability
   */
  assessCustomerReliability(context: IssueContext): {
    score: number;
    reason: string;
  } {
    const { customer } = context;
    let score = 0.5; // Start neutral

    // Risk score (inverted - LOW risk = HIGH reliability)
    if (customer.riskScore === 'LOW') {
      score += 0.30;
    } else if (customer.riskScore === 'MEDIUM') {
      score += 0.10;
    } else {
      score -= 0.20;
    }

    // Payment history
    if (customer.paymentHistory) {
      const total =
        customer.paymentHistory.successfulPayments +
        customer.paymentHistory.failedPayments;

      if (total > 0) {
        const successRate = customer.paymentHistory.successfulPayments / total;
        score += successRate * 0.25;

        // Dispute history
        if (customer.paymentHistory.disputes === 0) {
          score += 0.15;
        } else if (customer.paymentHistory.disputes <= 1) {
          score += 0.05;
        } else {
          score -= 0.10;
        }
      }
    }

    // Lifetime value
    if (customer.lifetimeSpend > 1000) {
      score += 0.15;
    } else if (customer.lifetimeSpend > 500) {
      score += 0.10;
    }

    // Account age
    const accountAgeDays = this.calculateDaysSince(customer.createdAt);
    if (accountAgeDays > 365) {
      score += 0.10;
    } else if (accountAgeDays > 90) {
      score += 0.05;
    }

    score = Math.max(0, Math.min(1, score));

    const factors: string[] = [];
    if (customer.riskScore === 'LOW') factors.push('low risk');
    if (customer.lifetimeSpend > 1000) factors.push('high lifetime value');
    if (customer.paymentHistory?.disputes === 0) factors.push('no disputes');

    return {
      score,
      reason: factors.length > 0 ? factors.join(', ') : 'neutral reliability',
    };
  }

  /**
   * Assess issue complexity
   */
  assessComplexity(context: IssueContext): {
    score: number;
    reason: string;
  } {
    const { issue, transaction } = context;
    let complexity = 0.0; // 0 = simple, 1 = complex
    const factors: string[] = [];

    // Multiple parties involved
    if (transaction.metadata?.merchantId) {
      complexity += 0.15;
      factors.push('merchant involved');
    }

    // Installment plans add complexity
    if (issue.issueType.toUpperCase().includes('INSTALLMENT')) {
      complexity += 0.20;
      factors.push('installment plan');
    }

    // Disputes are inherently more complex
    if (issue.issueType.toUpperCase().includes('DISPUTE')) {
      complexity += 0.25;
      factors.push('dispute resolution');
    }

    // Multiple retry attempts indicate complexity
    if (issue.autoRetryCount > 2) {
      complexity += 0.15;
      factors.push('multiple retries');
    }

    // Unknown or ambiguous reasons
    if (!issue.reason || issue.reason.trim() === '' || issue.reason === 'OTHER') {
      complexity += 0.30;
      factors.push('unclear reason');
    }

    complexity = Math.min(1.0, complexity);

    if (complexity < 0.3) {
      return {
        score: complexity,
        reason: 'Simple case: standard payment issue',
      };
    }

    return {
      score: complexity,
      reason: 'Complex factors: ' + factors.join(', '),
    };
  }

  /**
   * Assess historical precedent strength
   */
  assessPrecedent(context: IssueContext): {
    score: number;
    reason: string;
  } {
    // In a real system, this would query historical decisions
    // For now, use heuristics based on common patterns

    const { issue, customer } = context;
    const issueType = issue.issueType.toUpperCase();

    // Common, well-established patterns
    if (issueType.includes('DECLINED') || issueType.includes('INSUFFICIENT_FUNDS')) {
      return {
        score: 0.90,
        reason: 'Common issue type with established handling patterns',
      };
    }

    // Moderate precedent
    if (issueType.includes('REFUND') || issueType.includes('INSTALLMENT')) {
      return {
        score: 0.75,
        reason: 'Frequent issue type with documented resolutions',
      };
    }

    // Less common
    if (issueType.includes('DISPUTE')) {
      return {
        score: 0.60,
        reason: 'Disputes vary significantly, moderate precedent',
      };
    }

    // Unknown
    return {
      score: 0.30,
      reason: 'Limited historical data for this issue type',
    };
  }

  /**
   * Generate complete confidence factors
   */
  generateConfidenceFactors(context: IssueContext): ConfidenceFactors {
    const policyMatch = this.assessPolicyMatch(context);
    const dataQuality = this.assessDataQuality(context);
    const risk = this.assessRisk(context);
    const customerReliability = this.assessCustomerReliability(context);
    const complexity = this.assessComplexity(context);
    const precedent = this.assessPrecedent(context);

    return {
      policyMatch: policyMatch.score,
      policyMatchReason: policyMatch.reason,

      dataCompleteness: dataQuality.score,
      dataQualityReason: dataQuality.reason,

      riskLevel: risk.score,
      riskReason: risk.reason,

      customerReliability: customerReliability.score,
      customerReason: customerReliability.reason,

      complexityScore: complexity.score,
      complexityReason: complexity.reason,

      precedentStrength: precedent.score,
      precedentReason: precedent.reason,
    };
  }

  // Helper methods
  private calculateDaysOverdue(createdAt: string): number {
    const created = new Date(createdAt);
    const now = new Date();
    return Math.floor((now.getTime() - created.getTime()) / (1000 * 60 * 60 * 24));
  }

  private calculateDaysFromPurchase(createdAt: string): number {
    return this.calculateDaysOverdue(createdAt);
  }

  private calculateDaysSince(date: string): number {
    return this.calculateDaysOverdue(date);
  }
}
