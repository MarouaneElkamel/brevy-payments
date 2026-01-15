/**
 * Policy Analyzer
 * 
 * Applies business rules from policies.md to determine appropriate actions
 * Uses Claude to interpret policies dynamically
 */

import Anthropic from '@anthropic-ai/sdk';
import * as fs from 'fs';
import * as path from 'path';
import {
  IssueContext,
  AgentRecommendation,
  AgentConfig,
  DEFAULT_CONFIG,
  Decision,
} from './types';

export class PolicyAnalyzer {
  private anthropic: Anthropic;
  private policiesContent: string;

  constructor(private config: AgentConfig = DEFAULT_CONFIG, apiKey?: string) {
    this.anthropic = new Anthropic({
      apiKey: apiKey || process.env.ANTHROPIC_API_KEY,
    });
    
    // Load policies.md
    const policiesPath = path.join(__dirname, '..', 'policies.md');
    this.policiesContent = fs.readFileSync(policiesPath, 'utf-8');
  }

  /**
   * Analyze issue and recommend action based on policies
   * Uses Claude to interpret policies.md dynamically
   */
  async analyzeIssue(context: IssueContext): Promise<{
    action: Decision['finalAction'];
    recommendation: 'AUTO_RESOLVE' | 'HUMAN_REVIEW' | 'ESCALATE';
    reasoning: string;
  }> {
    const { issue, customer, transaction } = context;

    // Build context summary for Claude
    const contextSummary = `
ISSUE DETAILS:
- ID: ${issue.id}
- Type: ${issue.issueType}
- Reason: ${issue.reason}
- Status: ${issue.status}
- Priority: ${issue.priority}
- Auto Retry Count: ${issue.autoRetryCount}
- Created: ${issue.createdAt}

CUSTOMER DETAILS:
- ID: ${customer.id}
- Name: ${customer.name}
- Email: ${customer.email}
- Risk Score: ${customer.riskScore}
- Lifetime Spend: $${customer.lifetimeSpend.toFixed(2)}
- Payment History: ${customer.paymentHistory.successfulPayments} successful, ${customer.paymentHistory.failedPayments} failed, ${customer.paymentHistory.disputes} disputes

TRANSACTION DETAILS:
- ID: ${transaction.id}
- Amount: $${transaction.amount} ${transaction.currency}
- Status: ${transaction.status}
- Payment Method: ${transaction.paymentMethod}
- Failure Reason: ${transaction.failureReason || 'N/A'}

CONFIGURATION:
- Max Retries: ${this.config.maxRetries}
- Retry Delay: ${this.config.retryDelayDays} days
- High-Value Customer Threshold: $${this.config.highValueCustomerThreshold}
- Dispute Escalation Threshold: $${this.config.disputeEscalationThreshold}
- Installment Grace Period: ${this.config.installmentGracePeriodDays} days
- Refund Eligibility Window: ${this.config.refundEligibilityDays} days
`;

    try {
      const response = await this.anthropic.messages.create({
        model: 'claude-sonnet-4-20250514',
        max_tokens: 1500,
        system: `You are a payment policy analyst. Your job is to analyze payment issues against documented policies and recommend actions.

POLICIES DOCUMENT:
${this.policiesContent}

Your task is to:
1. Read the issue context carefully
2. Find the relevant policy in the policies document
3. Apply the policy rules precisely
4. Recommend one of these actions: RETRY_PAYMENT, MODIFY_PLAN, REFUND, CANCEL_PLAN, REJECT_DISPUTE, NO_ACTION
5. Recommend one of these routes: AUTO_RESOLVE (high confidence), HUMAN_REVIEW (medium confidence), ESCALATE (low confidence or requires human judgment)

Respond in JSON format:
{
  "action": "RETRY_PAYMENT|MODIFY_PLAN|REFUND|CANCEL_PLAN|REJECT_DISPUTE|NO_ACTION",
  "recommendation": "AUTO_RESOLVE|HUMAN_REVIEW|ESCALATE",
  "reasoning": "Brief explanation of which policy applies and why"
}`,
        messages: [{
          role: 'user',
          content: contextSummary,
        }],
      });

      // Extract the JSON response
      const textContent = response.content.find(block => block.type === 'text');
      if (!textContent || textContent.type !== 'text') {
        throw new Error('No text response from Claude');
      }

      // Parse JSON response
      const jsonMatch = textContent.text.match(/\{[\s\S]*\}/);
      if (!jsonMatch) {
        throw new Error('No JSON found in Claude response');
      }

      const result = JSON.parse(jsonMatch[0]);
      
      return {
        action: result.action as Decision['finalAction'],
        recommendation: result.recommendation as 'AUTO_RESOLVE' | 'HUMAN_REVIEW' | 'ESCALATE',
        reasoning: result.reasoning,
      };
    } catch (error: any) {
      console.error('[Policy] Error analyzing with Claude:', error.message);
      
      // Fallback to safe default
      return {
        action: 'NO_ACTION',
        recommendation: 'ESCALATE',
        reasoning: `Error analyzing policy (${error.message}). Escalating for human review per policy: "When in doubt, escalate."`,
      };
    }
  }

