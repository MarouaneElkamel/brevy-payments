/**
 * Review Feedback Consumer
 * 
 * Listens to human review feedback and learns from it
 * Tracks accuracy metrics and adjusts confidence scoring over time
 */

import { Kafka, Consumer, EachMessagePayload } from 'kafkajs';
import { LearningPersistence } from './learning-persistence';

export interface ReviewFeedbackMessage {
  issueId: number;
  externalId: string;
  issueType: string;
  priority: string;
  amount: number;
  daysOverdue: number;
  aiRecommendation: string;
  aiConfidence: number;
  aiReasoning: string;
  humanAction: string;
  humanReasoning: string;
  agreedWithAi: boolean;
  modifiedAiRecommendation: boolean;
  reviewedAt: string;
}

export interface ReviewMetrics {
  totalReviews: number;
  agreedCount: number;
  disagreedCount: number;
  modifiedCount: number;
  accuracyRate: number;
  byConfidenceRange: {
    high: { total: number; agreed: number; rate: number };  // >= 90%
    medium: { total: number; agreed: number; rate: number }; // 70-89%
    low: { total: number; agreed: number; rate: number };    // < 70%
  };
  byIssueType: Map<string, { total: number; agreed: number; rate: number }>;
  byAction: Map<string, { total: number; agreed: number; rate: number }>;
}

export class ReviewFeedbackConsumer {
  private kafka: Kafka;
  private consumer: Consumer | null = null;
  private isRunning: boolean = false;
  private metrics: ReviewMetrics;
  private persistence: LearningPersistence;

  constructor(
    private kafkaBrokers: string[],
    private topic: string = 'review-feedback',
    private groupId: string = 'review-feedback-learner-group',
    persistence?: LearningPersistence
  ) {
    this.kafka = new Kafka({
      clientId: 'review-feedback-learner',
      brokers: kafkaBrokers,
      retry: {
        retries: 5,
        initialRetryTime: 300,
      },
      connectionTimeout: 10000,
      requestTimeout: 30000,
    });

    this.metrics = this.initializeMetrics();
    this.persistence = persistence || new LearningPersistence();
  }

  private initializeMetrics(): ReviewMetrics {
    return {
      totalReviews: 0,
      agreedCount: 0,
      disagreedCount: 0,
      modifiedCount: 0,
      accuracyRate: 0,
      byConfidenceRange: {
        high: { total: 0, agreed: 0, rate: 0 },
        medium: { total: 0, agreed: 0, rate: 0 },
        low: { total: 0, agreed: 0, rate: 0 },
      },
      byIssueType: new Map(),
      byAction: new Map(),
    };
  }

  /**
   * Start consuming review feedback
   */
  async start(): Promise<void> {
    console.log('\n📚 Starting Review Feedback Consumer...');
    console.log(`   Brokers: ${this.kafkaBrokers.join(', ')}`);
    console.log(`   Topic: ${this.topic}`);
    console.log(`   Group ID: ${this.groupId}`);

    // Initialize persistence layer
    await this.persistence.initialize();

    // Load existing learning state
    const state = this.persistence.getState();
    if (state) {
      console.log(`📖 Loaded learning history: ${state.totalReviews} reviews, ${(state.accuracyRate * 100).toFixed(1)}% accuracy`);
      
      // Show learning insights
      const insights = this.persistence.getLearningInsights();
      console.log('💡 Current Learning Insights:');
      insights.forEach(insight => console.log(`   • ${insight}`));
      console.log();
    }

    this.consumer = this.kafka.consumer({
      groupId: this.groupId,
      sessionTimeout: 30000,
      rebalanceTimeout: 60000,
      heartbeatInterval: 3000,
      allowAutoTopicCreation: true,
    });

    await this.consumer.connect();
    console.log('✓ Connected to Kafka');

    await this.consumer.subscribe({ topic: this.topic, fromBeginning: true });
    console.log(`✓ Subscribed to topic: ${this.topic}`);

    this.isRunning = true;

    await this.consumer.run({
      eachMessage: async (payload: EachMessagePayload) => {
        await this.handleReviewFeedback(payload);
      },
    });

    console.log('✓ Review feedback consumer ready\n');
  }

