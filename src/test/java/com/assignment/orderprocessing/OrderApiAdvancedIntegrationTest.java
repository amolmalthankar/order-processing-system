package com.assignment.orderprocessing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderApiAdvancedIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void idempotencyHeader_preventsDuplicateOrders() throws Exception {
        String payload = """
                {
                  "customerId":"cust-idem",
                  "items":[{"productId":"p1","quantity":1,"unitPrice":50.00}]
                }
                """;
        String key = "unique-key-123";

        // First call
        MvcResult result1 = mockMvc.perform(post("/api/v1/orders")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();

        String id1 = objectMapper.readTree(result1.getResponse().getContentAsString()).get("id").asText();

        // Second call with same key
        MvcResult result2 = mockMvc.perform(post("/api/v1/orders")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated()) // Should return same status as first
                .andReturn();

        String id2 = objectMapper.readTree(result2.getResponse().getContentAsString()).get("id").asText();

        assertEquals(id1, id2, "Should return identical Order ID for same idempotency key");
    }

    @Test
    void correlationId_isReturnedInHeader() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Correlation-ID"));
        
        String customId = "my-custom-id";
        mockMvc.perform(get("/").header("X-Correlation-ID", customId))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Correlation-ID", customId));
    }

    @Test
    void paginationAndFiltering_worksCorrectly() throws Exception {
        // Create 3 orders
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/v1/orders")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"customerId\":\"c" + i + "\",\"items\":[{\"productId\":\"p1\",\"quantity\":1,\"unitPrice\":10}]}"));
        }

        // Test limit=2
        MvcResult result = mockMvc.perform(get("/api/v1/orders").param("limit", "2"))
                .andExpect(status().isOk())
                .andReturn();
        
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(2, node.size());
    }

    @Test
    void invalidOrderCancel_failsWithConflict() throws Exception {
        // Create order
        MvcResult res = mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"c1\",\"items\":[{\"productId\":\"p1\",\"quantity\":1,\"unitPrice\":10}]}"))
                .andReturn();
        String id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();

        // Move to PROCESSING via internal job
        mockMvc.perform(post("/internal/jobs/pending-to-processing")
                        .with(httpBasic("admin", "admin123")));

        // Try to cancel (DELETE) - should fail because it's no longer PENDING
        mockMvc.perform(delete("/api/v1/orders/" + id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }
    
    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder delete(String url) {
        return org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(url);
    }
}
