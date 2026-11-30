package com.dineflow.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record FoodRequest(
        @NotBlank String name,
        String description,
        @NotNull @DecimalMin("0.0") BigDecimal price,
        String imageUrl,
        boolean veg,
        boolean available,
        @Min(1) int prepTimeMinutes,
        @NotNull Long categoryId) {}
