package com.banking.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.banking.entity.TransactionType;

public record PaymentResponse(
        UUID transactionId,
        PaymentStatus status,
        TransactionType type,
        BigDecimal amount,
        UUID sourceAccountId,
        UUID targetAccountId,
        String recipient,
        Instant createdAt) {
}
