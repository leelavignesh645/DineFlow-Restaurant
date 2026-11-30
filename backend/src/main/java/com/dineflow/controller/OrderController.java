package com.dineflow.controller;

import com.dineflow.dto.request.PlaceOrderRequest;
import com.dineflow.dto.response.*;
import com.dineflow.entity.User;
import com.dineflow.service.InvoiceService;
import com.dineflow.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orders;
    private final InvoiceService invoices;

    @PostMapping("/quote")
    public Quote quote(@AuthenticationPrincipal User u, @Valid @RequestBody PlaceOrderRequest r) {
        return orders.quote(u, r);
    }

    @PostMapping
    public OrderResponse place(@AuthenticationPrincipal User u, @Valid @RequestBody PlaceOrderRequest r) {
        return orders.place(u, r);
    }

    @GetMapping
    public List<OrderResponse> mine(@AuthenticationPrincipal User u) { return orders.mine(u); }

    @GetMapping("/{id}")
    public OrderResponse get(@AuthenticationPrincipal User u, @PathVariable Long id) { return orders.get(u, id); }

    @PostMapping("/{id}/cancel")
    public OrderResponse cancel(@AuthenticationPrincipal User u, @PathVariable Long id) { return orders.cancel(u, id); }

    @GetMapping("/{id}/invoice")
    public ResponseEntity<byte[]> invoice(@AuthenticationPrincipal User u, @PathVariable Long id) {
        byte[] pdf = invoices.pdf(u, id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"invoice-" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
