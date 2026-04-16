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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createAndRetrieveOrder() throws Exception {
        String payload = """
                {
                  "customerId": "cust123",
                  "items": [
                    {"productId": "prod1", "quantity": 2, "unitPrice": 50.00},
                    {"productId": "prod2", "quantity": 1, "unitPrice": 25.50}
                  ]
                }
                """;

        String response = mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value("cust123"))
                .andExpect(jsonPath("$.totalAmount").value(125.50))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.version").value(0))
                .andReturn().getResponse().getContentAsString();

        JsonNode jsonNode = objectMapper.readTree(response);
        String orderId = jsonNode.get("id").asText();

        mockMvc.perform(get("/api/v1/orders/" + orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId))
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    void listOrdersSupportsStatusAllAlias() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": "cust-a",
                                  "items": [{"productId":"p1","quantity":1,"unitPrice":10.00}]
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": "cust-b",
                                  "items": [{"productId":"p2","quantity":1,"unitPrice":20.00}]
                                }
                                """))
                .andExpect(status().isCreated());

        MvcResult allAliasResult = mockMvc.perform(get("/api/v1/orders")
                        .param("status", "ALL")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andReturn();

        MvcResult noStatusResult = mockMvc.perform(get("/api/v1/orders")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode allAliasJson = objectMapper.readTree(allAliasResult.getResponse().getContentAsString());
        JsonNode noStatusJson = objectMapper.readTree(noStatusResult.getResponse().getContentAsString());

        assertEquals(noStatusJson, allAliasJson, "status=ALL should behave exactly like omitting status");
    }

    @Test
    void internalJobsRequireAuth() throws Exception {
        mockMvc.perform(post("/internal/jobs/pending-to-processing"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/internal/jobs/pending-to-processing")
                        .with(httpBasic("admin", "admin123")))
                .andExpect(status().isOk());
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }
}
