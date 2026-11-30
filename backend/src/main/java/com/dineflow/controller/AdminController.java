package com.dineflow.controller;

import com.dineflow.dto.request.*;
import com.dineflow.dto.response.*;
import com.dineflow.entity.Coupon;
import com.dineflow.enums.OrderStatus;
import com.dineflow.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {
    private final AdminService admin;
    private final OrderService orders;

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() { return admin.dashboard(); }

    @GetMapping("/orders")
    public List<OrderResponse> orders(@RequestParam(required = false) OrderStatus status) { return orders.all(status); }

    @PutMapping("/orders/{id}/status")
    public OrderResponse updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest r) {
        return orders.updateStatus(id, r.status());
    }

    @GetMapping("/customers")
    public List<UserDto> customers() { return admin.customers(); }

    @PutMapping("/customers/{id}/block")
    public UserDto toggleBlock(@PathVariable Long id) { return admin.toggleBlock(id); }

    @GetMapping("/coupons")
    public List<Coupon> coupons() { return admin.coupons(); }

    @PostMapping("/coupons")
    public Coupon createCoupon(@Valid @RequestBody CouponRequest r) { return admin.createCoupon(r); }

    @PutMapping("/coupons/{id}/toggle")
    public Coupon toggleCoupon(@PathVariable Long id) { return admin.toggleCoupon(id); }
}
