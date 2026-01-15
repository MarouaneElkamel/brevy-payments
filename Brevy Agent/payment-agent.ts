/**
 * Payment Resolution Agent
 * 
 * Main orchestrator that:
 * 1. Gathers context
 * 2. Analyzes policies
 * 3. Calculates confidence
 * 4. Routes based on confidence thresholds
 * 5. Executes or queues decisions
 */

import Anthropic from '@anthropic-ai/sdk';
import {
  AgentRecommendation,
  IssueContext,
  AgentConfig,
  DEFAULT_CONFIG,
  Decision,
} from './types';
import { BrevyMCPClient } from './mcp-client';
import { PolicyAnalyzer } from './policy-analyzer';
import { ConfidenceScorer } from './confidence-scorer';
import { LearningPersistence } from './learning-persistence';

export class PaymentResolutionAgent {
  private mcpClient: BrevyMCPClient;
  private policyAnalyzer: PolicyAnalyzer;
  private confidenceScorer: ConfidenceScorer;
  private anthropic: Anthropic;

  constructor(
    private config: AgentConfig = DEFAULT_CONFIG,
    learningPersistence?: LearningPersistence,
    apiKey?: string
  ) {
    this.mcpClient = new BrevyMCPClient(apiKey);
    this.policyAnalyzer = new PolicyAnalyzer(config);
    this.confidenceScorer = new ConfidenceScorer(config, learningPersistence);
    this.anthropic = new Anthropic({
      apiKey: apiKey || process.env.ANTHROPIC_API_KEY,
    });
  }

  /**
   * Process a payment issue from start to finish
   */
  async processIssue(issueId: number): Promise<{
    issueId: number;
    recommendation: AgentRecommendation;
    route: 'AUTO_EXECUTE' | 'FLAG_FOR_REVIEW' | 'HUMAN_DECISION';
    executed: boolean;
    error?: string;
  }> {
    console.log(`\n${'='.repeat(80)}`);
    console.log(`Processing Issue #${issueId}`);
    console.log('='.repeat(80));

    try {
      // Step 1: Gather context
      console.log('\n[Step 1] Gathering context...');
      const context = await this.mcpClient.gatherIssueContext(issueId);
      this.logContext(context);

      // Step 2: Analyze against policies
      console.log('\n[Step 2] Analyzing against policies...');
      const policyResult = await this.policyAnalyzer.analyzeIssue(context);
      console.log(`Policy recommendation: ${policyResult.recommendation}`);
      console.log(`Policy action: ${policyResult.action}`);
      console.log(`Policy reasoning: ${policyResult.reasoning}`);

      // Step 3: Calculate confidence (with learned adjustments)
      console.log('\n[Step 3] Calculating confidence...');
      const confidenceFactors = this.confidenceScorer.generateConfidenceFactors(context);
      const confidence = this.confidenceScorer.calculateConfidence(
        context,
        confidenceFactors,
        policyResult.recommendation // Pass action for learning-based adjustments
      );
      
      console.log(`\nConfidence Score: ${(confidence * 100).toFixed(1)}%`);
      console.log('\nConfidence Breakdown:');
      console.log(`  Policy Match: ${(confidenceFactors.policyMatch * 100).toFixed(1)}% - ${confidenceFactors.policyMatchReason}`);
      console.log(`  Data Quality: ${(confidenceFactors.dataCompleteness * 100).toFixed(1)}% - ${confidenceFactors.dataQualityReason}`);
      console.log(`  Risk Level: ${(confidenceFactors.riskLevel * 100).toFixed(1)}% - ${confidenceFactors.riskReason}`);
      console.log(`  Customer Reliability: ${(confidenceFactors.customerReliability * 100).toFixed(1)}% - ${confidenceFactors.customerReason}`);
      console.log(`  Complexity: ${(confidenceFactors.complexityScore * 100).toFixed(1)}% - ${confidenceFactors.complexityReason}`);
      console.log(`  Precedent: ${(confidenceFactors.precedentStrength * 100).toFixed(1)}% - ${confidenceFactors.precedentReason}`);

      // Build recommendation
      const recommendation: AgentRecommendation = {
        action: policyResult.action,
        recommendation: policyResult.recommendation,
        confidence,
        reasoning: this.buildComprehensiveReasoning(policyResult.reasoning, confidenceFactors, confidence),
        confidenceFactors,
      };

      // Step 4: Update issue with AI recommendation
      console.log('\n[Step 4] Recording AI recommendation...');
      await this.mcpClient.updateIssueAiRecommendation(
        issueId,
        recommendation.recommendation,
        confidence,
        recommendation.reasoning
      );

      // Step 5: Route based on AI recommendation and confidence
      console.log('\n[Step 5] Routing decision...');
      
      let executed = false;
      let route: 'AUTO_EXECUTE' | 'FLAG_FOR_REVIEW' | 'HUMAN_DECISION';

      // Check if AI explicitly recommends human review
      if (policyResult.recommendation === 'HUMAN_REVIEW') {
        console.log('⚠️  AI explicitly recommends HUMAN_REVIEW - routing to human regardless of confidence');
        route = 'HUMAN_DECISION';
        
        // Queue for human decision without executing
        console.log('\n[Queue] Queueing for human decision...');
        await this.mcpClient.updateIssueStatus(
          issueId,
          'HUMAN_REVIEW_REQUIRED',
          `AI recommends human review (confidence: ${(confidence * 100).toFixed(1)}%). ${policyResult.reasoning}`
        );
        executed = false;
        console.log('✓ Queued for human review');
        
      } else {
        // Route based on confidence for other recommendations
        route = this.routeDecision(confidence);
        console.log(`Route: ${route} (based on ${(confidence * 100).toFixed(1)}% confidence)`);

        if (route === 'AUTO_EXECUTE') {
          // Execute immediately
          console.log('\n[Execution] Auto-executing decision...');
          await this.executeDecision(issueId, recommendation, false);
          executed = true;
          console.log('✓ Decision executed successfully');

        } else if (route === 'FLAG_FOR_REVIEW') {
          // Execute but flag for async review
          console.log('\n[Execution] Executing with human review flag...');
          await this.executeDecision(issueId, recommendation, false);
          await this.mcpClient.updateIssueStatus(
            issueId,
            'HUMAN_REVIEW_REQUIRED',
            'Executed with confidence below 90%. Flagged for async human review.'
          );
          executed = true;
          console.log('✓ Decision executed and flagged for review');

        } else {
          // Queue for human decision
          console.log('\n[Queue] Queueing for human decision...');
          await this.mcpClient.updateIssueStatus(
            issueId,
            'HUMAN_REVIEW_REQUIRED',
            'Confidence below 70%. Human decision required before execution.'
          );
          executed = false;
          console.log('✓ Queued for human review');
        }
      }

      console.log(`\n${'='.repeat(80)}`);
      console.log(`Issue #${issueId} Processing Complete`);
      console.log('='.repeat(80));

      return {
        issueId,
        recommendation,
        route,
        executed,
      };

    } catch (error) {
      console.error(`\n[ERROR] Failed to process issue ${issueId}:`, error);
      
      // Update issue status to escalated on error
      try {
        await this.mcpClient.updateIssueStatus(
          issueId,
          'ESCALATED',
          `Error during processing: ${error instanceof Error ? error.message : 'Unknown error'}`
        );
      } catch (updateError) {
        console.error('[ERROR] Failed to update issue status:', updateError);
      }

      return {
        issueId,
        recommendation: {
          action: 'NO_ACTION',
          recommendation: 'ESCALATE',
          confidence: 0,
          reasoning: 'Error during processing',
          confidenceFactors: this.confidenceScorer.generateConfidenceFactors({} as IssueContext),
        },
        route: 'HUMAN_DECISION',
        executed: false,
        error: error instanceof Error ? error.message : 'Unknown error',
      };
    }
  }

