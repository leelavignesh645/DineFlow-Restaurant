package com.dineflow.service;

import com.dineflow.dto.request.VerifyPaymentRequest;
import com.dineflow.dto.response.OrderResponse;
import com.dineflow.entity.*;
import com.dineflow.enums.*;
import com.dineflow.exception.ApiException;
import com.dineflow.repository.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PaymentService {
    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final RazorpayService razorpay;
    private final NotificationService notifications;
    private final ObjectMapper mapper;

    /** Step 1: create (or reuse) the Razorpay order the browser will pay. */
    @Transactional
    public Map<String, Object> createGatewayOrder(User user, Long orderId) {
        RestaurantOrder o = owned(user, orderId);
        if (o.getPaymentMethod() != PaymentMethod.RAZORPAY || !o.isAwaitingPayment() || o.getStatus() != OrderStatus.PLACED) {
            throw ApiException.bad("This order does not need an online payment");
        }
        if (!razorpay.configured()) throw ApiException.bad("Online payment is not configured on the server");

        Payment p = payments.findByOrder(o).orElseGet(() -> {
            Payment n = new Payment();
            n.setOrder(o);
            n.setAmount(o.getTotal());
            return n;
        });
        if (p.getRazorpayOrderId() == null) {
            long paise = o.getTotal().multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).longValueExact();
            p.setRazorpayOrderId(razorpay.createOrder(paise, "dineflow_" + o.getId()));
        }
        payments.save(p);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("keyId", razorpay.keyId());
        out.put("razorpayOrderId", p.getRazorpayOrderId());
        out.put("amount", o.getTotal().multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).longValue());
        out.put("currency", "INR");
        out.put("orderId", o.getId());
        return out;
    }

    /** Step 2: the browser sends back the payment result; the signature is verified HERE, never in the frontend. */
    @Transactional
    public OrderResponse verify(User user, VerifyPaymentRequest r) {
        RestaurantOrder o = owned(user, r.orderId());
        Payment p = payments.findByOrder(o).orElseThrow(() -> ApiException.bad("No payment started for this order"));
        if (p.getRazorpayOrderId() == null || !p.getRazorpayOrderId().equals(r.razorpayOrderId())) {
            throw ApiException.bad("Payment does not match this order");
        }
        if (!razorpay.verifyPayment(r.razorpayOrderId(), r.razorpayPaymentId(), r.razorpaySignature())) {
            throw ApiException.bad("Payment verification failed");
        }
        markPaid(o, p, r.razorpayPaymentId());
        return OrderResponse.of(o);
    }

    /** Razorpay -> our server notification (backup in case the browser closes before step 2). */
    @Transactional
    public void webhook(String rawBody, String signature) {
        if (!razorpay.verifyWebhook(rawBody, signature)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid webhook signature");
        }
        try {
            JsonNode root = mapper.readTree(rawBody);
            String event = root.path("event").asText();
            if (!event.equals("payment.captured") && !event.equals("order.paid")) return;
            JsonNode payment = root.path("payload").path("payment").path("entity");
            String razorpayOrderId = payment.path("order_id").asText();
            String paymentId = payment.path("id").asText();
            payments.findByRazorpayOrderId(razorpayOrderId)
                    .ifPresent(p -> markPaid(p.getOrder(), p, paymentId));
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw ApiException.bad("Malformed webhook body");
        }
    }

    private void markPaid(RestaurantOrder o, Payment p, String paymentId) {
        if (p.getStatus() == PaymentStatus.PAID) return; // idempotent
        p.setStatus(PaymentStatus.PAID);
        p.setRazorpayPaymentId(paymentId);
        o.setPaymentStatus(PaymentStatus.PAID);
        notifications.orderConfirmed(o);
    }

    private RestaurantOrder owned(User user, Long id) {
        RestaurantOrder o = orders.findById(id).orElseThrow(() -> ApiException.notFound("Order not found"));
        if (!o.getUser().getId().equals(user.getId())) throw ApiException.notFound("Order not found");
        return o;
    }
}
