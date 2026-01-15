/**
 * Main Entry Point for Payment Resolution Agent
 * 
 * Provides both CLI and programmatic interfaces
 */

import 'dotenv/config';
import { PaymentResolutionAgent } from './payment-agent';
import { startPaymentIssueConsumer, PaymentIssueConsumer } from './kafka-consumer';
import { startReviewFeedbackConsumer, ReviewFeedbackConsumer } from './review-feedback-consumer';
import { LearningPersistence } from './learning-persistence';
import { DEFAULT_CONFIG } from './types';

/**
 * Process a single issue (useful for testing or manual processing)
 */
async function processSingleIssue(issueId: number): Promise<void> {
  console.log('Payment Resolution Agent - Single Issue Mode');
  console.log('='.repeat(80));

  const agent = new PaymentResolutionAgent();
  const result = await agent.processIssue(issueId);

  console.log('\n📊 Final Result:');
  console.log(JSON.stringify(result, null, 2));
}

/**
 * Start the Kafka consumer (daemon mode)
 */
async function startDaemonMode(): Promise<void> {
  console.log('Payment Resolution Agent - Daemon Mode with Learning');
  console.log('='.repeat(80));
  console.log('Configuration:');
  console.log(`  Auto-execute threshold: ≥${DEFAULT_CONFIG.autoExecuteThreshold * 100}%`);
  console.log(`  Flag for review threshold: ≥${DEFAULT_CONFIG.flagForReviewThreshold * 100}%`);
  console.log(`  Human decision threshold: <${DEFAULT_CONFIG.humanDecisionThreshold * 100}%`);
  console.log(`  Learning: ENABLED (persistent across restarts)`);
  console.log('='.repeat(80) + '\n');

  const kafkaBrokers = process.env.PAYMENT_AGENT_KAFKA_BROKERS?.split(',') || ['localhost:9092'];
  const topic = process.env.PAYMENT_AGENT_KAFKA_TOPIC || 'payment-issues';
  const groupId = process.env.PAYMENT_AGENT_KAFKA_GROUP_ID || 'payment-resolution-agent-group';

  // Create shared learning persistence layer
  const learningPersistence = new LearningPersistence();

  // Start review feedback consumer for learning (this will initialize persistence)
  const feedbackConsumer = await startReviewFeedbackConsumer(kafkaBrokers, learningPersistence);

  // Create agent with learning-aware confidence scoring
  const agent = new PaymentResolutionAgent(DEFAULT_CONFIG, feedbackConsumer.getPersistence());

  // Start payment issue consumer
  const consumer = await startPaymentIssueConsumer(kafkaBrokers, topic, groupId, agent);

  // Periodically print learning metrics
  const metricsInterval = setInterval(() => {
    if (feedbackConsumer.getMetrics().totalReviews > 0) {
      feedbackConsumer.printMetricsSummary();
    }
  }, 60000); // Every minute

  // Handle graceful shutdown
  const shutdown = async () => {
    console.log('\n\n📋 Shutting down gracefully...');
    clearInterval(metricsInterval);
    await consumer.stop();
    await feedbackConsumer.stop();
    
    // Print final metrics
    if (feedbackConsumer.getMetrics().totalReviews > 0) {
      console.log('\n📊 Final Learning Metrics:');
      feedbackConsumer.printMetricsSummary();
    }
    
    process.exit(0);
  };

  process.on('SIGINT', shutdown);
  process.on('SIGTERM', shutdown);

  // Keep process alive
  await new Promise(() => {});
}

/**
 * CLI Entry Point
 */
async function main() {
  const args = process.argv.slice(2);
  const command = args[0];

  try {
    if (command === 'process' && args[1]) {
      // Process a single issue
      const issueId = parseInt(args[1], 10);
      if (isNaN(issueId)) {
        console.error('Error: Invalid issue ID');
        printUsage();
        process.exit(1);
      }
      await processSingleIssue(issueId);
    } else if (command === 'start' || !command) {
      // Start daemon mode
      await startDaemonMode();
    } else {
      printUsage();
      process.exit(1);
    }
  } catch (error) {
    console.error('\n❌ Fatal error:', error);
    process.exit(1);
  }
}

/**
 * Print usage information
 */
function printUsage(): void {
  console.log(`
Payment Resolution Agent

USAGE:
  npm start                    Start Kafka consumer (daemon mode)
  npm run process <issue-id>   Process a single issue

ENVIRONMENT VARIABLES:
  ANTHROPIC_API_KEY                   Anthropic API key (required)
  PAYMENT_AGENT_KAFKA_BROKERS         Comma-separated Kafka brokers (default: localhost:9092)
  PAYMENT_AGENT_KAFKA_TOPIC           Kafka topic name (default: payment-issues)
  PAYMENT_AGENT_KAFKA_GROUP_ID        Kafka consumer group (default: payment-resolution-agent-group)

EXAMPLES:
  # Start the agent in daemon mode
  npm start

  # Process issue #123
  npm run process 123

  # Use custom Kafka configuration
  PAYMENT_AGENT_KAFKA_BROKERS=kafka1:9092,kafka2:9092 PAYMENT_AGENT_KAFKA_TOPIC=prod-payment-issues npm start

CONFIDENCE ROUTING:
  ≥90%: Auto-execute immediately
  70-89%: Execute but flag for async human review
  <70%: Queue for human decision before execution
`);
}

// Run if called directly
if (require.main === module) {
  main();
}

export {
  PaymentResolutionAgent,
  startPaymentIssueConsumer,
  PaymentIssueConsumer,
  startReviewFeedbackConsumer,
  ReviewFeedbackConsumer,
};
