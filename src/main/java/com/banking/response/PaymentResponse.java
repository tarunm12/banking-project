package com.banking.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID transactionId,
        PaymentStatus status,
        BigDecimal amount,
        UUID sourceAccountId,
        UUID targetAccountId,
        Instant createdAt) {
}
