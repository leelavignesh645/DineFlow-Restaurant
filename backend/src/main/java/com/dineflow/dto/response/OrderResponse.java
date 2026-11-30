package com.dineflow.dto.response;

import com.dineflow.entity.RestaurantOrder;
import com.dineflow.enums.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(Long id, OrderStatus status, OrderType orderType, PaymentMethod paymentMethod,
                            PaymentStatus paymentStatus, boolean awaitingPayment,
                            String address, BigDecimal subtotal, BigDecimal tax, BigDecimal deliveryFee,
                            BigDecimal discount, BigDecimal total, String couponCode, LocalDateTime createdAt,
                            String customerName, List<OrderItemDto> items) {
    public static OrderResponse of(RestaurantOrder o) {
        return new OrderResponse(o.getId(), o.getStatus(), o.getOrderType(), o.getPaymentMethod(),
                o.getPaymentStatus(), o.isAwaitingPayment(), o.getAddress(),
                o.getSubtotal(), o.getTax(), o.getDeliveryFee(), o.getDiscount(), o.getTotal(), o.getCouponCode(),
                o.getCreatedAt(), o.getUser().getName(),
                o.getItems().stream().map(i -> new OrderItemDto(i.getFoodName(), i.getPrice(), i.getQuantity())).toList());
    }
}
