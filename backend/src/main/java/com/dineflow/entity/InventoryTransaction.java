package com.dineflow.entity;

import com.dineflow.enums.InventoryReason;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "inventory_transaction")
@Getter @Setter @NoArgsConstructor
public class InventoryTransaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "item_id")
    private InventoryItem item;
    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityChange;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private InventoryReason reason;
    private String note;
    private String createdBy;
    private LocalDateTime createdAt = LocalDateTime.now();
}
