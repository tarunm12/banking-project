package com.banking.helper;

import com.banking.response.PaymentResponse;
import com.banking.response.PaymentStatus;
import com.banking.entity.Transaction;
import org.springframework.stereotype.Component;

@Component
public class PaymentResponseHelper {

    public PaymentResponse toResponse(Transaction transaction) {
        return new PaymentResponse(
                transaction.getId(),
                PaymentStatus.COMPLETED,
                transaction.getAmount(),
                transaction.getSourceAccountId(),
                transaction.getTargetAccountId(),
                transaction.getCreatedAt());
    }
}
