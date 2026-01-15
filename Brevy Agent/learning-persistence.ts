/**
 * Learning Persistence Layer
 * 
 * Stores learning metrics and feedback data for:
 * 1. Persistent metrics across agent restarts
 * 2. Historical analysis and trend tracking
 * 3. Confidence score adjustment over time
 * 4. Pattern recognition for similar cases
 */

import * as fs from 'fs/promises';
import * as path from 'path';
import { ReviewFeedbackMessage } from './review-feedback-consumer';

export interface LearningState {
  version: string;
  lastUpdated: string;
  totalReviews: number;
  accuracyRate: number;
  
  // Confidence adjustments based on learning
  confidenceAdjustments: {
    byIssueType: Map<string, number>;      // +/- adjustment to base confidence
    byActionType: Map<string, number>;     // +/- adjustment to base confidence
    byAmountRange: Map<string, number>;    // +/- adjustment to base confidence
  };
  
  // Detailed metrics
  metrics: {
    overall: {
      agreed: number;
      disagreed: number;
      modified: number;
    };
    byConfidenceRange: {
      high: { total: number; agreed: number; rate: number };
      medium: { total: number; agreed: number; rate: number };
      low: { total: number; agreed: number; rate: number };
    };
    byIssueType: Record<string, { total: number; agreed: number; rate: number }>;
    byAction: Record<string, { total: number; agreed: number; rate: number }>;
  };
  
  // Historical feedback (last N items for pattern analysis)
  recentFeedback: Array<{
    issueId: number;
    issueType: string;
    aiRecommendation: string;
    aiConfidence: number;
    humanAction: string;
    agreedWithAi: boolean;
    timestamp: string;
  }>;
}

export class LearningPersistence {
  private storageDir: string;
  private stateFile: string;
  private feedbackFile: string;
  private state: LearningState | null = null;
  
  // Configuration
  private readonly MAX_RECENT_FEEDBACK = 1000; // Keep last 1000 reviews
  private readonly SAVE_INTERVAL_MS = 30000;   // Save every 30 seconds
  private saveTimer: NodeJS.Timeout | null = null;

  constructor(storageDir: string = './data') {
    this.storageDir = storageDir;
    this.stateFile = path.join(storageDir, 'learning-state.json');
    this.feedbackFile = path.join(storageDir, 'feedback-history.jsonl'); // Line-delimited JSON
  }

  /**
   * Initialize persistence layer
   */
  async initialize(): Promise<void> {
    console.log('📂 Initializing learning persistence...');
    
    // Create storage directory if it doesn't exist
    await fs.mkdir(this.storageDir, { recursive: true });
    
    // Load existing state or create new
    try {
      const stateData = await fs.readFile(this.stateFile, 'utf-8');
      this.state = JSON.parse(stateData, this.reviver);
      console.log(`✓ Loaded existing learning state (${this.state?.totalReviews || 0} reviews)`);
    } catch (error) {
      console.log('✓ Creating new learning state');
      this.state = this.createInitialState();
    }
    
    // Start auto-save
    this.startAutoSave();
    
    console.log('✓ Learning persistence ready\n');
  }

  /**
   * Create initial learning state
   */
  private createInitialState(): LearningState {
    return {
      version: '1.0.0',
      lastUpdated: new Date().toISOString(),
      totalReviews: 0,
      accuracyRate: 0,
      confidenceAdjustments: {
        byIssueType: new Map(),
        byActionType: new Map(),
        byAmountRange: new Map(),
      },
      metrics: {
        overall: {
          agreed: 0,
          disagreed: 0,
          modified: 0,
        },
        byConfidenceRange: {
          high: { total: 0, agreed: 0, rate: 0 },
          medium: { total: 0, agreed: 0, rate: 0 },
          low: { total: 0, agreed: 0, rate: 0 },
        },
        byIssueType: {},
        byAction: {},
      },
      recentFeedback: [],
    };
  }

