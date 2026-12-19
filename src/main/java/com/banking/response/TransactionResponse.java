package com.banking.response;

import com.banking.entity.Transaction;
import com.banking.entity.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionResponse(
        UUID transactionId,
        TransactionType type,
        BigDecimal amount,
        UUID sourceAccountId,
        UUID targetAccountId,
        String recipient,
        Instant createdAt) {

    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getSourceAccountId(),
                transaction.getTargetAccountId(),
                transaction.getRecipient(),
                transaction.getCreatedAt());
    }
}
