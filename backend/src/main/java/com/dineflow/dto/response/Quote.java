package com.dineflow.dto.response;

import java.math.BigDecimal;

public record Quote(BigDecimal subtotal, BigDecimal discount, BigDecimal tax, BigDecimal deliveryFee,
                    BigDecimal total, String couponCode, String couponMessage) {}
