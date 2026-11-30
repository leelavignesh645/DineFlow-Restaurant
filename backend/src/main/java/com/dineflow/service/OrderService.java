package com.dineflow.service;

import com.dineflow.dto.request.PlaceOrderRequest;
import com.dineflow.dto.response.*;
import com.dineflow.entity.*;
import com.dineflow.enums.*;
import com.dineflow.exception.ApiException;
import com.dineflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.EnumSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orders;
    private final CartItemRepository cart;
    private final CouponRepository coupons;
    private final PricingService pricing;
    private final RazorpayService razorpay;
    private final NotificationService notifications;

    @Value("${app.require-email-verification:false}")
    private boolean requireVerification;

    public Quote quote(User user, PlaceOrderRequest req) {
        return pricing.quote(user, cart.findByUserOrderByIdAsc(user), req.orderType(), req.couponCode(), false);
    }

    @Transactional
    public OrderResponse place(User user, PlaceOrderRequest req) {
        if (requireVerification && !user.isEmailVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Please verify your email address before ordering");
        }
        List<CartItem> items = cart.findByUserOrderByIdAsc(user);
        if (items.isEmpty()) throw ApiException.bad("Your cart is empty");
        for (CartItem ci : items) {
            if (!ci.getFood().isAvailable()) throw ApiException.bad(ci.getFood().getName() + " is currently unavailable");
        }
        if (req.orderType() == OrderType.DELIVERY && (req.address() == null || req.address().isBlank())) {
            throw ApiException.bad("Delivery address is required");
        }
        PaymentMethod pm = req.paymentMethod() == null ? PaymentMethod.COD : req.paymentMethod();
        if (pm == PaymentMethod.RAZORPAY && !razorpay.configured()) {
            throw ApiException.bad("Online payment is not configured on the server yet. Please use Cash on Delivery.");
        }

        Quote q = pricing.quote(user, items, req.orderType(), req.couponCode(), true);

        RestaurantOrder o = new RestaurantOrder();
        o.setUser(user);
        o.setOrderType(req.orderType());
        o.setPaymentMethod(pm);
        o.setPaymentStatus(PaymentStatus.PENDING);
        o.setAddress(req.orderType() == OrderType.DELIVERY ? req.address().trim() : null);
        o.setSubtotal(q.subtotal());
        o.setDiscount(q.discount());
        o.setTax(q.tax());
        o.setDeliveryFee(q.deliveryFee());
        o.setTotal(q.total());
        o.setCouponCode(q.couponCode());
        for (CartItem ci : items) {
            OrderItem oi = new OrderItem();
            oi.setOrder(o);
            oi.setFoodId(ci.getFood().getId());
            oi.setFoodName(ci.getFood().getName());
            oi.setPrice(ci.getFood().getPrice());
            oi.setQuantity(ci.getQuantity());
            o.getItems().add(oi);
        }
        orders.save(o);

        if (q.couponCode() != null) {
            coupons.findByCodeIgnoreCase(q.couponCode()).ifPresent(c -> c.setUsedCount(c.getUsedCount() + 1));
        }
        cart.deleteByUser(user);

        if (pm == PaymentMethod.COD) {
            notifications.orderConfirmed(o);
        } else {
            notifications.push(user, "Order #" + o.getId() + " created", "Complete the payment to confirm your order.");
        }
        return OrderResponse.of(o);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> mine(User user) {
        return orders.findByUserOrderByCreatedAtDesc(user).stream().map(OrderResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse get(User user, Long id) {
        return OrderResponse.of(owned(user, id));
    }

    @Transactional
    public OrderResponse cancel(User user, Long id) {
        RestaurantOrder o = owned(user, id);
        if (!EnumSet.of(OrderStatus.PLACED, OrderStatus.CONFIRMED).contains(o.getStatus())) {
            throw ApiException.bad("This order can no longer be cancelled");
        }
        if (o.getPaymentMethod() == PaymentMethod.RAZORPAY && o.getPaymentStatus() == PaymentStatus.PAID) {
            throw ApiException.bad("This order was paid online. Please contact the restaurant to cancel and get a refund.");
        }
        o.setStatus(OrderStatus.CANCELLED);
        return OrderResponse.of(o);
    }

    // ----- admin -----
    @Transactional(readOnly = true)
    public List<OrderResponse> all(OrderStatus status) {
        List<RestaurantOrder> list = status == null ? orders.findLive() : orders.findLiveByStatus(status);
        return list.stream().map(OrderResponse::of).toList();
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus status) {
        RestaurantOrder o = orders.findById(id).orElseThrow(() -> ApiException.notFound("Order not found"));
        if (o.isAwaitingPayment()) throw ApiException.bad("This order is still waiting for the customer's online payment");
        if (o.getOrderType() == OrderType.TAKEAWAY && status == OrderStatus.OUT_FOR_DELIVERY)
            throw ApiException.bad("Takeaway orders cannot be out for delivery");
        if (o.getOrderType() == OrderType.DELIVERY && status == OrderStatus.READY_FOR_PICKUP)
            throw ApiException.bad("Delivery orders cannot be ready for pickup");
        if (o.getStatus() == status) return OrderResponse.of(o);

        o.setStatus(status);
        if (status == OrderStatus.DELIVERED && o.getPaymentMethod() == PaymentMethod.COD) {
            o.setPaymentStatus(PaymentStatus.PAID); // cash collected on delivery
        }
        notifications.orderStatusChanged(o);
        return OrderResponse.of(o);
    }

    private RestaurantOrder owned(User user, Long id) {
        RestaurantOrder o = orders.findById(id).orElseThrow(() -> ApiException.notFound("Order not found"));
        if (!o.getUser().getId().equals(user.getId())) throw ApiException.notFound("Order not found");
        return o;
    }
}
