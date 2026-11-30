package com.dineflow.dto.request;

import com.dineflow.enums.DiscountType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CouponRequest(
        @NotBlank String code,
        String description,
        @NotNull DiscountType discountType,
        @NotNull @DecimalMin("0.0") BigDecimal discountValue,
        BigDecimal minOrder,
        BigDecimal maxDiscount,
        LocalDate expiresAt,
        Integer usageLimit,
        boolean firstOrderOnly) {}
