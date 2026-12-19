package com.banking.response;

import com.banking.entity.Account;

import java.math.BigDecimal;
import java.util.UUID;

public record AccountResponse(UUID accountId, String ownerName, BigDecimal balance) {

    public static AccountResponse from(Account account) {
        return new AccountResponse(account.getId(), account.getOwnerName(), account.getBalance());
    }
}
