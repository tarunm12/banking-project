package com.banking.controller;

import com.banking.response.AccountResponse;
import com.banking.request.AmountRequest;
import com.banking.request.CreateAccountRequest;
import com.banking.request.TransferRequest;
import com.banking.response.TransactionResponse;
import com.banking.security.BankingUserDetails;
import com.banking.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;
import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount(
            @Valid @RequestBody CreateAccountRequest request,
            @AuthenticationPrincipal BankingUserDetails user) {
        return AccountResponse.from(accountService.createAccount(request.ownerName(), user.getUserId()));
    }

    @GetMapping
    public List<AccountResponse> getAccounts(@AuthenticationPrincipal BankingUserDetails user) {
        return accountService.getAccounts(user.getUserId()).stream()
                .map(AccountResponse::from)
                .toList();
    }

    @GetMapping("/{accountId}")
    public AccountResponse getAccount(
            @PathVariable UUID accountId,
            @AuthenticationPrincipal BankingUserDetails user) {
        return AccountResponse.from(accountService.getAccount(accountId, user.getUserId()));
    }

    @PostMapping("/{accountId}/deposits")
    public AccountResponse deposit(
            @PathVariable UUID accountId,
            @Valid @RequestBody AmountRequest request,
            @AuthenticationPrincipal BankingUserDetails user) {
        return AccountResponse.from(accountService.deposit(accountId, user.getUserId(), request.amount()));
    }

    @PostMapping("/{accountId}/withdrawals")
    public AccountResponse withdraw(
            @PathVariable UUID accountId,
            @Valid @RequestBody AmountRequest request,
            @AuthenticationPrincipal BankingUserDetails user) {
        return AccountResponse.from(accountService.withdraw(accountId, user.getUserId(), request.amount()));
    }

    @PostMapping("/{accountId}/transfers")
    public AccountResponse transfer(
            @PathVariable UUID accountId,
            @Valid @RequestBody TransferRequest request,
            @AuthenticationPrincipal BankingUserDetails user) {
        return AccountResponse.from(accountService.transfer(
                accountId, request.targetAccountId(), user.getUserId(), request.amount()));
    }

    @GetMapping("/{accountId}/transactions")
    public List<TransactionResponse> getTransactions(
            @PathVariable UUID accountId,
            @AuthenticationPrincipal BankingUserDetails user) {
        return accountService.getTransactions(accountId, user.getUserId()).stream()
                .map(TransactionResponse::from)
                .toList();
    }
}
