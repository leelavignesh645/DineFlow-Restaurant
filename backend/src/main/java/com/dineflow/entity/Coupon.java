package com.dineflow.entity;

import com.dineflow.enums.DiscountType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Getter @Setter @NoArgsConstructor
public class Coupon {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String code;
    private String description;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private DiscountType discountType;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal discountValue;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal minOrder = BigDecimal.ZERO;
    @Column(precision = 10, scale = 2)
    private BigDecimal maxDiscount;
    private LocalDate expiresAt;
    private boolean active = true;
    private Integer usageLimit;
    private int usedCount;
    private boolean firstOrderOnly;
}
