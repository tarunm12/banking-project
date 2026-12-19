package com.banking;

import com.banking.request.CreateAccountRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void paymentTransfersFundsAndReturnsPersistedTransactionDetails() throws Exception {
        UUID sourceId = createAccount("Payment Sender");
        UUID targetId = createAccount("Payment Recipient");
        deposit(sourceId, "80.00");

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PaymentBody(sourceId, targetId, new BigDecimal("25.00")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionId").isNotEmpty())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.amount").value(25.0))
                .andExpect(jsonPath("$.sourceAccountId").value(sourceId.toString()))
                .andExpect(jsonPath("$.targetAccountId").value(targetId.toString()));

        mockMvc.perform(get("/api/accounts/{accountId}", sourceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(55.0));
        mockMvc.perform(get("/api/accounts/{accountId}", targetId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(25.0));
    }

    @Test
    void invalidPaymentAmountsAreRejected() throws Exception {
        UUID sourceId = createAccount("Validation Sender");
        UUID targetId = createAccount("Validation Recipient");

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PaymentBody(sourceId, targetId, new BigDecimal("0.00")))))
                .andExpect(status().isBadRequest());
    }

    private UUID createAccount(String ownerName) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAccountRequest(ownerName))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        String accountId = response.path("accountId").asText();
        assertNotNull(accountId);
        return UUID.fromString(accountId);
    }

    private void deposit(UUID accountId, String amount) throws Exception {
        mockMvc.perform(post("/api/accounts/{accountId}/deposits", accountId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":" + amount + "}"))
                .andExpect(status().isOk());
    }

    private record PaymentBody(UUID sourceAccountId, UUID targetAccountId, BigDecimal amount) {
    }
}
