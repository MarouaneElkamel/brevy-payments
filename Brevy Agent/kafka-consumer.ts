/**
 * Kafka Consumer for Payment Issues
 * 
 * Listens to Kafka queue for new payment issues and processes them
 * Supports both group-based and simple polling modes
 */

import { Kafka, Consumer, EachMessagePayload, Admin, PartitionAssigner, PartitionAssigners } from 'kafkajs';
import { PaymentResolutionAgent } from './payment-agent';
import { PaymentIssueMessage } from './types';

export class PaymentIssueConsumer {
  private kafka: Kafka;
  private consumer: Consumer | null = null;
  private agent: PaymentResolutionAgent;
  private isRunning: boolean = false;
  private useSimpleMode: boolean = false;
  private pollingInterval: NodeJS.Timeout | null = null;
  private lastOffsets: Map<number, string> = new Map();

  constructor(
    private kafkaBrokers: string[],
    private topic: string,
    private groupId: string,
    agent: PaymentResolutionAgent
  ) {
    this.kafka = new Kafka({
      clientId: 'payment-resolution-agent',
      brokers: kafkaBrokers,
      retry: {
        retries: 5,
        initialRetryTime: 300,
      },
      connectionTimeout: 10000,
      requestTimeout: 30000,
    });

    this.agent = agent;
  }

  /**
   * Check if consumer groups are supported
   */
  private async checkConsumerGroupSupport(): Promise<boolean> {
    try {
      // Create a test consumer and try to connect
      const testConsumer = this.kafka.consumer({ 
        groupId: this.groupId + '-test',
        sessionTimeout: 5000,
      });
      
      await testConsumer.connect();
      await testConsumer.subscribe({ topic: this.topic, fromBeginning: false });
      
      // Try to run for a second to see if group coordinator works
      const timeout = new Promise((resolve) => setTimeout(resolve, 2000));
      const run = testConsumer.run({
        eachMessage: async () => {},
      });
      
      await Promise.race([run, timeout]);
      await testConsumer.disconnect();
      
      return true;
    } catch (error: any) {
      if (error.message?.includes('group coordinator') || error.message?.includes('GroupCoordinator')) {
        return false;
      }
      // Other errors might be transient
      return false;
    }
  }

  /**
   * Start consuming messages
   */
  async start(): Promise<void> {
    console.log('🚀 Starting Payment Issue Consumer...');
    console.log(`   Brokers: ${this.kafkaBrokers.join(', ')}`);
    console.log(`   Topic: ${this.topic}`);
    console.log(`   Group ID: ${this.groupId}`);

    // Check if consumer groups are supported
    console.log('   Checking consumer group support...');
    const supportsGroups = await this.checkConsumerGroupSupport();
    
    if (!supportsGroups) {
      console.log('   ⚠️  Consumer groups not supported - using simple polling mode');
      this.useSimpleMode = true;
      await this.startSimpleMode();
    } else {
      console.log('   ✓ Consumer groups supported');
      await this.startWithGroups();
    }
  }

  /**
   * Start consumer with group coordination
   */
  private async startWithGroups(): Promise<void> {
    this.consumer = this.kafka.consumer({ 
      groupId: this.groupId,
      sessionTimeout: 30000,
      rebalanceTimeout: 60000,
      heartbeatInterval: 3000,
      allowAutoTopicCreation: true,
    });

    // Add error handlers
    this.consumer.on('consumer.crash', async (event) => {
      console.error('❌ Consumer crashed:', event.payload.error.message);
      
      if (event.payload.error.message?.includes('group coordinator')) {
        console.log('🔄 Switching to simple polling mode...');
        this.useSimpleMode = true;
        
        try {
          await this.consumer?.disconnect();
        } catch (e) {
          // Ignore
        }
        
        this.consumer = null;
        await this.startSimpleMode();
      }
    });

    await this.consumer.connect();
    console.log('✓ Connected to Kafka');

    await this.consumer.subscribe({ topic: this.topic, fromBeginning: false });
    console.log(`✓ Subscribed to topic: ${this.topic}`);

    this.isRunning = true;

    await this.consumer.run({
      autoCommit: false, // Manual commit to ensure skipped messages are committed
      eachMessage: async (payload: EachMessagePayload) => {
        try {
          await this.handleMessage(payload);
        } finally {
          // Always commit offset, even if message was skipped or failed
          // This prevents re-reading the same invalid messages
          await payload.heartbeat();
          if (this.consumer) {
            await this.consumer.commitOffsets([{
              topic: payload.topic,
              partition: payload.partition,
              offset: (BigInt(payload.message.offset) + BigInt(1)).toString()
            }]);
          }
        }
      },
    });

    console.log('✓ Consumer running and ready to process messages\n');
  }