  /**
   * Stop consuming
   */
  async stop(): Promise<void> {
    console.log('\n🛑 Stopping Review Feedback Consumer...');
    this.isRunning = false;

    if (this.consumer) {
      await this.consumer.disconnect();
      this.consumer = null;
    }

    // Save learning state
    await this.persistence.shutdown();

    console.log('✓ Disconnected from Kafka');
  }

  /**
   * Handle incoming review feedback
   */
  private async handleReviewFeedback(payload: EachMessagePayload): Promise<void> {
    const { message } = payload;

    console.log('\n' + '='.repeat(80));
    console.log('📝 REVIEW FEEDBACK RECEIVED');
    console.log('='.repeat(80));

    try {
      const messageValue = message.value?.toString();
      if (!messageValue) {
        console.error('❌ Received empty message');
        return;
      }

      const feedback: ReviewFeedbackMessage = JSON.parse(messageValue);

      console.log('📊 Feedback Details:');
      console.log(`   Issue ID: ${feedback.issueId}`);
      console.log(`   Issue Type: ${feedback.issueType}`);
      console.log(`   AI Recommendation: ${feedback.aiRecommendation}`);
      console.log(`   AI Confidence: ${(feedback.aiConfidence * 100).toFixed(1)}%`);
      console.log(`   Human Action: ${feedback.humanAction}`);
      console.log(`   Agreed with AI: ${feedback.agreedWithAi ? '✅ Yes' : '❌ No'}`);
      console.log(`   Modified: ${feedback.modifiedAiRecommendation ? 'Yes' : 'No'}`);

      // Update in-memory metrics
      this.updateMetrics(feedback);

      // Store in persistent learning layer
      await this.persistence.recordFeedback(feedback);

      // Log learning insights
      this.logLearningInsights(feedback);

      console.log('='.repeat(80) + '\n');
    } catch (error) {
      console.error('❌ Error processing review feedback:', error);
      console.log('='.repeat(80) + '\n');
    }
  }

  /**
   * Update metrics based on feedback
   */
  private updateMetrics(feedback: ReviewFeedbackMessage): void {
    this.metrics.totalReviews++;

    if (feedback.agreedWithAi) {
      this.metrics.agreedCount++;
    } else {
      this.metrics.disagreedCount++;
    }

    if (feedback.modifiedAiRecommendation) {
      this.metrics.modifiedCount++;
    }

    this.metrics.accuracyRate = this.metrics.agreedCount / this.metrics.totalReviews;

    // Update confidence range metrics
    const confidenceRange = this.getConfidenceRange(feedback.aiConfidence);
    confidenceRange.total++;
    if (feedback.agreedWithAi) {
      confidenceRange.agreed++;
    }
    confidenceRange.rate = confidenceRange.agreed / confidenceRange.total;

    // Update issue type metrics
    if (!this.metrics.byIssueType.has(feedback.issueType)) {
      this.metrics.byIssueType.set(feedback.issueType, { total: 0, agreed: 0, rate: 0 });
    }
    const issueTypeMetrics = this.metrics.byIssueType.get(feedback.issueType)!;
    issueTypeMetrics.total++;
    if (feedback.agreedWithAi) {
      issueTypeMetrics.agreed++;
    }
    issueTypeMetrics.rate = issueTypeMetrics.agreed / issueTypeMetrics.total;

    // Update action metrics
    if (!this.metrics.byAction.has(feedback.aiRecommendation)) {
      this.metrics.byAction.set(feedback.aiRecommendation, { total: 0, agreed: 0, rate: 0 });
    }
    const actionMetrics = this.metrics.byAction.get(feedback.aiRecommendation)!;
    actionMetrics.total++;
    if (feedback.agreedWithAi) {
      actionMetrics.agreed++;
    }
    actionMetrics.rate = actionMetrics.agreed / actionMetrics.total;
  }

  /**
   * Get confidence range bucket
   */
  private getConfidenceRange(confidence: number): { total: number; agreed: number; rate: number } {
    if (confidence >= 0.9) {
      return this.metrics.byConfidenceRange.high;
    } else if (confidence >= 0.7) {
      return this.metrics.byConfidenceRange.medium;
    } else {
      return this.metrics.byConfidenceRange.low;
    }
  }

