package com.brevy.payments.mcp;

import com.brevy.payments.service.TransactionQueryService;
import com.brevy.payments.service.TransactionService;
import com.brevy.payments.service.criteria.TransactionCriteria;
import com.brevy.payments.service.dto.TransactionDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/**
 * MCP Tools for Transaction operations.
 */
@Component
public class TransactionMcpTools {

    private static final Logger log = LoggerFactory.getLogger(TransactionMcpTools.class);
    private final TransactionService transactionService;
    private final TransactionQueryService transactionQueryService;
    private final ObjectMapper objectMapper;

    public TransactionMcpTools(
        TransactionService transactionService,
        TransactionQueryService transactionQueryService,
        ObjectMapper objectMapper
    ) {
        this.transactionService = transactionService;
        this.transactionQueryService = transactionQueryService;
        this.objectMapper = objectMapper;
    }

    @Tool(description = "Get transaction by ID with full details including amount, status, payment method, and customer")
    public String getTransactionById(@ToolParam(description = "Transaction ID") Long transactionId) {
        log.debug("MCP: Getting transaction by ID: {}", transactionId);
        try {
            Optional<TransactionDTO> transaction = transactionService.findOne(transactionId);
            return transaction.isPresent()
                ? objectMapper.writeValueAsString(transaction.orElseThrow())
                : "{\"error\":\"Transaction not found\"}";
        } catch (JsonProcessingException e) {
            log.error("Error serializing transaction", e);
            return "{\"error\":\"Processing error\"}";
        }
    }

    @Tool(description = "List transactions with pagination")
    public String listTransactions(
        @ToolParam(description = "Page number (0-based)") Integer page,
        @ToolParam(description = "Page size") Integer size
    ) {
        log.debug("MCP: Listing transactions - page: {}, size: {}", page, size);
        try {
            int p = page != null ? page : 0;
            int s = size != null ? Math.min(size, 100) : 20;
            Page<TransactionDTO> transactions = transactionQueryService.findByCriteria(new TransactionCriteria(), PageRequest.of(p, s));
            return objectMapper.writeValueAsString(transactions);
        } catch (JsonProcessingException e) {
            log.error("Error serializing transactions", e);
            return "{\"error\":\"Processing error\"}";
        }
    }

    @Tool(description = "Get transaction statistics including total count, total amount, and success rate")
    public String getTransactionStats() {
        log.debug("MCP: Getting transaction statistics");
        try {
            Page<TransactionDTO> transactions = transactionQueryService.findByCriteria(new TransactionCriteria(), PageRequest.of(0, 10000));
            List<TransactionDTO> allTransactions = transactions.getContent();

            long total = allTransactions.size();
            double totalAmount = allTransactions
                .stream()
                .filter(t -> t.getAmount() != null)
                .mapToDouble(t -> t.getAmount().doubleValue())
                .sum();
            long successful = allTransactions
                .stream()
                .filter(t -> t.getStatus() != null && t.getStatus().toUpperCase().contains("SUCCESS"))
                .count();
            double successRate = total > 0 ? ((successful * 100.0) / total) : 0.0;

            return String.format(
                "{\"totalTransactions\":%d,\"totalAmount\":%.2f,\"successfulTransactions\":%d,\"successRate\":%.2f}",
                total,
                totalAmount,
                successful,
                successRate
            );
        } catch (Exception e) {
            log.error("Error calculating stats", e);
            return "{\"error\":\"Processing error\"}";
        }
    }
}