  /**
   * Start simple polling mode (no consumer groups)
   */
  private async startSimpleMode(): Promise<void> {
    console.log('🔄 Starting simple polling mode...');
    
    // Get admin client to get topic metadata
    const admin = this.kafka.admin();
    await admin.connect();
    
    try {
      const topicMetadata = await admin.fetchTopicMetadata({ topics: [this.topic] });
      const partitions = topicMetadata.topics[0]?.partitions || [];
      
      console.log(`✓ Found ${partitions.length} partition(s)`);
      
      // Initialize last offsets to -1 (will fetch latest)
      for (const partition of partitions) {
        this.lastOffsets.set(partition.partitionId, '-1');
      }
    } finally {
      await admin.disconnect();
    }
    
    console.log('✓ Simple consumer initialized');
    console.log('✓ Polling for new messages (every 5 seconds)\n');
    
    this.isRunning = true;
    
    // Start polling
    this.poll();
  }

  /**
   * Poll for new messages (simple mode)
   */
  private async poll(): Promise<void> {
    if (!this.isRunning) return;

    try {
      // Create a temporary consumer for fetching (no group coordination)
      const tempConsumer = this.kafka.consumer({ 
        groupId: `${this.groupId}-simple-${Date.now()}`,
        sessionTimeout: 10000,
      });
      
      await tempConsumer.connect();
      await tempConsumer.subscribe({ topic: this.topic, fromBeginning: false });
      
      // Fetch messages
      let messageCount = 0;
      
      await tempConsumer.run({
        autoCommit: false,
        partitionsConsumedConcurrently: 1,
        eachMessage: async (payload: EachMessagePayload) => {
          const { partition, message } = payload;
          const offset = message.offset;
          
          // Check if we've already processed this offset
          const lastOffset = this.lastOffsets.get(partition) || '-1';
          if (lastOffset !== '-1' && BigInt(offset) <= BigInt(lastOffset)) {
            return; // Already processed
          }
          
          await this.handleMessage(payload);
          this.lastOffsets.set(partition, offset);
          messageCount++;
        },
      });
      
      // Disconnect after short fetch
      setTimeout(async () => {
        try {
          await tempConsumer.stop();
          await tempConsumer.disconnect();
        } catch (e) {
          // Ignore
        }
        
        // Schedule next poll
        this.pollingInterval = setTimeout(() => this.poll(), 5000);
      }, 1000);
      
    } catch (error: any) {
      console.error('Error in polling:', error.message);
      
      // Retry in 5 seconds
      if (this.isRunning) {
        this.pollingInterval = setTimeout(() => this.poll(), 5000);
      }
    }
  }

  /**
   * Stop consuming messages
   */
  async stop(): Promise<void> {
    console.log('\n🛑 Stopping Payment Issue Consumer...');
    this.isRunning = false;
    
    if (this.pollingInterval) {
      clearTimeout(this.pollingInterval);
      this.pollingInterval = null;
    }
    
    if (this.consumer) {
      await this.consumer.disconnect();
      this.consumer = null;
    }
    
    console.log('✓ Disconnected from Kafka');
  }