  /**
   * Execute a decision (create decision record and update issue)
   */
  private async executeDecision(
    issueId: number,
    recommendation: AgentRecommendation,
    isHumanOverride: boolean
  ): Promise<void> {
    // Create decision record
    await this.mcpClient.createDecision(
      issueId,
      'AI',
      recommendation.action,
      recommendation.reasoning,
      isHumanOverride,
      recommendation.recommendation,
      recommendation.confidence
    );

    // If action indicates resolution, resolve the issue
    if (recommendation.action !== 'NO_ACTION') {
      const statusMap: Record<Decision['finalAction'], string> = {
        'RETRY_PAYMENT': 'System will retry payment automatically',
        'MODIFY_PLAN': 'Plan modification initiated',
        'REFUND': 'Refund processed',
        'CANCEL_PLAN': 'Plan cancelled',
        'REJECT_DISPUTE': 'Dispute rejected based on evidence',
        'NO_ACTION': 'No action required',
      };

      if (recommendation.recommendation === 'AUTO_RESOLVE' && 
          recommendation.confidence >= this.config.autoExecuteThreshold) {
        await this.mcpClient.resolveIssue(
          issueId,
          `Auto-resolved: ${statusMap[recommendation.action]}`
        );
      }
    }
  }

  /**
   * Route decision based on confidence thresholds
   */
  private routeDecision(confidence: number): 'AUTO_EXECUTE' | 'FLAG_FOR_REVIEW' | 'HUMAN_DECISION' {
    if (confidence >= this.config.autoExecuteThreshold) {
      return 'AUTO_EXECUTE';
    } else if (confidence >= this.config.flagForReviewThreshold) {
      return 'FLAG_FOR_REVIEW';
    } else {
      return 'HUMAN_DECISION';
    }
  }

