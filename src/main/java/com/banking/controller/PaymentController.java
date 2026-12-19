package com.banking.controller;

import com.banking.request.PaymentRequest;
import com.banking.response.PaymentResponse;
import com.banking.security.BankingUserDetails;
import com.banking.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse makePayment(
            @Valid @RequestBody PaymentRequest request,
            @AuthenticationPrincipal BankingUserDetails user) {
        return paymentService.makePayment(request, user.getUserId());
    }
}