  /**
   * Legacy method - kept for backwards compatibility but no longer used
   */
  private analyzeInsufficientFunds(context: IssueContext): {
    action: Decision['finalAction'];
    recommendation: 'AUTO_RESOLVE' | 'HUMAN_REVIEW' | 'ESCALATE';
    reasoning: string;
  } {
    const { issue, customer } = context;
    const retryCount = issue.autoRetryCount;

    // Third retry failed or max retries reached - escalate
    if (retryCount >= this.config.maxRetries) {
      return {
        action: 'CANCEL_PLAN',
        recommendation: 'ESCALATE',
        reasoning: `Insufficient funds: ${retryCount} retry attempts exhausted. Policy requires escalation or human decision. Recommending plan cancellation unless customer resolves payment.`,
      };
    }

    // Within retry limit - auto-retry
    if (retryCount < this.config.maxRetries) {
      const nextRetryNumber = retryCount + 1;
      const shouldNotify = retryCount >= 1; // Notify after second failed attempt

      return {
        action: 'RETRY_PAYMENT',
        recommendation: 'AUTO_RESOLVE',
        reasoning: `Insufficient funds: Retry ${nextRetryNumber} of ${this.config.maxRetries}. Policy allows auto-retry with ${this.config.retryDelayDays}-day delay${shouldNotify ? '. Customer notification required.' : '.'}`,
      };
    }

    return {
      action: 'RETRY_PAYMENT',
      recommendation: 'HUMAN_REVIEW',
      reasoning: 'Insufficient funds: First attempt. Recommending retry with human oversight.',
    };
  }

  private analyzeExpiredCard(context: IssueContext): {
    action: Decision['finalAction'];
    recommendation: 'AUTO_RESOLVE' | 'HUMAN_REVIEW' | 'ESCALATE';
    reasoning: string;
  } {
    const { issue } = context;
    const hoursSinceCreation = this.calculateHoursSince(issue.createdAt);
    const isRecurringSubscription = issue.issueType.toUpperCase().includes('SUBSCRIPTION');

    // No response after 48 hours and recurring subscription - escalate
    if (isRecurringSubscription && hoursSinceCreation >= 48) {
      return {
        action: 'CANCEL_PLAN',
        recommendation: 'ESCALATE',
        reasoning: 'Expired card: No response after 48 hours on recurring subscription. Policy requires escalation. Recommending plan cancellation pending customer update.',
      };
    }

    // Request updated payment method (can't auto-retry)
    return {
      action: 'NO_ACTION',
      recommendation: 'AUTO_RESOLVE',
      reasoning: 'Expired card: Auto-retry won\'t help. Policy requires immediate customer notification to update payment method. System should send automated request.',
    };
  }

  private analyzeMissedInstallment(context: IssueContext): {
    action: Decision['finalAction'];
    recommendation: 'AUTO_RESOLVE' | 'HUMAN_REVIEW' | 'ESCALATE';
    reasoning: string;
  } {
    const { issue, customer } = context;
    const daysOverdue = this.calculateDaysSince(issue.createdAt);
    const isLowRisk = customer.riskScore === 'LOW';

    // Check for multiple plans in default (would need additional context)
    const hasMultiplePlansInDefault = false; // Would query this from context

    // More than 7 days overdue OR multiple plans - escalate
    if (daysOverdue > this.config.installmentGracePeriodDays || hasMultiplePlansInDefault) {
      return {
        action: 'MODIFY_PLAN',
        recommendation: 'ESCALATE',
        reasoning: `Missed installment: ${daysOverdue} days overdue (exceeds ${this.config.installmentGracePeriodDays}-day grace period). Policy requires escalation. Human should decide: retry, modify schedule, or pause plan.`,
      };
    }

    // 3 or fewer days + low risk + retry succeeds - can auto-resolve
    if (daysOverdue <= 3 && isLowRisk) {
      return {
        action: 'RETRY_PAYMENT',
        recommendation: 'AUTO_RESOLVE',
        reasoning: `Missed installment: Only ${daysOverdue} days overdue with low-risk customer. Policy allows auto-resolve if retry succeeds. Automated reminders already sent (day 1, day 5).`,
      };
    }

    // Within grace period but not auto-resolvable
    return {
      action: 'RETRY_PAYMENT',
      recommendation: 'HUMAN_REVIEW',
      reasoning: `Missed installment: ${daysOverdue} days overdue, within grace period but requires monitoring. Customer is ${customer.riskScore.toLowerCase()}-risk.`,
    };
  }