  /**
   * Handle incoming Kafka message
   */
  private async handleMessage(payload: EachMessagePayload): Promise<void> {
    const { topic, partition, message } = payload;
    const startTime = Date.now();

    console.log('\n' + '='.repeat(80));
    console.log('🔔 NEW KAFKA MESSAGE RECEIVED');
    console.log('='.repeat(80));

    try {
      // Parse message
      const messageValue = message.value?.toString();
      if (!messageValue) {
        console.error('❌ Received empty message');
        return;
      }

      // Try to parse as JSON
      let issueMessage: PaymentIssueMessage;
      try {
        issueMessage = JSON.parse(messageValue);
      } catch (parseError) {
        console.log('⚠️  SKIPPED - Not a valid JSON message');
        console.log(`   Raw message: ${messageValue.substring(0, 100)}${messageValue.length > 100 ? '...' : ''}`);
        console.log('─'.repeat(80) + '\n');
        return;
      }

      // Validate message structure
      if (!issueMessage.issueId || !issueMessage.eventType) {
        console.log('⚠️  SKIPPED - Missing required fields (issueId or eventType)');
        console.log(`   Message: ${JSON.stringify(issueMessage).substring(0, 200)}`);
        console.log('─'.repeat(80) + '\n');
        return;
      }

      console.log('📨 Message Details:');
      console.log(`   Topic: ${topic}`);
      console.log(`   Partition: ${partition}`);
      console.log(`   Offset: ${message.offset}`);
      console.log(`   Issue ID: ${issueMessage.issueId}`);
      console.log(`   Event Type: ${issueMessage.eventType}`);
      console.log(`   Timestamp: ${issueMessage.timestamp}`);

      // Only process ISSUE_CREATED events
      if (issueMessage.eventType !== 'ISSUE_CREATED') {
        console.log('\n⊘ SKIPPED - Not an ISSUE_CREATED event\n');
        return;
      }

      // Process the issue
      console.log('\n⚙️  STARTING PROCESSING...');
      console.log(`   Issue #${issueMessage.issueId}`);
      console.log(`   Started at: ${new Date().toISOString()}`);
      console.log('─'.repeat(80));
      
      const result = await this.agent.processIssue(issueMessage.issueId);
      
      const duration = Date.now() - startTime;
      console.log('─'.repeat(80));
      console.log(`✅ PROCESSING COMPLETE (${duration}ms)`);

      // Log result
      this.logProcessingResult(result);
      
      console.log('='.repeat(80) + '\n');

    } catch (error) {
      const duration = Date.now() - startTime;
      console.log('─'.repeat(80));
      console.error(`\n❌ PROCESSING FAILED (${duration}ms)`);
      console.error('   Topic:', topic);
      console.error('   Partition:', partition);
      console.error('   Offset:', message.offset);
      
      if (error instanceof Error) {
        console.error('   Error:', error.message);
        if (error.stack) {
          console.error('\n   Stack trace:');
          console.error('   ' + error.stack.split('\n').slice(0, 5).join('\n   '));
        }
      }
      console.log('='.repeat(80) + '\n');
    }
  }

  /**
   * Log processing result
   */
  private logProcessingResult(result: {
    issueId: number;
    route: 'AUTO_EXECUTE' | 'FLAG_FOR_REVIEW' | 'HUMAN_DECISION';
    executed: boolean;
    recommendation: any;
    error?: string;
  }): void {
    console.log('\n📊 PROCESSING RESULT:');
    console.log(`   Issue ID: #${result.issueId}`);
    console.log(`   Confidence: ${(result.recommendation.confidence * 100).toFixed(1)}%`);
    console.log(`   Recommended Action: ${result.recommendation.action}`);
    console.log(`   Route: ${result.route}`);
    console.log(`   Executed: ${result.executed ? '✅ Yes' : '⏸️  No'}`);

    if (result.error) {
      console.log(`   ❌ Error: ${result.error}`);
    } else {
      const icon = result.route === 'AUTO_EXECUTE' ? '✅' : 
                   result.route === 'FLAG_FOR_REVIEW' ? '⚠️' : '👤';
      console.log(`\n   ${icon} ${this.getStatusMessage(result.route)}`);
    }
  }

  /**
   * Get human-readable status message
   */
  private getStatusMessage(route: 'AUTO_EXECUTE' | 'FLAG_FOR_REVIEW' | 'HUMAN_DECISION'): string {
    switch (route) {
      case 'AUTO_EXECUTE':
        return 'Auto-executed (≥90% confidence)';
      case 'FLAG_FOR_REVIEW':
        return 'Executed with review flag (70-89% confidence)';
      case 'HUMAN_DECISION':
        return 'Queued for human decision (<70% confidence)';
    }
  }

  /**
   * Check if consumer is running
   */
  public get running(): boolean {
    return this.isRunning;
  }
}

/**
 * Example usage and setup
 */
export async function startPaymentIssueConsumer(
  kafkaBrokers: string[] = ['localhost:9092'],
  topic: string = 'payment-issues',
  groupId: string = 'payment-resolution-agent-group',
  agent?: PaymentResolutionAgent
): Promise<PaymentIssueConsumer> {
  
  // Create agent if not provided
  if (!agent) {
    agent = new PaymentResolutionAgent();
  }

  // Create consumer
  const consumer = new PaymentIssueConsumer(
    kafkaBrokers,
    topic,
    groupId,
    agent
  );

  // Start consuming
  await consumer.start();

  return consumer;
}
