/**
 * Example Test Script
 * 
 * Demonstrates the agent with mock data (no Kafka or MCP required)
 */

import { PaymentResolutionAgent } from './payment-agent';
import { ConfidenceScorer } from './confidence-scorer';
import { PolicyAnalyzer } from './policy-analyzer';
import { IssueContext } from './types';

// Mock issue contexts for testing
const mockContexts: Record<string, IssueContext> = {
  // Scenario 1: Simple insufficient funds - should auto-execute
  insufficientFunds: {
    issue: {
      id: 1,
      status: 'PENDING',
      priority: 'MEDIUM',
      issueType: 'DECLINED_PAYMENT',
      reason: 'INSUFFICIENT_FUNDS',
      customerId: 100,
      transactionId: 200,
      createdAt: new Date(Date.now() - 2 * 24 * 60 * 60 * 1000).toISOString(), // 2 days ago
      updatedAt: new Date().toISOString(),
      autoRetryCount: 1,
    },
    customer: {
      id: 100,
      email: 'john@example.com',
      name: 'John Doe',
      riskScore: 'LOW',
      lifetimeSpend: 1250.00,
      paymentHistory: {
        successfulPayments: 45,
        failedPayments: 3,
        disputes: 0,
      },
      createdAt: new Date(Date.now() - 365 * 24 * 60 * 60 * 1000).toISOString(), // 1 year ago
    },
    transaction: {
      id: 200,
      amount: 49.99,
      currency: 'USD',
      status: 'FAILED',
      paymentMethod: 'visa_1234',
      customerId: 100,
      createdAt: new Date(Date.now() - 2 * 24 * 60 * 60 * 1000).toISOString(),
      failureReason: 'INSUFFICIENT_FUNDS',
    },
  },

  // Scenario 2: Missed installment in grace period - medium confidence
  missedInstallment: {
    issue: {
      id: 2,
      status: 'PENDING',
      priority: 'MEDIUM',
      issueType: 'MISSED_INSTALLMENT',
      reason: 'PAYMENT_OVERDUE',
      customerId: 101,
      transactionId: 201,
      createdAt: new Date(Date.now() - 5 * 24 * 60 * 60 * 1000).toISOString(), // 5 days ago
      updatedAt: new Date().toISOString(),
      autoRetryCount: 0,
    },
    customer: {
      id: 101,
      email: 'jane@example.com',
      name: 'Jane Smith',
      riskScore: 'MEDIUM',
      lifetimeSpend: 800.00,
      paymentHistory: {
        successfulPayments: 20,
        failedPayments: 6,
        disputes: 1,
      },
      createdAt: new Date(Date.now() - 180 * 24 * 60 * 60 * 1000).toISOString(), // 6 months ago
    },
    transaction: {
      id: 201,
      amount: 150.00,
      currency: 'USD',
      status: 'FAILED',
      paymentMethod: 'mastercard_5678',
      customerId: 101,
      createdAt: new Date(Date.now() - 5 * 24 * 60 * 60 * 1000).toISOString(),
      failureReason: 'DECLINED',
      metadata: {
        isInstallment: true,
        installmentNumber: 3,
        totalInstallments: 6,
      },
    },
  },

  // Scenario 3: Fraud claim - should escalate immediately
  fraudClaim: {
    issue: {
      id: 3,
      status: 'PENDING',
      priority: 'CRITICAL',
      issueType: 'DISPUTE',
      reason: 'UNAUTHORIZED_TRANSACTION',
      customerId: 102,
      transactionId: 202,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
      autoRetryCount: 0,
    },
    customer: {
      id: 102,
      email: 'bob@example.com',
      name: 'Bob Johnson',
      riskScore: 'MEDIUM',
      lifetimeSpend: 1200.00,
      paymentHistory: {
        successfulPayments: 35,
        failedPayments: 6,
        disputes: 0,
      },
      createdAt: new Date(Date.now() - 270 * 24 * 60 * 60 * 1000).toISOString(), // 9 months ago
    },
    transaction: {
      id: 202,
      amount: 895.00,
      currency: 'USD',
      status: 'COMPLETED',
      paymentMethod: 'visa_9012',
      customerId: 102,
      createdAt: new Date(Date.now() - 3 * 24 * 60 * 60 * 1000).toISOString(),
      metadata: {
        deviceFingerprint: 'abc123',
        ipAddress: '192.168.1.100',
      },
    },
  },

  // Scenario 4: Refund request - auto-resolve
  refundRequest: {
    issue: {
      id: 4,
      status: 'PENDING',
      priority: 'LOW',
      issueType: 'REFUND_REQUEST',
      reason: 'CHANGED_MIND',
      customerId: 103,
      transactionId: 203,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
      autoRetryCount: 0,
    },
    customer: {
      id: 103,
      email: 'alice@example.com',
      name: 'Alice Williams',
      riskScore: 'LOW',
      lifetimeSpend: 2500.00,
      paymentHistory: {
        successfulPayments: 80,
        failedPayments: 2,
        disputes: 0,
      },
      createdAt: new Date(Date.now() - 730 * 24 * 60 * 60 * 1000).toISOString(), // 2 years ago
    },
    transaction: {
      id: 203,
      amount: 89.99,
      currency: 'USD',
      status: 'COMPLETED',
      paymentMethod: 'amex_3456',
      customerId: 103,
      createdAt: new Date(Date.now() - 7 * 24 * 60 * 60 * 1000).toISOString(), // 7 days ago
      metadata: {
        shipped: false,
        orderDate: new Date(Date.now() - 7 * 24 * 60 * 60 * 1000).toISOString(),
      },
    },
  },

  // Scenario 5: Dispute with missing tracking - low confidence
  missingTracking: {
    issue: {
      id: 5,
      status: 'PENDING',
      priority: 'HIGH',
      issueType: 'DISPUTE',
      reason: 'ITEM_NOT_RECEIVED',
      customerId: 104,
      transactionId: 204,
      createdAt: new Date(Date.now() - 2 * 24 * 60 * 60 * 1000).toISOString(),
      updatedAt: new Date().toISOString(),
      autoRetryCount: 0,
    },
    customer: {
      id: 104,
      email: 'charlie@example.com',
      name: 'Charlie Brown',
      riskScore: 'LOW',
      lifetimeSpend: 3500.00,
      paymentHistory: {
        successfulPayments: 100,
        failedPayments: 5,
        disputes: 0,
      },
      createdAt: new Date(Date.now() - 1095 * 24 * 60 * 60 * 1000).toISOString(), // 3 years ago
    },
    transaction: {
      id: 204,
      amount: 450.00,
      currency: 'USD',
      status: 'COMPLETED',
      paymentMethod: 'visa_7890',
      customerId: 104,
      createdAt: new Date(Date.now() - 14 * 24 * 60 * 60 * 1000).toISOString(),
      metadata: {
        // Missing tracking information!
        shipped: true,
      },
    },
  },
};