  private analyzeUnauthorizedTransaction(context: IssueContext): {
    action: Decision['finalAction'];
    recommendation: 'AUTO_RESOLVE' | 'HUMAN_REVIEW' | 'ESCALATE';
    reasoning: string;
  } {
    // ALWAYS escalate fraud claims
    return {
      action: 'NO_ACTION',
      recommendation: 'ESCALATE',
      reasoning: 'Unauthorized transaction (fraud claim): Policy mandates immediate escalation with HIGH priority. Human review required. Investigation must include device fingerprint, IP address, and purchase patterns.',
    };
  }

  private analyzeItemNotReceived(context: IssueContext): {
    action: Decision['finalAction'];
    recommendation: 'AUTO_RESOLVE' | 'HUMAN_REVIEW' | 'ESCALATE';
    reasoning: string;
  } {
    const { customer, transaction } = context;
    const amount = transaction.amount;
    const isHighValue = customer.lifetimeSpend > this.config.highValueCustomerThreshold;
    const isLargeDispute = amount > this.config.disputeEscalationThreshold;
    const hasTracking = transaction.metadata?.trackingNumber;
    const deliveryStatus = transaction.metadata?.deliveryStatus;
    const daysSinceDelivery = transaction.metadata?.deliveryDate
      ? this.calculateDaysSince(transaction.metadata.deliveryDate)
      : 0;

    // Escalation triggers
    if (isLargeDispute) {
      return {
        action: 'NO_ACTION',
        recommendation: 'ESCALATE',
        reasoning: `Item not received: Dispute amount $${amount} exceeds $${this.config.disputeEscalationThreshold} threshold. Policy requires human review.`,
      };
    }

    if (isHighValue) {
      return {
        action: 'NO_ACTION',
        recommendation: 'ESCALATE',
        reasoning: `Item not received: Customer lifetime spend $${customer.lifetimeSpend} exceeds $${this.config.highValueCustomerThreshold}. Policy: "High-value customers get extra care."`,
      };
    }

    // Merchant history check would go here
    // if (merchantHasFulfillmentIssues) { escalate }

    // Can auto-resolve if tracking shows delivered 3+ days ago
    if (hasTracking && deliveryStatus === 'DELIVERED' && daysSinceDelivery >= 3) {
      return {
        action: 'REJECT_DISPUTE',
        recommendation: 'AUTO_RESOLVE',
        reasoning: `Item not received: Tracking confirms delivery ${daysSinceDelivery} days ago. Policy allows auto-resolve when delivery confirmed 3+ days and no escalation triggers.`,
      };
    }

    // Need tracking info to resolve
    if (!hasTracking) {
      return {
        action: 'NO_ACTION',
        recommendation: 'HUMAN_REVIEW',
        reasoning: 'Item not received: Missing tracking information. Policy requires tracking confirmation. Human should obtain tracking data and delivery confirmation.',
      };
    }

    // Has tracking but not yet delivered or insufficient time
    return {
      action: 'NO_ACTION',
      recommendation: 'HUMAN_REVIEW',
      reasoning: `Item not received: Tracking exists but delivery status unclear or too recent (${daysSinceDelivery} days). Requires human review.`,
    };
  }

  private analyzeChangedMind(context: IssueContext): {
    action: Decision['finalAction'];
    recommendation: 'AUTO_RESOLVE' | 'HUMAN_REVIEW' | 'ESCALATE';
    reasoning: string;
  } {
    const { transaction } = context;
    const daysFromPurchase = this.calculateDaysSince(transaction.createdAt);
    const hasShipped = transaction.metadata?.shipped === true;
    const isInstallmentPlan = transaction.metadata?.isInstallment === true;

    // Within 14 days AND not shipped - auto-refund
    if (daysFromPurchase <= this.config.refundEligibilityDays && !hasShipped) {
      let reasoning = `Changed mind: Within ${this.config.refundEligibilityDays}-day window (${daysFromPurchase} days) and item not shipped. Policy allows auto-refund.`;

      if (isInstallmentPlan) {
        reasoning += ' For installment plan: refund paid installments and cancel remaining.';
      }

      return {
        action: 'REFUND',
        recommendation: 'AUTO_RESOLVE',
        reasoning,
      };
    }

    // Outside window or shipped - escalate
    let reason = 'Changed mind: ';
    if (daysFromPurchase > this.config.refundEligibilityDays) {
      reason += `Outside ${this.config.refundEligibilityDays}-day eligibility window (${daysFromPurchase} days).`;
    }
    if (hasShipped) {
      reason += ' Item already shipped.';
    }
    reason += ' Policy requires escalation for human decision.';

    return {
      action: 'NO_ACTION',
      recommendation: 'ESCALATE',
      reasoning: reason,
    };
  }

  private calculateDaysSince(date: string): number {
    const past = new Date(date);
    const now = new Date();
    return Math.floor((now.getTime() - past.getTime()) / (1000 * 60 * 60 * 24));
  }

  private calculateHoursSince(date: string): number {
    const past = new Date(date);
    const now = new Date();
    return Math.floor((now.getTime() - past.getTime()) / (1000 * 60 * 60));
  }
}
