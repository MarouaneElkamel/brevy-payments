package com.brevy.payments.mcp;

import com.brevy.payments.service.CustomerQueryService;
import com.brevy.payments.service.CustomerService;
import com.brevy.payments.service.criteria.CustomerCriteria;
import com.brevy.payments.service.dto.CustomerDTO;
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
 * MCP Tools for Customer operations.
 */
@Component
public class CustomerMcpTools {

    private static final Logger log = LoggerFactory.getLogger(CustomerMcpTools.class);
    private final CustomerService customerService;
    private final CustomerQueryService customerQueryService;
    private final ObjectMapper objectMapper;

    public CustomerMcpTools(CustomerService customerService, CustomerQueryService customerQueryService, ObjectMapper objectMapper) {
        this.customerService = customerService;
        this.customerQueryService = customerQueryService;
        this.objectMapper = objectMapper;
    }

    @Tool(description = "Get customer by ID with full details including lifetime spend, payment history, and risk score")
    public String getCustomerById(@ToolParam(description = "Customer ID") Long customerId) {
        log.debug("MCP: Getting customer by ID: {}", customerId);
        try {
            Optional<CustomerDTO> customer = customerService.findOne(customerId);
            return customer.isPresent() ? objectMapper.writeValueAsString(customer.orElseThrow()) : "{\"error\":\"Customer not found\"}";
        } catch (JsonProcessingException e) {
            log.error("Error serializing customer", e);
            return "{\"error\":\"Processing error\"}";
        }
    }

    @Tool(description = "List customers with pagination")
    public String listCustomers(
        @ToolParam(description = "Page number (0-based)") Integer page,
        @ToolParam(description = "Page size") Integer size
    ) {
        log.debug("MCP: Listing customers - page: {}, size: {}", page, size);
        try {
            int p = page != null ? page : 0;
            int s = size != null ? Math.min(size, 100) : 20;
            Page<CustomerDTO> customers = customerQueryService.findByCriteria(new CustomerCriteria(), PageRequest.of(p, s));
            return objectMapper.writeValueAsString(customers);
        } catch (JsonProcessingException e) {
            log.error("Error serializing customers", e);
            return "{\"error\":\"Processing error\"}";
        }
    }

    @Tool(description = "Get customer statistics including total count, high-risk customers, and lifetime spend")
    public String getCustomerStats() {
        log.debug("MCP: Getting customer statistics");
        try {
            Page<CustomerDTO> customers = customerQueryService.findByCriteria(new CustomerCriteria(), PageRequest.of(0, 10000));
            List<CustomerDTO> allCustomers = customers.getContent();

            long total = allCustomers.size();
            long highRisk = allCustomers
                .stream()
                .filter(
                    c -> c.getRiskScore() != null && (c.getRiskScore().name().equals("HIGH") || c.getRiskScore().name().equals("VERY_HIGH"))
                )
                .count();
            double totalSpend = allCustomers
                .stream()
                .filter(c -> c.getLifetimeSpend() != null)
                .mapToDouble(c -> c.getLifetimeSpend().doubleValue())
                .sum();

            return String.format(
                "{\"totalCustomers\":%d,\"highRiskCustomers\":%d,\"totalLifetimeSpend\":%.2f}",
                total,
                highRisk,
                totalSpend
            );
        } catch (Exception e) {
            log.error("Error calculating stats", e);
            return "{\"error\":\"Processing error\"}";
        }
    }
}
