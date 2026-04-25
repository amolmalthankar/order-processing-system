package com.assignment.orderprocessing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full order lifecycle E2E test.
 *
 * Covers the complete happy-path flow:
 *   PENDING → PROCESSING → SHIPPED → DELIVERED
 * and the cancel path:
 *   PENDING → CANCELLED
 *
 * Each test is self-contained (creates its own order) so tests can run in any order.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.DisplayName.class)
class OrderLifecycleE2ETest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String CREATE_PAYLOAD = """
            {
              "customerId": "e2e-customer",
              "items": [
                {"productId": "SKU-A", "quantity": 2, "unitPrice": 100.00},
                {"productId": "SKU-B", "quantity": 1, "unitPrice": 49.99}
              ]
            }
            """;

    // ── Happy path: full delivery lifecycle ─────────────────────────────────

    @Test
    void fullLifecycle_pendingToDelivered() throws Exception {
        String id = createOrder();

        // 1. Starts PENDING
        assertStatus(id, "PENDING");

        // 2. PENDING → PROCESSING
        patchStatus(id, "PROCESSING");
        assertStatus(id, "PROCESSING");

        // 3. PROCESSING → SHIPPED
        patchStatus(id, "SHIPPED");
        assertStatus(id, "SHIPPED");

        // 4. SHIPPED → DELIVERED
        patchStatus(id, "DELIVERED");
        assertStatus(id, "DELIVERED");
    }

    @Test
    void cancelPath_pendingToCancelled() throws Exception {
        String id = createOrder();

        assertStatus(id, "PENDING");

        mockMvc.perform(delete("/api/v1/orders/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertStatus(id, "CANCELLED");
    }

    @Test
    void versionIncrementsAtEachTransition() throws Exception {
        String id = createOrder();

        // version = 0 at creation
        assertVersion(id, 0);

        patchStatus(id, "PROCESSING");
        assertVersion(id, 1);

        patchStatus(id, "SHIPPED");
        assertVersion(id, 2);

        patchStatus(id, "DELIVERED");
        assertVersion(id, 3);
    }

    @Test
    void schedulerTrigger_movesPendingToProcessing() throws Exception {
        String id = createOrder();
        assertStatus(id, "PENDING");

        // Trigger the scheduler manually
        mockMvc.perform(post("/internal/jobs/pending-to-processing")
                        .with(httpBasic("admin", "admin123")))
                .andExpect(status().isOk());

        // Order should now be PROCESSING
        assertStatus(id, "PROCESSING");
    }

    // ── Invalid transitions ──────────────────────────────────────────────────

    @Test
    void invalidTransition_pendingToShipped_returns409() throws Exception {
        String id = createOrder();
        mockMvc.perform(patch("/api/v1/orders/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHIPPED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    @Test
    void invalidTransition_pendingToDelivered_returns409() throws Exception {
        String id = createOrder();
        mockMvc.perform(patch("/api/v1/orders/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    @Test
    void invalidTransition_processingToPending_returns409() throws Exception {
        String id = createOrder();
        patchStatus(id, "PROCESSING");

        mockMvc.perform(patch("/api/v1/orders/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PENDING\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    @Test
    void invalidTransition_shippedToProcessing_returns409() throws Exception {
        String id = createOrder();
        patchStatus(id, "PROCESSING");
        patchStatus(id, "SHIPPED");

        mockMvc.perform(patch("/api/v1/orders/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PROCESSING\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    @Test
    void invalidTransition_deliveredIsTerminal_returns409() throws Exception {
        String id = createOrder();
        patchStatus(id, "PROCESSING");
        patchStatus(id, "SHIPPED");
        patchStatus(id, "DELIVERED");

        // Attempt any transition from terminal state
        mockMvc.perform(patch("/api/v1/orders/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHIPPED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    @Test
    void invalidTransition_cancelledIsTerminal_returns409() throws Exception {
        String id = createOrder();
        mockMvc.perform(delete("/api/v1/orders/" + id)).andExpect(status().isOk());

        // Try to re-cancel
        mockMvc.perform(delete("/api/v1/orders/" + id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));

        // Try to move forward
        mockMvc.perform(patch("/api/v1/orders/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PROCESSING\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    @Test
    void cancelNonPendingOrder_returns409() throws Exception {
        String id = createOrder();
        patchStatus(id, "PROCESSING");

        mockMvc.perform(delete("/api/v1/orders/" + id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    // ── 404 cases ────────────────────────────────────────────────────────────

    @Test
    void getOrder_nonExistentId_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/orders/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void patchStatus_nonExistentId_returns404() throws Exception {
        mockMvc.perform(patch("/api/v1/orders/00000000-0000-0000-0000-000000000000/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PROCESSING\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void cancelOrder_nonExistentId_returns404() throws Exception {
        mockMvc.perform(delete("/api/v1/orders/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    // ── limit boundary at API level ──────────────────────────────────────────

    @Test
    void listOrders_limitZero_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/orders").param("limit", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void listOrders_limitOneHundredOne_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/orders").param("limit", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void listOrders_limitOneHundred_returns200() throws Exception {
        mockMvc.perform(get("/api/v1/orders").param("limit", "100"))
                .andExpect(status().isOk());
    }

    @Test
    void listOrders_limitOne_returns200WithOneResult() throws Exception {
        // Ensure at least one order exists
        createOrder();

        MvcResult result = mockMvc.perform(get("/api/v1/orders").param("limit", "1"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        org.junit.jupiter.api.Assertions.assertTrue(node.isArray());
        org.junit.jupiter.api.Assertions.assertTrue(node.size() <= 1);
    }

    // ── filter by each status ─────────────────────────────────────────────────

    @Test
    void filterByStatus_pending_returnsOnlyPending() throws Exception {
        createOrder(); // starts as PENDING

        MvcResult result = mockMvc.perform(get("/api/v1/orders").param("status", "PENDING"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode orders = objectMapper.readTree(result.getResponse().getContentAsString());
        org.junit.jupiter.api.Assertions.assertTrue(orders.isArray());
        for (JsonNode order : orders) {
            org.junit.jupiter.api.Assertions.assertEquals("PENDING", order.get("status").asText());
        }
    }

    @Test
    void filterByStatus_processing_returnsOnlyProcessing() throws Exception {
        String id = createOrder();
        patchStatus(id, "PROCESSING");

        MvcResult result = mockMvc.perform(get("/api/v1/orders").param("status", "PROCESSING"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode orders = objectMapper.readTree(result.getResponse().getContentAsString());
        for (JsonNode order : orders) {
            org.junit.jupiter.api.Assertions.assertEquals("PROCESSING", order.get("status").asText());
        }
    }

    @Test
    void filterByStatus_cancelled_returnsOnlyCancelled() throws Exception {
        String id = createOrder();
        mockMvc.perform(delete("/api/v1/orders/" + id)).andExpect(status().isOk());

        MvcResult result = mockMvc.perform(get("/api/v1/orders").param("status", "CANCELLED"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode orders = objectMapper.readTree(result.getResponse().getContentAsString());
        for (JsonNode order : orders) {
            org.junit.jupiter.api.Assertions.assertEquals("CANCELLED", order.get("status").asText());
        }
    }

    @Test
    void filterByStatus_delivered_returnsOnlyDelivered() throws Exception {
        String id = createOrder();
        patchStatus(id, "PROCESSING");
        patchStatus(id, "SHIPPED");
        patchStatus(id, "DELIVERED");

        MvcResult result = mockMvc.perform(get("/api/v1/orders").param("status", "DELIVERED"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode orders = objectMapper.readTree(result.getResponse().getContentAsString());
        for (JsonNode order : orders) {
            org.junit.jupiter.api.Assertions.assertEquals("DELIVERED", order.get("status").asText());
        }
    }

    @Test
    void filterByStatus_invalidValue_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/orders").param("status", "UNKNOWN_STATUS"))
                .andExpect(status().isBadRequest());
    }

    // ── bean validation at API level ──────────────────────────────────────────

    @Test
    void createOrder_blankCustomerId_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"\",\"items\":[{\"productId\":\"p1\",\"quantity\":1,\"unitPrice\":10.00}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createOrder_emptyItemsList_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"cust1\",\"items\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createOrder_zeroQuantity_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"cust1\",\"items\":[{\"productId\":\"p1\",\"quantity\":0,\"unitPrice\":10.00}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createOrder_negativePrice_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\":\"cust1\",\"items\":[{\"productId\":\"p1\",\"quantity\":1,\"unitPrice\":-1.00}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createOrder_missingCustomerId_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":\"p1\",\"quantity\":1,\"unitPrice\":10.00}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void patchStatus_invalidStatusString_returns400() throws Exception {
        String id = createOrder();
        mockMvc.perform(patch("/api/v1/orders/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"GARBAGE\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchStatus_missingBody_returns400() throws Exception {
        String id = createOrder();
        mockMvc.perform(patch("/api/v1/orders/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    // ── idempotency ───────────────────────────────────────────────────────────

    @Test
    void idempotency_sameKeyReturnsSameOrder() throws Exception {
        String payload = "{\"customerId\":\"idem-cust\",\"items\":[{\"productId\":\"p1\",\"quantity\":1,\"unitPrice\":10.00}]}";
        String key = "e2e-idem-key-" + System.nanoTime();

        MvcResult r1 = mockMvc.perform(post("/api/v1/orders")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated()).andReturn();

        MvcResult r2 = mockMvc.perform(post("/api/v1/orders")
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated()).andReturn();

        String id1 = objectMapper.readTree(r1.getResponse().getContentAsString()).get("id").asText();
        String id2 = objectMapper.readTree(r2.getResponse().getContentAsString()).get("id").asText();
        org.junit.jupiter.api.Assertions.assertEquals(id1, id2);
    }

    @Test
    void idempotency_whitespaceKeyIsRejected() throws Exception {
        String payload = "{\"customerId\":\"c1\",\"items\":[{\"productId\":\"p1\",\"quantity\":1,\"unitPrice\":10.00}]}";
        mockMvc.perform(post("/api/v1/orders")
                        .header("Idempotency-Key", "   ")
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    // ── total amount calculation ───────────────────────────────────────────────

    @Test
    void createOrder_totalAmountCalculatedCorrectly() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_PAYLOAD))
                .andExpect(status().isCreated())
                // 2 * 100.00 + 1 * 49.99 = 249.99
                .andExpect(jsonPath("$.totalAmount").value(249.99))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    void createOrder_duplicateProductsMerged() throws Exception {
        String payload = """
                {
                  "customerId": "merge-cust",
                  "items": [
                    {"productId": "SAME-SKU", "quantity": 2, "unitPrice": 10.00},
                    {"productId": "SAME-SKU", "quantity": 3, "unitPrice": 10.00}
                  ]
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(50.00))
                .andReturn();

        JsonNode order = objectMapper.readTree(result.getResponse().getContentAsString());
        // Items with same productId should be merged into one line
        org.junit.jupiter.api.Assertions.assertEquals(1, order.get("items").size());
        org.junit.jupiter.api.Assertions.assertEquals(5, order.get("items").get(0).get("quantity").asInt());
    }

    // ── helper methods ────────────────────────────────────────────────────────

    private String createOrder() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_PAYLOAD))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    private void patchStatus(String id, String status) throws Exception {
        mockMvc.perform(patch("/api/v1/orders/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"" + status + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(status));
    }

    private void assertStatus(String id, String expectedStatus) throws Exception {
        mockMvc.perform(get("/api/v1/orders/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(expectedStatus));
    }

    private void assertVersion(String id, int expectedVersion) throws Exception {
        mockMvc.perform(get("/api/v1/orders/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(expectedVersion));
    }
}
