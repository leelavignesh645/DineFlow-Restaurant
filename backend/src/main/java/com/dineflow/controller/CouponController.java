package com.dineflow.controller;

import com.dineflow.entity.Coupon;
import com.dineflow.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class CouponController {
    private final AdminService admin;

    @GetMapping("/api/coupons/available")
    public List<Coupon> available() { return admin.availableCoupons(); }
}
