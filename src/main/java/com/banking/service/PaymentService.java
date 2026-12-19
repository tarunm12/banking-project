package com.banking.service;

import com.banking.helper.PaymentResponseHelper;
import com.banking.entity.PaymentType;
import com.banking.entity.Transaction;
import com.banking.entity.TransactionType;
import com.banking.exception.InvalidTransferException;
import com.banking.request.PaymentRequest;
import com.banking.response.PaymentResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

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
    public PaymentResponse makePayment(PaymentRequest request, UUID ownerId) {
        Transaction transaction;
        if (request.type() == PaymentType.A2A) {
            if (request.targetAccountId() == null || hasRecipient(request.recipient())) {
                throw new InvalidTransferException("A2A payments require a target account and no recipient label");
            }
            transaction = accountService.transferForPayment(
                    request.sourceAccountId(),
                    request.targetAccountId(),
                    ownerId,
                    request.amount(),
                    TransactionType.A2A);
        } else {
            if (request.targetAccountId() != null || !hasRecipient(request.recipient())) {
                throw new InvalidTransferException("ACH and P2P payments require a recipient label and no target account");
            }
            transaction = accountService.makeExternalPayment(
                    request.sourceAccountId(),
                    ownerId,
                    request.amount(),
                    request.type() == PaymentType.ACH ? TransactionType.ACH : TransactionType.P2P,
                    request.recipient().trim());
        }
        return paymentResponseHelper.toResponse(transaction);
    }

    private boolean hasRecipient(String recipient) {
        return recipient != null && !recipient.isBlank();
    }
}
