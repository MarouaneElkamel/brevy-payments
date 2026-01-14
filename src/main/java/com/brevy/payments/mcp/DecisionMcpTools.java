package com.brevy.payments.mcp;

import com.brevy.payments.service.DecisionService;
import com.brevy.payments.service.dto.DecisionDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/**
 * MCP Tools for Decision operations.
 */
@Component
public class DecisionMcpTools {

    private static final Logger log = LoggerFactory.getLogger(DecisionMcpTools.class);
    private final DecisionService decisionService;
    private final ObjectMapper objectMapper;

    public DecisionMcpTools(DecisionService decisionService, ObjectMapper objectMapper) {
        this.decisionService = decisionService;
        this.objectMapper = objectMapper;
    }

    @Tool(description = "Get payment decision by ID")
    public String getDecisionById(@ToolParam(description = "Decision ID") Long decisionId) {
        log.debug("MCP: Getting decision by ID: {}", decisionId);
        try {
            Optional<DecisionDTO> decision = decisionService.findOne(decisionId);
            return decision.isPresent() ? objectMapper.writeValueAsString(decision.get()) : "{\"error\":\"Decision not found\"}";
        } catch (JsonProcessingException e) {
            log.error("Error serializing decision", e);
            return "{\"error\":\"Processing error\"}";
        }
    }

    @Tool(description = "List payment decisions with pagination")
    public String listDecisions(
        @ToolParam(description = "Page number (0-based)") Integer page,
        @ToolParam(description = "Page size") Integer size
    ) {
        log.debug("MCP: Listing decisions - page: {}, size: {}", page, size);
        try {
            int p = page != null ? page : 0;
            int s = size != null ? Math.min(size, 100) : 20;
            Page<DecisionDTO> decisions = decisionService.findAll(PageRequest.of(p, s));
            return objectMapper.writeValueAsString(decisions);
        } catch (JsonProcessingException e) {
            log.error("Error serializing decisions", e);
            return "{\"error\":\"Processing error\"}";
        }
    }
}
