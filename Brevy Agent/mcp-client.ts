/**
 * Brevy MCP Client
 * 
 * Handles all interactions with the Brevy MCP server
 * Falls back to mock data for testing when MCP is not available
 */

import Anthropic from '@anthropic-ai/sdk';
import {
  Issue,
  Customer,
  Transaction,
  Decision,
  IssueContext,
} from './types';

export class BrevyMCPClient {
  private anthropic: Anthropic;
  private useMockData: boolean;
  private mcpServerUrl: string;
  private sessionId: string | null = null;

  constructor(apiKey?: string, useMockData: boolean = false, mcpServerUrl?: string) {
    this.anthropic = new Anthropic({
      apiKey: apiKey || process.env.ANTHROPIC_API_KEY,
    });
    this.useMockData = useMockData;
    this.mcpServerUrl = mcpServerUrl || process.env.MCP_SERVER_URL || 'https://051c5ce2ced6.ngrok-free.app/api/mcp';
  }

  /**
   * Initialize MCP session
   */
  private async initializeSession(): Promise<void> {
    if (this.sessionId) {
      return; // Already initialized
    }

    try {
      const response = await fetch(this.mcpServerUrl, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Accept': 'text/event-stream, application/json',
        },
        body: JSON.stringify({
          jsonrpc: '2.0',
          method: 'initialize',
          params: {
            protocolVersion: '2024-11-05',
            capabilities: {},
          },
          id: 1,
        }),
      });

      const sessionId = response.headers.get('mcp-session-id');
      if (!sessionId) {
        throw new Error('No session ID received from MCP server');
      }

