package org.example.bank.controllers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.bank.dto.request.BankPaymentRequestDto;
import org.example.bank.dto.response.SubmitPaymentResponseDto;
import org.example.bank.servicies.AcquiringService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Slf4j
@RequiredArgsConstructor

public class AcquiringController {

    private final AcquiringService acquiringService;

    @PostMapping("/api/v1/acquiring/pay")
    public ResponseEntity<SubmitPaymentResponseDto> pay(@RequestBody BankPaymentRequestDto dto) {
        return ResponseEntity.ok(acquiringService.processPayment(dto));
    }

    @GetMapping(value = "/3ds/{uuid}", produces = MediaType.TEXT_HTML_VALUE)
    public String show3dsPage(@PathVariable String uuid) {
        return """
                <html><body style="font-family:sans-serif;text-align:center;margin-top:80px">
                <h2>Bank-Mock 3-D Secure</h2>
                <p>Транзакция: %s</p>
                <form method="post" action="/3ds/%s/confirm">
                    <button name="approved" value="true" style="padding:10px 20px;background:green;color:white">Подтвердить (1234)</button>
                    <button name="approved" value="false" style="padding:10px 20px;background:red;color:white">Отмена</button>
                </form>
                </body></html>
                """.formatted(uuid, uuid);
    }

    @PostMapping(value = "/3ds/{uuid}/confirm", produces = MediaType.TEXT_HTML_VALUE)
    public String confirm3ds(@PathVariable String uuid, @RequestParam boolean approved) {
        acquiringService.complete3ds(uuid, approved);
        return "<html><body style='font-family:sans-serif;text-align:center;margin-top:80px'><h3>Готово! Можно закрыть окно.</h3></body></html>";
    }

}
