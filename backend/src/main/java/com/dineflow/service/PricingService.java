package com.dineflow.service;

import com.dineflow.dto.response.Quote;
import com.dineflow.entity.*;
import com.dineflow.enums.*;
import com.dineflow.exception.ApiException;
import com.dineflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/** Single source of truth for prices. The frontend never calculates totals itself. */
@Service
@RequiredArgsConstructor
public class PricingService {
    private static final BigDecimal TAX_RATE = new BigDecimal("0.05");
    private static final BigDecimal FREE_DELIVERY_ABOVE = new BigDecimal("500");
    private static final BigDecimal DELIVERY_FEE = new BigDecimal("40");

    private final CouponRepository coupons;
    private final OrderRepository orders;

    /** strict=true throws on a bad coupon (placing an order); strict=false just reports the message (preview). */
    public Quote quote(User user, List<CartItem> items, OrderType type, String code, boolean strict) {
        BigDecimal subtotal = items.stream()
                .map(i -> i.getFood().getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal discount = BigDecimal.ZERO;
        String applied = null;
        String message = null;
        if (code != null && !code.isBlank()) {
            try {
                Coupon c = validate(user, code.trim(), subtotal);
                discount = discountOf(c, subtotal);
                applied = c.getCode();
                message = "Coupon applied";
            } catch (ApiException e) {
                if (strict) throw e;
                message = e.getMessage();
            }
        }

        BigDecimal tax = subtotal.subtract(discount).multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        boolean charge = type == OrderType.DELIVERY && subtotal.signum() > 0
                && subtotal.compareTo(FREE_DELIVERY_ABOVE) < 0;
        BigDecimal delivery = charge ? DELIVERY_FEE : BigDecimal.ZERO;
        BigDecimal total = subtotal.subtract(discount).add(tax).add(delivery);
        return new Quote(subtotal, discount, tax, delivery, total, applied, message);
    }

    private Coupon validate(User user, String code, BigDecimal subtotal) {
        Coupon c = coupons.findByCodeIgnoreCase(code).orElseThrow(() -> ApiException.bad("Invalid coupon code"));
        if (!c.isActive()) throw ApiException.bad("This coupon is not active");
        if (c.getExpiresAt() != null && c.getExpiresAt().isBefore(LocalDate.now()))
            throw ApiException.bad("This coupon has expired");
        if (c.getUsageLimit() != null && c.getUsedCount() >= c.getUsageLimit())
            throw ApiException.bad("This coupon has reached its usage limit");
        if (subtotal.compareTo(c.getMinOrder()) < 0)
            throw ApiException.bad("Minimum order of ₹" + c.getMinOrder().stripTrailingZeros().toPlainString() + " required");
        if (c.isFirstOrderOnly() && orders.countByUser(user) > 0)
            throw ApiException.bad("This coupon is valid on your first order only");
        return c;
    }

    private BigDecimal discountOf(Coupon c, BigDecimal subtotal) {
        BigDecimal d = c.getDiscountType() == DiscountType.PERCENT
                ? subtotal.multiply(c.getDiscountValue()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                : c.getDiscountValue();
        if (c.getMaxDiscount() != null && d.compareTo(c.getMaxDiscount()) > 0) d = c.getMaxDiscount();
        return d.min(subtotal).setScale(2, RoundingMode.HALF_UP);
    }
}
