package com.dineflow.dto.response;

import com.dineflow.entity.InventoryTransaction;
import com.dineflow.enums.InventoryReason;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InventoryTxDto(Long id, BigDecimal quantityChange, InventoryReason reason, String note,
                             String createdBy, LocalDateTime createdAt) {
    public static InventoryTxDto of(InventoryTransaction t) {
        return new InventoryTxDto(t.getId(), t.getQuantityChange(), t.getReason(), t.getNote(),
                t.getCreatedBy(), t.getCreatedAt());
    }
}
