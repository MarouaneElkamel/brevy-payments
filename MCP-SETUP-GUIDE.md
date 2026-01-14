# MCP Server Setup Guide

## Overview

Your Brevy Payments application now has an MCP (Model Context Protocol) server that allows Claude to interact with your payment system.

## Configuration

### Endpoint (Streamable HTTP)

The MCP server now uses **Streamable HTTP** with a single endpoint:

- **MCP Endpoint (POST/GET)**:

  ```
  http://localhost:8080/api/mcp
  ```

  - `POST` with `Accept: application/json, text/event-stream` sends JSON-RPC messages.
  - The server will respond with either `application/json` (simple replies) or `text/event-stream` (streaming responses and server-initiated notifications).
  - Optional `GET` with `Accept: text/event-stream` opens a receive-only stream for server-initiated messages.

### Authentication

- **None** - Both endpoints are publicly accessible
- Security rule: `/api/mcp/**` permits all access

## Claude Desktop Configuration

**File Location:**

- **macOS**: `~/Library/Application Support/Claude/claude_desktop_config.json`
- **Windows**: `%APPDATA%\Claude\claude_desktop_config.json`

**Configuration:**

```json
{
  "mcpServers": {
    "brevy-payments": {
      "url": "http://localhost:8080/api/mcp",
      "transport": "http"
    }
  }
}
```

## Available Tools

### Customer Tools (3)

1. **getCustomerById** - Get customer details by ID
2. **listCustomers** - List customers with pagination
3. **getCustomerStats** - Get customer statistics

### Transaction Tools (3)

1. **getTransactionById** - Get transaction details by ID
2. **listTransactions** - List transactions with pagination
3. **getTransactionStats** - Get transaction statistics

### Issue Tools (6)

1. **getIssueById** - Get issue details by ID with full context
2. **listIssues** - List issues with pagination
3. **updateIssue** - Update an existing issue (partial update with JSON)
4. **updateIssueAiRecommendation** - Update AI recommendation fields for an issue
5. **updateIssueStatus** - Update issue status
6. **resolveIssue** - Mark an issue as RESOLVED (convenience method)

### Decision Tools (5)

1. **getDecisionById** - Get decision details by ID
2. **listDecisions** - List decisions with pagination
3. **createDecision** - Create a new payment decision
4. **updateDecision** - Update an existing decision (partial update with JSON)
5. **recordDecisionAction** - Record a final decision action with reasoning

## Quick Start

### 1. Start Your Application

```bash
cd /Users/marouaneelkamel/Coding/brevy-payments
./mvnw spring-boot:run
```

### 2. Test the Endpoint

**Send a JSON-RPC request (POST):**

```bash
curl -X POST http://localhost:8080/api/mcp \
  -H "Content-Type: application/json" \
  -H "Accept: application/json, text/event-stream" \
  -d '{"jsonrpc":"2.0","method":"tools/list","id":1}'
```

Expected: `200 OK` with either JSON (`application/json`) or an SSE stream (`text/event-stream`) delivering the response.

**Listen for server-initiated messages (GET, optional):**

```bash
curl -N -H "Accept: text/event-stream" http://localhost:8080/api/mcp
```

Expected: `200 OK` with `Content-Type: text/event-stream` for server-pushed notifications/requests.

### 3. Configure Claude Desktop

1. Create or edit the config file at the location above
2. Add the JSON configuration
3. **Restart Claude Desktop completely**

### 4. Test with Claude

Ask Claude:

- "List customers from brevy payments"
- "Get customer statistics from brevy payments"
- "Show me recent transactions from brevy payments"
- "Show me all pending issues from brevy payments"
- "Update issue 123 to set the status to RESOLVED"
- "Create a decision to retry payment for issue 456"

## Troubleshooting

### 404 Not Found

- Ensure application is running on port 8080
- Check logs for "MCP Server" or Spring AI startup messages during boot
- Test MCP endpoint: `curl -X POST http://localhost:8080/api/mcp -H "Content-Type: application/json" -H "Accept: application/json, text/event-stream" -d '{"jsonrpc":"2.0","method":"tools/list","id":1}'`
- Verify `spring-ai-starter-mcp-server-streamable-http` dependency is in classpath
- Check if autoconfiguration is being excluded