  /**
   * Record new feedback
   */
  async recordFeedback(feedback: ReviewFeedbackMessage): Promise<void> {
    if (!this.state) {
      throw new Error('Learning persistence not initialized');
    }

    // Update metrics
    this.state.totalReviews++;
    this.state.lastUpdated = new Date().toISOString();

    if (feedback.agreedWithAi) {
      this.state.metrics.overall.agreed++;
    } else {
      this.state.metrics.overall.disagreed++;
    }

    if (feedback.modifiedAiRecommendation) {
      this.state.metrics.overall.modified++;
    }

    this.state.accuracyRate = 
      this.state.metrics.overall.agreed / this.state.totalReviews;

    // Update confidence range metrics
    const range = this.getConfidenceRange(feedback.aiConfidence);
    const rangeMetrics = this.state.metrics.byConfidenceRange[range];
    rangeMetrics.total++;
    if (feedback.agreedWithAi) {
      rangeMetrics.agreed++;
    }
    rangeMetrics.rate = rangeMetrics.agreed / rangeMetrics.total;

    // Update issue type metrics
    if (!this.state.metrics.byIssueType[feedback.issueType]) {
      this.state.metrics.byIssueType[feedback.issueType] = {
        total: 0,
        agreed: 0,
        rate: 0,
      };
    }
    const issueTypeMetrics = this.state.metrics.byIssueType[feedback.issueType];
    issueTypeMetrics.total++;
    if (feedback.agreedWithAi) {
      issueTypeMetrics.agreed++;
    }
    issueTypeMetrics.rate = issueTypeMetrics.agreed / issueTypeMetrics.total;

    // Update action metrics
    if (!this.state.metrics.byAction[feedback.aiRecommendation]) {
      this.state.metrics.byAction[feedback.aiRecommendation] = {
        total: 0,
        agreed: 0,
        rate: 0,
      };
    }
    const actionMetrics = this.state.metrics.byAction[feedback.aiRecommendation];
    actionMetrics.total++;
    if (feedback.agreedWithAi) {
      actionMetrics.agreed++;
    }
    actionMetrics.rate = actionMetrics.agreed / actionMetrics.total;

    // Add to recent feedback (keep last N)
    this.state.recentFeedback.push({
      issueId: feedback.issueId,
      issueType: feedback.issueType,
      aiRecommendation: feedback.aiRecommendation,
      aiConfidence: feedback.aiConfidence,
      humanAction: feedback.humanAction,
      agreedWithAi: feedback.agreedWithAi,
      timestamp: feedback.reviewedAt,
    });

    if (this.state.recentFeedback.length > this.MAX_RECENT_FEEDBACK) {
      this.state.recentFeedback.shift();
    }

    // Recalculate confidence adjustments
    this.recalculateConfidenceAdjustments();

    // Append to feedback history file
    await this.appendFeedbackToHistory(feedback);
  }

  /**
   * Recalculate confidence adjustments based on accuracy
   */
  private recalculateConfidenceAdjustments(): void {
    if (!this.state) return;

    const MIN_SAMPLES = 5; // Need at least 5 samples to adjust

    // Adjust by issue type
    for (const [issueType, metrics] of Object.entries(this.state.metrics.byIssueType)) {
      if (metrics.total >= MIN_SAMPLES) {
        // If accuracy is high, increase confidence; if low, decrease
        // Adjustment range: -0.15 to +0.15
        const adjustment = (metrics.rate - 0.5) * 0.3; // Scale to -0.15 to +0.15
        this.state.confidenceAdjustments.byIssueType.set(issueType, adjustment);
      }
    }

    // Adjust by action type
    for (const [action, metrics] of Object.entries(this.state.metrics.byAction)) {
      if (metrics.total >= MIN_SAMPLES) {
        const adjustment = (metrics.rate - 0.5) * 0.3;
        this.state.confidenceAdjustments.byActionType.set(action, adjustment);
      }
    }

    // Adjust by amount range (using recent feedback)
    const amountRanges = this.analyzeAmountRanges();
    for (const [range, metrics] of amountRanges.entries()) {
      if (metrics.total >= MIN_SAMPLES) {
        const adjustment = (metrics.rate - 0.5) * 0.3;
        this.state.confidenceAdjustments.byAmountRange.set(range, adjustment);
      }
    }
  }

  /**
   * Analyze accuracy by amount ranges
   */
  private analyzeAmountRanges(): Map<string, { total: number; agreed: number; rate: number }> {
    const ranges = new Map<string, { total: number; agreed: number; rate: number }>();
    
    if (!this.state) return ranges;

    for (const feedback of this.state.recentFeedback) {
      // You would need to store amount in recentFeedback
      // For now, just a placeholder structure
    }

    return ranges;
  }

