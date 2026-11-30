package com.dineflow.dto.request;

import com.dineflow.enums.InventoryReason;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record AdjustRequest(@NotNull BigDecimal change, @NotNull InventoryReason reason, String note) {}
