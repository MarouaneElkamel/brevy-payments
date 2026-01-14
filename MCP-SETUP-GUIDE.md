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

### Decision Tools (2)

1. **getDecisionById** - Get decision details by ID
2. **listDecisions** - List decisions with pagination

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
- `src/main/java/com/brevy/payments/mcp/CustomerMcpTools.java` - Customer tools
- `src/main/java/com/brevy/payments/mcp/TransactionMcpTools.java` - Transaction tools
- `src/main/java/com/brevy/payments/mcp/DecisionMcpTools.java` - Decision tools

## Dependencies Added

- `spring-ai-starter-mcp-server-streamable-http` - MCP server with Streamable HTTP transport
- Spring AI BOM version 1.0.0
- Spring Milestones and Snapshots repositories

That's it! Your MCP server is ready to use. 🚀