### Tools Not Showing in Claude

1. Verify both endpoints are accessible (see curl commands above)
2. If using streaming responses, confirm the client sends `Accept: text/event-stream`
3. Restart Claude Desktop completely (quit and reopen)
4. Check Claude Desktop logs at `~/Library/Logs/Claude/`
5. Ensure config uses correct transport: `"transport": "sse"`

## Security Notes

⚠️ **WARNING**: The MCP endpoint is publicly accessible without authentication.

For production environments, consider:

- Adding authentication (see McpSecurityConfiguration example)
- Using **HTTPS** with valid certificates
- Restricting access by IP address
- **Monitoring access logs** for suspicious activity
- Running behind a firewall or VPN

## Files Created

- `src/main/java/com/brevy/payments/config/McpSecurityConfiguration.java` - Security config
- `src/main/java/com/brevy/payments/mcp/CustomerMcpTools.java` - Customer tools (read-only)
- `src/main/java/com/brevy/payments/mcp/TransactionMcpTools.java` - Transaction tools (read-only)
- `src/main/java/com/brevy/payments/mcp/IssueMcpTools.java` - Issue tools (read/write)
- `src/main/java/com/brevy/payments/mcp/DecisionMcpTools.java` - Decision tools (read/write)

## Dependencies Added

- `spring-ai-starter-mcp-server-streamable-http` - MCP server with Streamable HTTP transport
- Spring AI BOM version 1.0.0
- Spring Milestones and Snapshots repositories

## Tool Usage Examples

### Issue Management

**Get an issue:**

```
Ask Claude: "Get me issue 123 from brevy payments"
```

**List all issues:**

```
Ask Claude: "Show me all issues from brevy payments"
```

**Update issue status (creates status history):**

```
Ask Claude: "Update issue 123 in brevy payments to mark it as RESOLVED with note 'Payment confirmed'"
```

**Update AI recommendation:**

```
Ask Claude: "For issue 456 in brevy payments, set AI recommendation to HUMAN_REVIEW with 0.85 confidence and reasoning 'Complex case requiring manual review'"
```

**Update multiple fields:**

```
Ask Claude: "Update issue 789 in brevy payments with status PROCESSING, priority HIGH, and autoRetryCount 3"
```

**Resolve an issue:**

```
Ask Claude: "Resolve issue 123 in brevy payments with reason 'Customer payment processed successfully'"
```

### Decision Management

**Get a decision:**

```
Ask Claude: "Get me decision 100 from brevy payments"
```

**Create a new decision (linked to issue):**

```
Ask Claude: "Create a decision for issue 123 in brevy payments with AI source, action RETRY_PAYMENT, and reasoning 'Customer has good payment history'"
```

**Update a decision:**

```
Ask Claude: "Update decision 200 in brevy payments to set finalAction to REFUND and reasoning 'Customer complaint validated'"
```

**Record a decision action:**

```
Ask Claude: "For decision 300 in brevy payments, record a HUMAN decision to CANCEL_PLAN because 'Multiple failed payment attempts'"
```

### Field Values Reference

**Issue Status:**

- `PENDING` - Issue awaiting processing
- `PROCESSING` - Currently being processed
- `AUTO_RESOLVED` - Automatically resolved by system
- `HUMAN_REVIEW_REQUIRED` - Needs manual review
- `ESCALATED` - Escalated to higher level
- `RESOLVED` - Issue resolved

**Issue Priority:**

- `LOW` - Low priority
- `MEDIUM` - Medium priority
- `HIGH` - High priority
- `CRITICAL` - Critical priority

**AI Recommendation:**

- `AUTO_RESOLVE` - Automatically resolve
- `HUMAN_REVIEW` - Requires human review
- `ESCALATE` - Escalate to next level

**Decision Source:**

- `AI` - Decision made by AI
- `HUMAN` - Decision made by human

**Final Action:**

- `RETRY_PAYMENT` - Retry the payment
- `MODIFY_PLAN` - Modify the payment plan
- `REFUND` - Issue a refund
- `CANCEL_PLAN` - Cancel the plan
- `REJECT_DISPUTE` - Reject the dispute
- `NO_ACTION` - No action needed

That's it! Your MCP server is ready to use. 🚀
