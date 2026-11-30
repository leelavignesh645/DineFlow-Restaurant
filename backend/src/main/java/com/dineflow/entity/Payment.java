package com.dineflow.entity;

import com.dineflow.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(optional = false) @JoinColumn(name = "order_id", unique = true)
    private RestaurantOrder order;
    @Column(unique = true)
    private String razorpayOrderId;
    private String razorpayPaymentId;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private PaymentStatus status = PaymentStatus.PENDING;
    private BigDecimal amount;
    private LocalDateTime createdAt = LocalDateTime.now();
}
