package com.banking.service;

import com.banking.helper.PaymentResponseHelper;
import com.banking.request.PaymentRequest;
import com.banking.response.PaymentResponse;
import com.banking.entity.Transaction;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private final AccountService accountService;
    private final PaymentResponseHelper paymentResponseHelper;

    public PaymentService(
            AccountService accountService,
            PaymentResponseHelper paymentResponseHelper) {
        this.accountService = accountService;
        this.paymentResponseHelper = paymentResponseHelper;
    }

    @Transactional
    public PaymentResponse makePayment(PaymentRequest request) {
        Transaction transaction = accountService.transferForPayment(
                request.sourceAccountId(),
                request.targetAccountId(),
                request.amount());
        return paymentResponseHelper.toResponse(transaction);
    }
}
