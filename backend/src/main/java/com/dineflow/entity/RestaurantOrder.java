package com.dineflow.entity;

import com.dineflow.enums.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "restaurant_orders")
@Getter @Setter @NoArgsConstructor
public class RestaurantOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "user_id")
    private User user;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private OrderStatus status = OrderStatus.PLACED;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private OrderType orderType;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private PaymentMethod paymentMethod;
    @Enumerated(EnumType.STRING)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;
    @Column(length = 500)
    private String address;
    private BigDecimal subtotal;
    private BigDecimal tax;
    private BigDecimal deliveryFee;
    private BigDecimal discount;
    private BigDecimal total;
    private String couponCode;
    private LocalDateTime createdAt = LocalDateTime.now();
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    /** An online order that has not been paid yet is hidden from the kitchen/admin lists. */
    public boolean isAwaitingPayment() {
        return paymentMethod == PaymentMethod.RAZORPAY && paymentStatus != PaymentStatus.PAID;
    }
}
