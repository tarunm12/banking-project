package com.banking;

import com.banking.entity.Account;
import com.banking.repository.AccountRepository;
import com.banking.repository.BankUserRepository;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private BankUserRepository bankUserRepository;

    @Autowired
    private AccountRepository accountRepository;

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
                        .content("{\"username\":\"ALEX\",\"password\":\"correct-horse-battery\"}"))
                .andExpect(status().isOk())
                .andReturn();
        session = (MockHttpSession) loginResult.getRequest().getSession(false);
    }

    @Test
    void accountCanBeCreatedFundedAndViewedWithTransactionHistory() throws Exception {
        UUID sourceId = createAccount("Alex Morgan");
        UUID targetId = createAccount("Sam Lee");

        mockMvc.perform(authenticated(post("/api/accounts/{accountId}/deposits", sourceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":75.00}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(75.0));

        mockMvc.perform(authenticated(post("/api/accounts/{accountId}/transfers", sourceId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TransferBody(targetId, new BigDecimal("25.00"))))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(50.0));

        mockMvc.perform(authenticated(get("/api/accounts/{accountId}", targetId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(25.0));

        mockMvc.perform(authenticated(get("/api/accounts/{accountId}/transactions", sourceId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }



    @Test
    void invalidAmountsAndInsufficientFundsReturnClientErrors() throws Exception {
        UUID accountId = createAccount("Taylor Jordan");

        mockMvc.perform(authenticated(post("/api/accounts/{accountId}/deposits", accountId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":1.005}")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(authenticated(post("/api/accounts/{accountId}/withdrawals", accountId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":1.00}")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Insufficient funds"));
    }

    @Test
    void apiRequiresLoginAndRegistrationClosesAfterFirstUser() throws Exception {
        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/register")
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"second\",\"password\":\"another-secure-password\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(authenticated(get("/api/auth/me")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alex"));
        assertNotNull(bankUserRepository.findByUsername("alex").orElseThrow().getPasswordHash());
        assertFalse(bankUserRepository.findByUsername("alex").orElseThrow()
                .getPasswordHash().equals("correct-horse-battery"));
    }

    @Test
    void postRequestsRequireCsrfAndLegacyAccountsAreAssignedOnFirstRegistration() throws Exception {
        mockMvc.perform(post("/api/accounts")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"Missing CSRF\"}"))
                .andExpect(status().isForbidden());

        jdbcTemplate.update("DELETE FROM account_transactions");
        jdbcTemplate.update("DELETE FROM accounts");
        jdbcTemplate.update("DELETE FROM bank_users");
        accountRepository.saveAndFlush(new Account("Legacy checking"));

        mockMvc.perform(post("/api/auth/register")
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"legacy\",\"password\":\"legacy-demo-password\"}"))
                .andExpect(status().isCreated());

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"legacy\",\"password\":\"legacy-demo-password\"}"))
                .andExpect(status().isOk())
                .andReturn();
        session = (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(authenticated(get("/api/accounts")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].ownerName").value("Legacy checking"));
    }

    private UUID createAccount(String ownerName) throws Exception {
        MvcResult result = mockMvc.perform(authenticated(post("/api/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAccountRequest(ownerName)))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(0, response.get("balance").decimalValue().compareTo(BigDecimal.ZERO));
        return UUID.fromString(response.get("accountId").asText());
    }

    private MockHttpServletRequestBuilder authenticated(MockHttpServletRequestBuilder request) {
        return request.session(session)
                .cookie(csrfCookie)
                .header("X-XSRF-TOKEN", csrfToken);
    }

    private record TransferBody(UUID targetAccountId, BigDecimal amount) {
    }
}