  /**
   * Get confidence adjustment for a given context
   */
  getConfidenceAdjustment(
    issueType: string,
    actionType: string,
    amount?: number
  ): number {
    if (!this.state) return 0;

    let adjustment = 0;

    // Combine adjustments from different factors
    const issueTypeAdj = this.state.confidenceAdjustments.byIssueType.get(issueType) || 0;
    const actionTypeAdj = this.state.confidenceAdjustments.byActionType.get(actionType) || 0;

    // Weight: issue type (50%), action type (50%)
    adjustment = (issueTypeAdj * 0.5) + (actionTypeAdj * 0.5);

    // Cap adjustment at -0.15 to +0.15
    return Math.max(-0.15, Math.min(0.15, adjustment));
  }

  /**
   * Get current learning state
   */
  getState(): LearningState | null {
    return this.state;
  }

  /**
   * Save state to disk
   */
  async save(): Promise<void> {
    if (!this.state) return;

    try {
      const stateJson = JSON.stringify(this.state, this.replacer, 2);
      await fs.writeFile(this.stateFile, stateJson, 'utf-8');
    } catch (error) {
      console.error('❌ Failed to save learning state:', error);
    }
  }

  /**
   * Append feedback to history file
   */
  private async appendFeedbackToHistory(feedback: ReviewFeedbackMessage): Promise<void> {
    try {
      const line = JSON.stringify(feedback) + '\n';
      await fs.appendFile(this.feedbackFile, line, 'utf-8');
    } catch (error) {
      console.error('❌ Failed to append feedback to history:', error);
    }
  }

  /**
   * Start auto-save timer
   */
  private startAutoSave(): void {
    this.saveTimer = setInterval(async () => {
      await this.save();
    }, this.SAVE_INTERVAL_MS);
  }

  /**
   * Stop auto-save and perform final save
   */
  async shutdown(): Promise<void> {
    console.log('\n💾 Saving learning state...');
    
    if (this.saveTimer) {
      clearInterval(this.saveTimer);
      this.saveTimer = null;
    }
    
    await this.save();
    console.log('✓ Learning state saved');
  }

  /**
   * Get confidence range bucket
   */
  private getConfidenceRange(confidence: number): 'high' | 'medium' | 'low' {
    if (confidence >= 0.9) return 'high';
    if (confidence >= 0.7) return 'medium';
    return 'low';
  }

  /**
   * Custom JSON replacer for Maps
   */
  private replacer(key: string, value: any): any {
    if (value instanceof Map) {
      return {
        dataType: 'Map',
        value: Array.from(value.entries()),
      };
    }
    return value;
  }

  /**
   * Custom JSON reviver for Maps
   */
  private reviver(key: string, value: any): any {
    if (typeof value === 'object' && value !== null) {
      if (value.dataType === 'Map') {
        return new Map(value.value);
      }
    }
    return value;
  }

  /**
   * Export learning data for analysis
   */
  async exportData(outputPath: string): Promise<void> {
    if (!this.state) {
      throw new Error('Learning persistence not initialized');
    }

    const exportData = {
      state: this.state,
      exportedAt: new Date().toISOString(),
    };

    await fs.writeFile(outputPath, JSON.stringify(exportData, this.replacer, 2), 'utf-8');
    console.log(`✓ Learning data exported to ${outputPath}`);
  }

  /**
   * Get learning insights
   */
  getLearningInsights(): string[] {
    if (!this.state || this.state.totalReviews === 0) {
      return ['No learning data yet'];
    }

    const insights: string[] = [];

    // Overall performance
    insights.push(`Overall accuracy: ${(this.state.accuracyRate * 100).toFixed(1)}%`);

    // Best/worst issue types
    const issueTypes = Object.entries(this.state.metrics.byIssueType)
      .filter(([_, m]) => m.total >= 5)
      .sort((a, b) => b[1].rate - a[1].rate);

    if (issueTypes.length > 0) {
      const best = issueTypes[0];
      const worst = issueTypes[issueTypes.length - 1];
      insights.push(`Best performing issue type: ${best[0]} (${(best[1].rate * 100).toFixed(1)}%)`);
      insights.push(`Worst performing issue type: ${worst[0]} (${(worst[1].rate * 100).toFixed(1)}%)`);
    }

    // Confidence calibration
    const { high, medium, low } = this.state.metrics.byConfidenceRange;
    if (high.total > 0) {
      insights.push(`High confidence accuracy: ${(high.rate * 100).toFixed(1)}%`);
    }
    if (medium.total > 0) {
      insights.push(`Medium confidence accuracy: ${(medium.rate * 100).toFixed(1)}%`);
    }
    if (low.total > 0) {
      insights.push(`Low confidence accuracy: ${(low.rate * 100).toFixed(1)}%`);
    }

    return insights;
  }
}
