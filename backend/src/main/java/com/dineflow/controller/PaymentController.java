package com.dineflow.controller;

import com.dineflow.dto.request.VerifyPaymentRequest;
import com.dineflow.dto.response.OrderResponse;
import com.dineflow.entity.User;
import com.dineflow.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/payments/razorpay")
@RequiredArgsConstructor
public class PaymentController {
    private final PaymentService payments;

    @PostMapping("/order/{orderId}")
    public Map<String, Object> create(@AuthenticationPrincipal User u, @PathVariable Long orderId) {
        return payments.createGatewayOrder(u, orderId);
    }

    @PostMapping("/verify")
    public OrderResponse verify(@AuthenticationPrincipal User u, @Valid @RequestBody VerifyPaymentRequest r) {
        return payments.verify(u, r);
    }

    /** Called by Razorpay's servers (public URL needed). Protected by the webhook signature. */
    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(@RequestBody String body,
                                        @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        payments.webhook(body, signature);
        return ResponseEntity.ok().build();
    }
}
