package com.dineflow.service;

import com.dineflow.dto.response.Quote;
import com.dineflow.entity.*;
import com.dineflow.enums.*;
import com.dineflow.exception.ApiException;
import com.dineflow.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PricingServiceTest {
    @Mock CouponRepository coupons;
    @Mock OrderRepository orders;
    @InjectMocks PricingService pricing;

    private final User user = new User();

    private CartItem item(String price, int qty) {
        Food f = new Food();
        f.setPrice(new BigDecimal(price));
        CartItem c = new CartItem();
        c.setFood(f);
        c.setQuantity(qty);
        return c;
    }

    private Coupon coupon(DiscountType type, String value, String min, String max) {
        Coupon c = new Coupon();
        c.setCode("TEST");
        c.setDiscountType(type);
        c.setDiscountValue(new BigDecimal(value));
        c.setMinOrder(new BigDecimal(min));
        c.setMaxDiscount(max == null ? null : new BigDecimal(max));
        c.setExpiresAt(LocalDate.now().plusDays(5));
        return c;
    }

    private void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "expected " + expected + " but was " + actual);
    }

    @Test
    void deliveryBelow500PaysDeliveryFeeAndTax() {
        Quote q = pricing.quote(user, List.of(item("100", 2)), OrderType.DELIVERY, null, true);
        assertMoney("200", q.subtotal());
        assertMoney("10", q.tax());
        assertMoney("40", q.deliveryFee());
        assertMoney("250", q.total());
    }

    @Test
    void deliveryIsFreeAtOrAbove500() {
        Quote q = pricing.quote(user, List.of(item("250", 2)), OrderType.DELIVERY, null, true);
        assertMoney("0", q.deliveryFee());
        assertMoney("525", q.total());
    }

    @Test
    void takeawayNeverPaysDeliveryFee() {
        Quote q = pricing.quote(user, List.of(item("100", 1)), OrderType.TAKEAWAY, null, true);
        assertMoney("0", q.deliveryFee());
        assertMoney("105", q.total());
    }

    @Test
    void percentCouponIsCappedAtMaxDiscount() {
        when(coupons.findByCodeIgnoreCase("TEST")).thenReturn(Optional.of(coupon(DiscountType.PERCENT, "25", "0", "150")));
        Quote q = pricing.quote(user, List.of(item("500", 2)), OrderType.TAKEAWAY, "TEST", true);
        assertMoney("150", q.discount());
        assertEquals("TEST", q.couponCode());
    }

    @Test
    void fixedCouponReducesTotal() {
        when(coupons.findByCodeIgnoreCase("TEST")).thenReturn(Optional.of(coupon(DiscountType.FIXED, "50", "0", null)));
        Quote q = pricing.quote(user, List.of(item("300", 1)), OrderType.TAKEAWAY, "TEST", true);
        assertMoney("50", q.discount());
        assertMoney("262.5", q.total()); // (300 - 50) + 5% tax
    }

    @Test
    void strictModeRejectsCouponBelowMinimumOrder() {
        when(coupons.findByCodeIgnoreCase("TEST")).thenReturn(Optional.of(coupon(DiscountType.FIXED, "50", "299", null)));
        ApiException e = assertThrows(ApiException.class,
                () -> pricing.quote(user, List.of(item("100", 1)), OrderType.TAKEAWAY, "TEST", true));
        assertTrue(e.getMessage().contains("Minimum order"));
    }

    @Test
    void previewModeReportsProblemWithoutThrowing() {
        when(coupons.findByCodeIgnoreCase("TEST")).thenReturn(Optional.of(coupon(DiscountType.FIXED, "50", "299", null)));
        Quote q = pricing.quote(user, List.of(item("100", 1)), OrderType.TAKEAWAY, "TEST", false);
        assertMoney("0", q.discount());
        assertNull(q.couponCode());
        assertNotNull(q.couponMessage());
    }

    @Test
    void expiredCouponIsRejected() {
        Coupon c = coupon(DiscountType.FIXED, "50", "0", null);
        c.setExpiresAt(LocalDate.now().minusDays(1));
        when(coupons.findByCodeIgnoreCase("TEST")).thenReturn(Optional.of(c));
        ApiException e = assertThrows(ApiException.class,
                () -> pricing.quote(user, List.of(item("300", 1)), OrderType.TAKEAWAY, "TEST", true));
        assertTrue(e.getMessage().contains("expired"));
    }

    @Test
    void firstOrderCouponRejectedForReturningCustomer() {
        Coupon c = coupon(DiscountType.PERCENT, "20", "0", "120");
        c.setFirstOrderOnly(true);
        when(coupons.findByCodeIgnoreCase("TEST")).thenReturn(Optional.of(c));
        when(orders.countByUser(user)).thenReturn(2L);
        ApiException e = assertThrows(ApiException.class,
                () -> pricing.quote(user, List.of(item("300", 1)), OrderType.TAKEAWAY, "TEST", true));
        assertTrue(e.getMessage().contains("first order"));
    }

    @Test
    void inactiveCouponIsRejected() {
        Coupon c = coupon(DiscountType.FIXED, "50", "0", null);
        c.setActive(false);
        when(coupons.findByCodeIgnoreCase("TEST")).thenReturn(Optional.of(c));
        assertThrows(ApiException.class,
                () -> pricing.quote(user, List.of(item("300", 1)), OrderType.TAKEAWAY, "TEST", true));
    }
}
