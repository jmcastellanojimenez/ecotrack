package com.lite.ecotrack.payment.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/payments")
@Tag(name = "Payment API", description = "Subscription management and payment processing")
public class PaymentController {

    private final Counter paymentSuccess;
    private final Counter paymentFailure;

    public PaymentController(MeterRegistry registry) {
        this.paymentSuccess = Counter.builder("ecotrack_payment_success_total").description("Successful payments").register(registry);
        this.paymentFailure = Counter.builder("ecotrack_payment_failure_total").description("Failed payments").register(registry);
    }

    @GetMapping("/ping")
    @Operation(summary = "Ping endpoint")
    public ResponseEntity<Map<String, Object>> ping() {
        return ResponseEntity.ok(Map.of("service","payment-service","status","ok"));
    }

    @PostMapping
    @Operation(summary = "Process payment", description = "Simulates external payment call + secret usage")
    public ResponseEntity<Map<String, Object>> process(@RequestBody Map<String,Object> req) {
        return ResponseEntity.ok(Map.of(
                "paymentId", "p-" + System.currentTimeMillis(),
                "status", "processed"
        ));
    }
}
