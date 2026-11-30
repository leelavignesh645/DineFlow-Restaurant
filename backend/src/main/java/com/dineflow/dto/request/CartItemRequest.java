package com.dineflow.dto.request;

import jakarta.validation.constraints.*;

public record CartItemRequest(@NotNull Long foodId, @Min(1) @Max(20) int quantity) {}
