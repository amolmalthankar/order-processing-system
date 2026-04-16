package com.assignment.orderprocessing;

import com.assignment.orderprocessing.dto.CreateOrderItemRequest;
import com.assignment.orderprocessing.dto.CreateOrderRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.rate-limit.enabled=true")
class OrderApiFinalCornerCaseTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private com.assignment.orderprocessing.config.RateLimitFilter filter;

    @Autowired
    private ObjectMapper objectMapper;

    @org.junit.jupiter.api.BeforeEach
    void setup() {
        filter.reset();
    }

    @Test
    void versionIncrementsOnStatusUpdate() throws Exception {
        // 1. Create
        String payload = objectMapper.writeValueAsString(new CreateOrderRequest("v-cust", List.of(new CreateOrderItemRequest("p1", 1, BigDecimal.TEN))));
        MvcResult res = mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(0))
                .andReturn();
        String id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();

        // 2. Update status
        mockMvc.perform(patch("/api/v1/orders/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PROCESSING\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1)); // Proves version tracking works
    }

    @Test
    void cannotCancelAlreadyCancelledOrder() throws Exception {
        String payload = objectMapper.writeValueAsString(new CreateOrderRequest("c-cust", List.of(new CreateOrderItemRequest("p1", 1, BigDecimal.TEN))));
        MvcResult res = mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andReturn();
        String id = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();

        // Cancel once
        mockMvc.perform(delete("/api/v1/orders/" + id)).andExpect(status().isOk());

        // Cancel again - should fail (409) because transition CANCELLED -> CANCELLED is invalid
        mockMvc.perform(delete("/api/v1/orders/" + id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    @Test
    void rateLimitExceeded_containsRetryAfterHeader() throws Exception {
        // The limit is 100, but we want to hit it fast. 
        // We'll use a unique path or just hit a simple path 101 times.
        for (int i = 0; i < 100; i++) {
            mockMvc.perform(get("/actuator/health"));
        }

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "60"))
                .andExpect(jsonPath("$.code").value("RATE_LIMIT_EXCEEDED"));
    }
}