  /**
   * Build comprehensive reasoning that combines policy analysis and confidence factors
   */
  private buildComprehensiveReasoning(
    policyReasoning: string,
    factors: typeof ConfidenceScorer.prototype.generateConfidenceFactors extends (...args: any[]) => infer R ? R : never,
    confidence: number
  ): string {
    const parts: string[] = [];

    // Policy reasoning
    parts.push(`POLICY ANALYSIS: ${policyReasoning}`);

    // Confidence summary
    parts.push(`\nCONFIDENCE: ${(confidence * 100).toFixed(1)}%`);

    // Key factors
    const keyFactors: string[] = [];
    
    if (factors.policyMatch >= 0.85) {
      keyFactors.push(`Strong policy alignment (${(factors.policyMatch * 100).toFixed(0)}%)`);
    } else if (factors.policyMatch < 0.6) {
      keyFactors.push(`Weak policy alignment (${(factors.policyMatch * 100).toFixed(0)}%)`);
    }

    if (factors.riskLevel > 0.5) {
      keyFactors.push(`High risk factors detected`);
    }

    if (factors.dataCompleteness < 0.8) {
      keyFactors.push(`Incomplete data quality`);
    }

    if (factors.customerReliability >= 0.7) {
      keyFactors.push(`Reliable customer`);
    }

    if (keyFactors.length > 0) {
      parts.push(`\nKEY FACTORS: ${keyFactors.join('; ')}`);
    }

    return parts.join('');
  }

  /**
   * Log context information
   */
  private logContext(context: IssueContext): void {
    console.log(`\nIssue:`);
    console.log(`  ID: ${context.issue.id}`);
    console.log(`  Type: ${context.issue.issueType}`);
    console.log(`  Reason: ${context.issue.reason}`);
    console.log(`  Status: ${context.issue.status}`);
    console.log(`  Priority: ${context.issue.priority}`);
    console.log(`  Auto Retry Count: ${context.issue.autoRetryCount}`);

    console.log(`\nCustomer:`);
    console.log(`  ID: ${context.customer.id}`);
    console.log(`  Name: ${context.customer.name}`);
    console.log(`  Email: ${context.customer.email}`);
    console.log(`  Risk Score: ${context.customer.riskScore}`);
    console.log(`  Lifetime Spend: $${context.customer.lifetimeSpend.toFixed(2)}`);
    console.log(`  Payment History: ${context.customer.paymentHistory.successfulPayments} successful, ${context.customer.paymentHistory.failedPayments} failed, ${context.customer.paymentHistory.disputes} disputes`);

    console.log(`\nTransaction:`);
    console.log(`  ID: ${context.transaction.id}`);
    console.log(`  Amount: $${context.transaction.amount.toFixed(2)} ${context.transaction.currency}`);
    console.log(`  Status: ${context.transaction.status}`);
    console.log(`  Payment Method: ${context.transaction.paymentMethod}`);
    if (context.transaction.failureReason) {
      console.log(`  Failure Reason: ${context.transaction.failureReason}`);
    }
  }

  /**
   * Use Claude to analyze complex edge cases
   */
  async analyzeComplexCase(context: IssueContext): Promise<string> {
    const prompt = `You are a payment resolution expert. Analyze this payment issue and provide a recommendation.

Issue Details:
- Type: ${context.issue.issueType}
- Reason: ${context.issue.reason}
- Auto Retry Count: ${context.issue.autoRetryCount}

Customer Profile:
- Risk Score: ${context.customer.riskScore}
- Lifetime Spend: $${context.customer.lifetimeSpend}
- Payment Success Rate: ${this.calculateSuccessRate(context.customer)}%
- Disputes: ${context.customer.paymentHistory.disputes}

Transaction:
- Amount: $${context.transaction.amount}
- Status: ${context.transaction.status}
- Payment Method: ${context.transaction.paymentMethod}

Based on the policies document, what action should we take? Consider:
1. Policy guidelines
2. Customer value and reliability
3. Risk factors
4. Financial impact

Provide a clear recommendation.`;

    const response = await this.anthropic.messages.create({
      model: 'claude-sonnet-4-20250514',
      max_tokens: 1500,
      messages: [{
        role: 'user',
        content: prompt,
      }],
    });

    const textContent = response.content.find(block => block.type === 'text');
    return textContent && 'text' in textContent ? textContent.text : '';
  }

  private calculateSuccessRate(customer: IssueContext['customer']): number {
    const total = customer.paymentHistory.successfulPayments + customer.paymentHistory.failedPayments;
    if (total === 0) return 0;
    return Math.round((customer.paymentHistory.successfulPayments / total) * 100);
  }
}
