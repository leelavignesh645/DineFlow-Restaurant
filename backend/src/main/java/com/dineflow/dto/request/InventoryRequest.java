package com.dineflow.dto.request;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record InventoryRequest(@NotBlank String name, @NotBlank String unit,
                               @NotNull @DecimalMin("0") BigDecimal quantity,
                               @NotNull @DecimalMin("0") BigDecimal lowStockThreshold) {}
