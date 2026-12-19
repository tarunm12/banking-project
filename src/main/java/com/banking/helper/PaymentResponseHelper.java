package com.banking.helper;

import com.banking.response.PaymentResponse;
import com.banking.response.PaymentStatus;
import com.banking.entity.Transaction;
import com.banking.entity.TransactionType;
import org.springframework.stereotype.Component;

@Component
public class PaymentResponseHelper {

    public PaymentResponse toResponse(Transaction transaction) {
        return new PaymentResponse(
                transaction.getId(),
                transaction.getType() == TransactionType.ACH || transaction.getType() == TransactionType.P2P
                        ? PaymentStatus.SIMULATED
                        : PaymentStatus.COMPLETED,
                transaction.getType(),
                transaction.getAmount(),
                transaction.getSourceAccountId(),
                transaction.getTargetAccountId(),
                transaction.getRecipient(),
                transaction.getCreatedAt());
    }
}