      this.sessionId = sessionId;
      console.log(`[MCP] Initialized session: ${this.sessionId}`);
    } catch (error: any) {
      console.error(`[MCP] Failed to initialize session:`, error.message);
      throw error;
    }
  }

  /**
   * Make a direct HTTP call to the MCP server
   */
  private async callMCPTool(toolName: string, params: any): Promise<any> {
    try {
      // Initialize session if not already done
      if (!this.sessionId) {
        await this.initializeSession();
      }

      const requestBody = {
        jsonrpc: '2.0',
        method: 'tools/call',
        params: {
          name: toolName,
          arguments: params,
        },
        id: Date.now(),
      };

      console.log(`[MCP] Calling ${toolName} with params:`, JSON.stringify(params, null, 2));

      const response = await fetch(this.mcpServerUrl, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Accept': 'text/event-stream, application/json',
          'mcp-session-id': this.sessionId!,
        },
        body: JSON.stringify(requestBody),
      });

      const responseText = await response.text();
      console.log(`[MCP] Response status: ${response.status}`);

      if (!response.ok) {
        throw new Error(`MCP server returned ${response.status}: ${response.statusText}`);
      }

      // Parse SSE format: extract JSON from "data:" line
      const dataMatch = responseText.match(/data:(.*)/);
      if (!dataMatch) {
        throw new Error(`Invalid SSE response format: ${responseText}`);
      }

      const data = JSON.parse(dataMatch[1]) as any;
      
      if (data.error) {
        throw new Error(`MCP error: ${data.error.message}`);
      }

      // Check if the result has content array (MCP tool response format)
      if (data.result && data.result.content && Array.isArray(data.result.content)) {
        const content = data.result.content[0];
        if (content && content.type === 'text') {
          // Parse the text content as JSON
          try {
            const parsedData = JSON.parse(content.text);
            console.log(`[MCP] ${toolName} returned:`, typeof parsedData === 'object' ? JSON.stringify(parsedData, null, 2).substring(0, 500) : parsedData);
            return parsedData;
          } catch (e) {
            // If not JSON, return the text as is
            console.log(`[MCP] ${toolName} returned text:`, content.text);
            return content.text;
          }
        }
      }

      console.log(`[MCP] ${toolName} result:`, JSON.stringify(data.result, null, 2));
      return data.result;
    } catch (error: any) {
      console.error(`[MCP] Error calling ${toolName}:`, error.message);
      throw error;
    }
  }

  /**
   * Gather complete context for an issue
   */
  async gatherIssueContext(issueId: number): Promise<IssueContext> {
    console.log(`[MCP] Gathering context for issue ${issueId}...`);

    // Get issue details (includes nested customer and transaction)
    const issueData = await this.getIssueById(issueId) as any;
    if (!issueData) {
      throw new Error(`Issue ${issueId} not found`);
    }

    // Extract and map the issue data to our format
    const issue: Issue = {
      id: issueData.id,
      status: this.mapStatus(issueData.status),
      priority: this.mapPriority(issueData.priority),
      issueType: issueData.type || 'UNKNOWN',
      reason: issueData.errorCode || issueData.reason || '',
      customerId: issueData.customer?.id || 0,
      transactionId: issueData.transaction?.id || 0,
      createdAt: issueData.createdAt,
      updatedAt: issueData.updatedAt,
      aiRecommendation: issueData.aiRecommendation,
      aiConfidence: issueData.aiConfidence,
      aiReasoning: issueData.aiReasoning,
      autoRetryCount: issueData.autoRetryCount || 0,
    };

    // Extract customer data (with fallbacks to mock if not present)
    const customerId = issueData.customer?.id || (100 + (issueId % 3));
    const customer: Customer = issueData.customer && issueData.customer.email ? {
      id: issueData.customer.id,
      email: issueData.customer.email,
      name: issueData.customer.name,
      riskScore: issueData.customer.riskScore || 'LOW',
      lifetimeSpend: issueData.customer.lifetimeSpend || 0,
      paymentHistory: {
        successfulPayments: issueData.customer.successfulPayments || 0,
        failedPayments: issueData.customer.failedPayments || 0,
        disputes: issueData.customer.disputesFiled || 0,
      },
      createdAt: issueData.customer.accountCreated || new Date().toISOString(),
    } : this.getMockCustomer(customerId);

    // Extract transaction data (with fallbacks to mock if not present)
    const transaction: Transaction = issueData.transaction && issueData.transaction.amount ? {
      id: issueData.transaction.id,
      amount: issueData.transaction.amount,
      currency: 'USD',
      status: this.mapTransactionStatus(issueData.transaction.status),
      paymentMethod: issueData.transaction.paymentMethod || 'unknown',
      customerId: customerId,
      createdAt: issueData.transaction.createdAt || issueData.createdAt,
      failureReason: issueData.transaction.failureReason || issueData.errorCode,
      metadata: issueData.transaction.metadata,
    } : {
      id: issueData.transaction?.id || (200 + (issueId % 3)),
      amount: issueData.amount || 0,
      currency: 'USD',
      status: 'FAILED',
      paymentMethod: 'unknown',
      customerId: customerId,
      createdAt: issueData.createdAt,
      failureReason: issueData.errorCode || issueData.reason || '',
    };

    console.log(`[MCP] Context gathered: Issue #${issue.id}, Customer #${customer.id}, Transaction #${transaction.id}`);

    return {
      issue,
      customer,
      transaction,
    };
  }

  /**
   * Map MCP status to our Issue status
   */
  private mapStatus(status: string): Issue['status'] {
    const statusMap: Record<string, Issue['status']> = {
      'PENDING': 'PENDING',
      'PROCESSING': 'PROCESSING',
      'AUTO_RESOLVED': 'AUTO_RESOLVED',
      'HUMAN_REVIEW_REQUIRED': 'HUMAN_REVIEW_REQUIRED',
      'ESCALATED': 'ESCALATED',
      'RESOLVED': 'RESOLVED',
    };
    return statusMap[status] || 'PENDING';
  }

  /**
   * Map MCP priority to our Issue priority
   */
  private mapPriority(priority: string): Issue['priority'] {
    const priorityMap: Record<string, Issue['priority']> = {
      'LOW': 'LOW',
      'MEDIUM': 'MEDIUM',
      'HIGH': 'HIGH',
      'CRITICAL': 'CRITICAL',
    };
    return priorityMap[priority] || 'MEDIUM';
  }

  /**
   * Map MCP transaction status to our Transaction status
   */
  private mapTransactionStatus(status: string): Transaction['status'] {
    const statusMap: Record<string, Transaction['status']> = {
      'PENDING': 'PENDING',
      'COMPLETED': 'COMPLETED',
      'FAILED': 'FAILED',
      'REFUNDED': 'REFUNDED',
      'DISPUTED': 'DISPUTED',
    };
    return statusMap[status] || 'FAILED';
  }

  /**
   * Get issue by ID using MCP (or mock data for testing)
   */
  async getIssueById(issueId: number): Promise<Issue | null> {
    if (this.useMockData) {
      console.log(`[MCP] Using mock data for issue ${issueId}`);
      return this.getMockIssue(issueId);
    }

    try {
      const result = await this.callMCPTool('getIssueById', { issueId });
      return result as Issue;
    } catch (error: any) {
      console.log(`[MCP] MCP call failed, falling back to mock data:`, error.message);
      return this.getMockIssue(issueId);
    }
  }

  /**
   * Get customer by ID using MCP (or mock data for testing)
   */
  async getCustomerById(customerId: number): Promise<Customer | null> {
    if (this.useMockData) {
      console.log(`[MCP] Using mock data for customer ${customerId}`);
      return this.getMockCustomer(customerId);
    }

    try {
      const result = await this.callMCPTool('getCustomerById', { customerId });
      return result as Customer;
    } catch (error: any) {
      console.log(`[MCP] MCP call failed, falling back to mock data:`, error.message);
      return this.getMockCustomer(customerId);
    }
  }

  /**
   * Get transaction by ID using MCP (or mock data for testing)
   */
  async getTransactionById(transactionId: number): Promise<Transaction | null> {
    if (this.useMockData) {
      console.log(`[MCP] Using mock data for transaction ${transactionId}`);
      return this.getMockTransaction(transactionId);
    }

    try {
      const result = await this.callMCPTool('getTransactionById', { transactionId });
      return result as Transaction;
    } catch (error: any) {
      console.log(`[MCP] MCP call failed, falling back to mock data:`, error.message);
      return this.getMockTransaction(transactionId);
    }
  }

  /**
   * Update issue AI recommendation
   */
  async updateIssueAiRecommendation(
    issueId: number,
    recommendation: 'AUTO_RESOLVE' | 'HUMAN_REVIEW' | 'ESCALATE',
    confidence: number,
    reasoning: string
  ): Promise<void> {
    console.log(`[MCP] Updating issue ${issueId} AI recommendation: ${recommendation} (${(confidence * 100).toFixed(1)}% confidence)`);

    if (this.useMockData) {
      console.log(`[MCP] Mock mode: Would update issue ${issueId} recommendation`);
      return;
    }

    try {
      // MCP server expects: aiRecommendation, aiConfidence, aiReasoning (not recommendation, confidence, reasoning)
      await this.callMCPTool('updateIssueAiRecommendation', {
        issueId,
        aiRecommendation: recommendation,
        aiConfidence: confidence,
        aiReasoning: reasoning,
      });
    } catch (error: any) {
      console.log(`[MCP] Failed to update AI recommendation:`, error.message);
    }
  }

  /**
   * Update issue status
   */
  async updateIssueStatus(
    issueId: number,
    status: Issue['status'],
    note?: string
  ): Promise<void> {
    console.log(`[MCP] Updating issue ${issueId} status to ${status}`);

    if (this.useMockData) {
      console.log(`[MCP] Mock mode: Would update issue ${issueId} status to ${status}`);
      return;
    }

    try {
      await this.callMCPTool('updateIssueStatus', {
        issueId,
        status,
        note,
      });
    } catch (error: any) {
      console.log(`[MCP] Failed to update issue status:`, error.message);
    }
  }

  /**
   * Create a decision and link to issue
   */
  async createDecision(
    issueId: number,
    decisionSource: 'AI' | 'HUMAN',
    finalAction: Decision['finalAction'],
    reasoning: string,
    isHumanOverride: boolean,
    originalRecommendation?: 'AUTO_RESOLVE' | 'HUMAN_REVIEW' | 'ESCALATE',
    confidence?: number
  ): Promise<void> {
    console.log(`[MCP] Creating decision for issue ${issueId}: ${finalAction} (${decisionSource})`);

    if (this.useMockData) {
      console.log(`[MCP] Mock mode: Would create decision for issue ${issueId}`);
      return;
    }

    try {
      await this.callMCPTool('createDecision', {
        issueId,
        decisionSource,
        finalAction,
        reasoning,
        isHumanOverride,
        originalRecommendation,
        confidence,
      });
    } catch (error: any) {
      console.log(`[MCP] Failed to create decision:`, error.message);
    }
  }

  /**
   * Resolve an issue
   */
  async resolveIssue(issueId: number, reason: string): Promise<void> {
    console.log(`[MCP] Resolving issue ${issueId}`);

    if (this.useMockData) {
      console.log(`[MCP] Mock mode: Would resolve issue ${issueId}`);
      return;
    }

    try {
      await this.callMCPTool('resolveIssue', {
        issueId,
        reason,
      });
    } catch (error: any) {
      console.log(`[MCP] Failed to resolve issue:`, error.message);
    }
  }

  /**
   * Parse tool result from Claude response
   */
  private parseToolResult(response: Anthropic.Messages.Message, entityType: string): any {
    // Find tool_use blocks (which contain the tool result in input)
    const toolUse = response.content.find(
      (block): block is Anthropic.Messages.ToolUseBlock => 
        block.type === 'tool_use'
    );

    if (!toolUse) {
      return null;
    }

    // The tool result is in the input field
    return toolUse.input;
  }

  /**
   * Generate mock issue data for testing
   */
  private getMockIssue(issueId: number): Issue {
    const scenarios = [
      {
        // Scenario 1: Insufficient funds - auto-retry
        issueType: 'DECLINED_PAYMENT',
        reason: 'INSUFFICIENT_FUNDS',
        priority: 'MEDIUM' as const,
        autoRetryCount: 1,
        customerId: 100,
        transactionId: 200,
      },
      {
        // Scenario 2: Missed installment
        issueType: 'MISSED_INSTALLMENT',
        reason: 'PAYMENT_OVERDUE',
        priority: 'MEDIUM' as const,
        autoRetryCount: 0,
        customerId: 101,
        transactionId: 201,
      },
      {
        // Scenario 3: Fraud claim - escalate
        issueType: 'DISPUTE',
        reason: 'FRAUD_CLAIM',
        priority: 'CRITICAL' as const,
        autoRetryCount: 0,
        customerId: 102,
        transactionId: 202,
      },
    ];

    const scenario = scenarios[(issueId - 1) % scenarios.length];

    return {
      id: issueId,
      status: 'PENDING',
      priority: scenario.priority,
      issueType: scenario.issueType,
      reason: scenario.reason,
      customerId: scenario.customerId,
      transactionId: scenario.transactionId,
      createdAt: new Date(Date.now() - 2 * 24 * 60 * 60 * 1000).toISOString(),
      updatedAt: new Date().toISOString(),
      autoRetryCount: scenario.autoRetryCount,
    };
  }

  /**
   * Generate mock customer data for testing
   */
  private getMockCustomer(customerId: number): Customer {
    const customers = [
      {
        email: 'john@example.com',
        name: 'John Doe',
        riskScore: 'LOW' as const,
        lifetimeSpend: 1250.00,
        paymentHistory: {
          successfulPayments: 45,
          failedPayments: 3,
          disputes: 0,
        },
      },
      {
        email: 'jane@example.com',
        name: 'Jane Smith',
        riskScore: 'MEDIUM' as const,
        lifetimeSpend: 800.00,
        paymentHistory: {
          successfulPayments: 20,
          failedPayments: 6,
          disputes: 1,
        },
      },
      {
        email: 'suspicious@example.com',
        name: 'Suspicious User',
        riskScore: 'HIGH' as const,
        lifetimeSpend: 5000.00,
        paymentHistory: {
          successfulPayments: 5,
          failedPayments: 8,
          disputes: 4,
        },
      },
    ];

    // Ensure customerId is valid and calculate index safely
    const safeCustomerId = customerId || 100;
    const index = Math.abs((safeCustomerId - 100)) % customers.length;
    const customer = customers[index];

    return {
      id: customerId,
      email: customer.email,
      name: customer.name,
      riskScore: customer.riskScore,
      lifetimeSpend: customer.lifetimeSpend,
      paymentHistory: customer.paymentHistory,
      createdAt: new Date(Date.now() - 365 * 24 * 60 * 60 * 1000).toISOString(),
    };
  }

  /**
   * Generate mock transaction data for testing
   */
  private getMockTransaction(transactionId: number): Transaction {
    const transactions = [
      {
        amount: 49.99,
        status: 'FAILED' as const,
        paymentMethod: 'visa_1234',
        failureReason: 'INSUFFICIENT_FUNDS',
        customerId: 100,
      },
      {
        amount: 150.00,
        status: 'FAILED' as const,
        paymentMethod: 'mastercard_5678',
        failureReason: 'DECLINED',
        customerId: 101,
        metadata: {
          isInstallment: true,
          installmentNumber: 3,
          totalInstallments: 6,
        },
      },
      {
        amount: 1200.00,
        status: 'DISPUTED' as const,
        paymentMethod: 'amex_9012',
        failureReason: 'FRAUD_CLAIM',
        customerId: 102,
      },
    ];

    const transaction = transactions[(transactionId - 200) % transactions.length];

    return {
      id: transactionId,
      amount: transaction.amount,
      currency: 'USD',
      status: transaction.status,
      paymentMethod: transaction.paymentMethod,
      customerId: transaction.customerId,
      createdAt: new Date(Date.now() - 2 * 24 * 60 * 60 * 1000).toISOString(),
      failureReason: transaction.failureReason,
      metadata: transaction.metadata,
    };
  }
}
