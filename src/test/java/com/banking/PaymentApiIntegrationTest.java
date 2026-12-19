package com.banking;

import com.banking.entity.PaymentType;
import com.banking.request.CreateAccountRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import jakarta.servlet.http.Cookie;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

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

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Cookie csrfCookie;
    private String csrfToken;
    private MockHttpSession session;

    @BeforeEach
    void setUp() throws Exception {
        jdbcTemplate.update("DELETE FROM account_transactions");
        jdbcTemplate.update("DELETE FROM accounts");
        jdbcTemplate.update("DELETE FROM bank_users");

        MvcResult csrfResult = mockMvc.perform(get("/api/auth/csrf")).andReturn();
        csrfCookie = csrfResult.getResponse().getCookie("XSRF-TOKEN");
        csrfToken = objectMapper.readTree(csrfResult.getResponse().getContentAsString())
                .path("token").asText();
        assertNotNull(csrfCookie);

        mockMvc.perform(post("/api/auth/register")
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alex\",\"password\":\"correct-horse-battery\"}"))
                .andExpect(status().isCreated());

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alex\",\"password\":\"correct-horse-battery\"}"))
                .andExpect(status().isOk())
                .andReturn();
        session = (MockHttpSession) loginResult.getRequest().getSession(false);
    }

    @Test
    void paymentTransfersFundsAndReturnsPersistedTransactionDetails() throws Exception {
        UUID sourceId = createAccount("Payment Sender");
        UUID targetId = createAccount("Payment Recipient");
        deposit(sourceId, "80.00");

        mockMvc.perform(post("/api/payments")
                        .session(session)
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PaymentBody(PaymentType.A2A, sourceId, targetId, null,
                                        new BigDecimal("25.00")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transactionId").isNotEmpty())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.type").value("A2A"))
                .andExpect(jsonPath("$.amount").value(25.0))
                .andExpect(jsonPath("$.sourceAccountId").value(sourceId.toString()))
                .andExpect(jsonPath("$.targetAccountId").value(targetId.toString()));

        mockMvc.perform(authenticated(get("/api/accounts/{accountId}", sourceId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(55.0));
        mockMvc.perform(authenticated(get("/api/accounts/{accountId}", targetId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(25.0));
    }

    @Test
    void invalidPaymentAmountsAreRejected() throws Exception {
        UUID sourceId = createAccount("Validation Sender");
        UUID targetId = createAccount("Validation Recipient");

        mockMvc.perform(post("/api/payments")
                        .session(session)
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PaymentBody(PaymentType.A2A, sourceId, targetId, null,
                                        new BigDecimal("0.00")))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(authenticated(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PaymentBody(PaymentType.ACH, sourceId, null, " ",
                                        new BigDecimal("1.00"))))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void achAndP2pAreRecordedAsSimulatedOutgoingPayments() throws Exception {
        UUID accountId = createAccount("Demo Sender");
        deposit(accountId, "80.00");

        mockMvc.perform(authenticated(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PaymentBody(PaymentType.ACH, accountId, null, "Utility bill",
                                        new BigDecimal("10.00"))))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("ACH"))
                .andExpect(jsonPath("$.status").value("SIMULATED"))
                .andExpect(jsonPath("$.recipient").value("Utility bill"));

        mockMvc.perform(authenticated(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PaymentBody(PaymentType.P2P, accountId, null, "Alex's friend",
                                        new BigDecimal("5.00"))))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("P2P"))
                .andExpect(jsonPath("$.status").value("SIMULATED"));

        mockMvc.perform(authenticated(get("/api/accounts/{accountId}", accountId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(65.0));
    }

    private UUID createAccount(String ownerName) throws Exception {
        MvcResult result = mockMvc.perform(authenticated(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAccountRequest(ownerName)))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        String accountId = response.path("accountId").asText();
        assertNotNull(accountId);
        return UUID.fromString(accountId);
    }

    private void deposit(UUID accountId, String amount) throws Exception {
        mockMvc.perform(authenticated(post("/api/accounts/{accountId}/deposits", accountId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":" + amount + "}")))
                .andExpect(status().isOk());
    }

    private MockHttpServletRequestBuilder authenticated(MockHttpServletRequestBuilder request) {
        return request.session(session)
                .cookie(csrfCookie)
                .header("X-XSRF-TOKEN", csrfToken);
    }

    private record PaymentBody(
            PaymentType type,
            UUID sourceAccountId,
            UUID targetAccountId,
            String recipient,
            BigDecimal amount) {
    }
}
