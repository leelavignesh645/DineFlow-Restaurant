package com.dineflow.dto.request;

import com.dineflow.enums.*;
import jakarta.validation.constraints.NotNull;

public record PlaceOrderRequest(
        @NotNull OrderType orderType,
        PaymentMethod paymentMethod,
        String address,
        String couponCode) {}
