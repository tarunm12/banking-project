package com.example.banking.account;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.banking.account.dto.CreateAccountRequest;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void accountCanBeCreatedFundedAndViewedWithTransactionHistory() throws Exception {
        UUID sourceId = createAccount("Alex Morgan");
        UUID targetId = createAccount("Sam Lee");

        mockMvc.perform(post("/api/accounts/{accountId}/deposits", sourceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":75.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(75.0));

        mockMvc.perform(post("/api/accounts/{accountId}/transfers", sourceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TransferBody(targetId, new BigDecimal("25.00")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(50.0));

        mockMvc.perform(get("/api/accounts/{accountId}", targetId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(25.0));

        mockMvc.perform(get("/api/accounts/{accountId}/transactions", sourceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void invalidAmountsAndInsufficientFundsReturnClientErrors() throws Exception {
        UUID accountId = createAccount("Taylor Jordan");

        mockMvc.perform(post("/api/accounts/{accountId}/deposits", accountId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":1.005}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/accounts/{accountId}/withdrawals", accountId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":1.00}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Insufficient funds"));
    }

    private UUID createAccount(String ownerName) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAccountRequest(ownerName))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(0, response.get("balance").decimalValue().compareTo(BigDecimal.ZERO));
        return UUID.fromString(response.get("accountId").asText());
    }

    private record TransferBody(UUID targetAccountId, BigDecimal amount) {
    }
}