/**
 * Run all test scenarios
 */
async function runTests() {
  console.log('Payment Resolution Agent - Test Suite');
  console.log('='.repeat(80));
  console.log('Running 5 test scenarios...\n');

  const scorer = new ConfidenceScorer();
  const analyzer = new PolicyAnalyzer();

  for (const [name, context] of Object.entries(mockContexts)) {
    console.log(`\n${'='.repeat(80)}`);
    console.log(`Test Scenario: ${name}`);
    console.log('='.repeat(80));

    // Display context
    console.log(`\nContext:`);
    console.log(`  Issue: ${context.issue.issueType} - ${context.issue.reason}`);
    console.log(`  Customer: ${context.customer.name} (${context.customer.riskScore} risk, $${context.customer.lifetimeSpend} lifetime)`);
    console.log(`  Transaction: $${context.transaction.amount} ${context.transaction.currency}`);

    // Analyze with policy analyzer
    const policyResult = await analyzer.analyzeIssue(context);
    console.log(`\nPolicy Analysis:`);
    console.log(`  Recommendation: ${policyResult.recommendation}`);
    console.log(`  Action: ${policyResult.action}`);
    console.log(`  Reasoning: ${policyResult.reasoning}`);

    // Calculate confidence
    const factors = scorer.generateConfidenceFactors(context);
    const confidence = scorer.calculateConfidence(context, factors);

    console.log(`\nConfidence Score: ${(confidence * 100).toFixed(1)}%`);
    console.log(`\nFactor Breakdown:`);
    console.log(`  Policy Match: ${(factors.policyMatch * 100).toFixed(1)}%`);
    console.log(`    → ${factors.policyMatchReason}`);
    console.log(`  Data Quality: ${(factors.dataCompleteness * 100).toFixed(1)}%`);
    console.log(`    → ${factors.dataQualityReason}`);
    console.log(`  Risk Level: ${(factors.riskLevel * 100).toFixed(1)}%`);
    console.log(`    → ${factors.riskReason}`);
    console.log(`  Customer Reliability: ${(factors.customerReliability * 100).toFixed(1)}%`);
    console.log(`    → ${factors.customerReason}`);
    console.log(`  Complexity: ${(factors.complexityScore * 100).toFixed(1)}%`);
    console.log(`    → ${factors.complexityReason}`);
    console.log(`  Precedent: ${(factors.precedentStrength * 100).toFixed(1)}%`);
    console.log(`    → ${factors.precedentReason}`);

    // Determine route
    let route: string;
    let icon: string;
    if (confidence >= 0.90) {
      route = 'AUTO_EXECUTE';
      icon = '✅';
    } else if (confidence >= 0.70) {
      route = 'FLAG_FOR_REVIEW';
      icon = '⚠️';
    } else {
      route = 'HUMAN_DECISION';
      icon = '👤';
    }

    console.log(`\n${icon} Route: ${route}`);
    console.log(`   ${route === 'AUTO_EXECUTE' ? 'Execute immediately (≥90%)' : 
                     route === 'FLAG_FOR_REVIEW' ? 'Execute with async review flag (70-89%)' :
                     'Queue for human decision (<70%)'}`);
  }

  console.log(`\n${'='.repeat(80)}`);
  console.log('All tests complete!');
  console.log('='.repeat(80));

  // Summary
  console.log('\n📊 Summary:');
  console.log('  • Test 1 (Insufficient Funds): Should auto-execute or flag');
  console.log('  • Test 2 (Missed Installment): Should flag for review');
  console.log('  • Test 3 (Fraud Claim): Should require human decision');
  console.log('  • Test 4 (Refund Request): Should auto-execute');
  console.log('  • Test 5 (Missing Tracking): Should require human decision');
  console.log('\nThese tests demonstrate the confidence scoring system in action.');
  console.log('The actual MCP integration would fetch real data instead of using mocks.');
}

// Run tests
runTests().catch(console.error);