  /**
   * Log learning insights
   */
  private logLearningInsights(feedback: ReviewFeedbackMessage): void {
    console.log('\n💡 Learning Insights:');

    if (!feedback.agreedWithAi) {
      console.log(`   ⚠️  AI was incorrect - recommended ${feedback.aiRecommendation}, human chose ${feedback.humanAction}`);
      
      if (feedback.humanReasoning) {
        console.log(`   📝 Human reasoning: ${feedback.humanReasoning}`);
      }

      // Suggest confidence adjustment
      const confidence = feedback.aiConfidence * 100;
      if (confidence >= 90) {
        console.log(`   🎯 Suggestion: High confidence (${confidence.toFixed(1)}%) was wrong - may need to adjust thresholds`);
      } else if (confidence >= 70) {
        console.log(`   🎯 Suggestion: Medium confidence (${confidence.toFixed(1)}%) needed review - appropriate routing`);
      } else {
        console.log(`   🎯 Suggestion: Low confidence (${confidence.toFixed(1)}%) correctly flagged for review`);
      }
    } else {
      console.log(`   ✅ AI was correct - validated ${feedback.aiRecommendation}`);
      
      const confidence = feedback.aiConfidence * 100;
      if (confidence < 70 && feedback.agreedWithAi) {
        console.log(`   🎯 Suggestion: Low confidence (${confidence.toFixed(1)}%) but correct - could increase confidence for similar cases`);
      }
    }
  }

  /**
   * Get current metrics
   */
  public getMetrics(): ReviewMetrics {
    return { ...this.metrics };
  }

  /**
   * Print metrics summary
   */
  public printMetricsSummary(): void {
    console.log('\n' + '='.repeat(80));
    console.log('📊 LEARNING METRICS SUMMARY');
    console.log('='.repeat(80));
    console.log(`Total Reviews: ${this.metrics.totalReviews}`);
    console.log(`Overall Accuracy: ${(this.metrics.accuracyRate * 100).toFixed(1)}%`);
    console.log(`Agreed: ${this.metrics.agreedCount} | Disagreed: ${this.metrics.disagreedCount} | Modified: ${this.metrics.modifiedCount}`);

    console.log('\n📈 By Confidence Range:');
    console.log(`   High (≥90%):   ${this.metrics.byConfidenceRange.high.total} reviews, ${(this.metrics.byConfidenceRange.high.rate * 100).toFixed(1)}% accuracy`);
    console.log(`   Medium (70-89%): ${this.metrics.byConfidenceRange.medium.total} reviews, ${(this.metrics.byConfidenceRange.medium.rate * 100).toFixed(1)}% accuracy`);
    console.log(`   Low (<70%):    ${this.metrics.byConfidenceRange.low.total} reviews, ${(this.metrics.byConfidenceRange.low.rate * 100).toFixed(1)}% accuracy`);

    if (this.metrics.byIssueType.size > 0) {
      console.log('\n📋 By Issue Type:');
      for (const [type, metrics] of this.metrics.byIssueType.entries()) {
        console.log(`   ${type}: ${metrics.total} reviews, ${(metrics.rate * 100).toFixed(1)}% accuracy`);
      }
    }

    if (this.metrics.byAction.size > 0) {
      console.log('\n🎯 By AI Recommendation:');
      for (const [action, metrics] of this.metrics.byAction.entries()) {
        console.log(`   ${action}: ${metrics.total} reviews, ${(metrics.rate * 100).toFixed(1)}% accuracy`);
      }
    }

    console.log('='.repeat(80) + '\n');
  }

  /**
   * Check if consumer is running
   */
  public get running(): boolean {
    return this.isRunning;
  }

  /**
   * Get persistence layer (for confidence scoring)
   */
  public getPersistence(): LearningPersistence {
    return this.persistence;
  }
}

/**
 * Start review feedback consumer
 */
export async function startReviewFeedbackConsumer(
  kafkaBrokers: string[] = ['localhost:9092'],
  persistence?: LearningPersistence
): Promise<ReviewFeedbackConsumer> {
  const consumer = new ReviewFeedbackConsumer(kafkaBrokers, 'review-feedback', 'review-feedback-learner-group', persistence);
  await consumer.start();
  return consumer;
}
