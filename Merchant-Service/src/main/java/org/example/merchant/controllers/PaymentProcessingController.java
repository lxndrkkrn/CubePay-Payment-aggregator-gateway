package org.example.merchant.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.merchant.dtos.request.BankWebhookDto;
import org.example.merchant.dtos.request.InitPaymentRequestDto;
import org.example.merchant.dtos.request.SubmitCardPaymentDto;
import org.example.merchant.dtos.response.CheckoutSessionResponseDto;
import org.example.merchant.dtos.response.InitPaymentResponseDto;
import org.example.merchant.dtos.response.SubmitPaymentResponseDto;
import org.example.merchant.services.application.paymentcycle.PaymentProcessingAppService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Slf4j
@RequiredArgsConstructor
@RequestMapping("/api/v1/merchant/pay")

public class PaymentProcessingController {

    private final PaymentProcessingAppService paymentProcessingAppService;

    @PostMapping("/init")
    public ResponseEntity<InitPaymentResponseDto> initPayment(
            @Valid @RequestBody InitPaymentRequestDto dto,
            @RequestHeader(name = "publicKey") String publicKey
    ) {
        InitPaymentResponseDto response = paymentProcessingAppService.initPayment(dto, publicKey);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/info/{uuid}")
    public ResponseEntity<CheckoutSessionResponseDto> getCheckoutSession(
            @PathVariable("uuid") String transactionUuid
    ) {
        CheckoutSessionResponseDto response = paymentProcessingAppService.getCheckoutSession(transactionUuid);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/submit/{uuid}")
    public ResponseEntity<SubmitPaymentResponseDto> submitPaymentToBank(
            @PathVariable("uuid") String transactionUuid,
            @Valid @RequestBody SubmitCardPaymentDto dto
    ) {
        SubmitPaymentResponseDto response = paymentProcessingAppService.submitPaymentToBank(dto, transactionUuid);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/webhook/bank")
    public ResponseEntity<Void> handleBankWebhook(@Valid @RequestBody BankWebhookDto webhook) {
        paymentProcessingAppService.handleBankWebhook(webhook);
        return ResponseEntity.ok().build();
    }
}
