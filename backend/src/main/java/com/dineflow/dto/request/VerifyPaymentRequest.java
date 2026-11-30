package com.dineflow.dto.request;

import jakarta.validation.constraints.*;

public record VerifyPaymentRequest(@NotNull Long orderId, @NotBlank String razorpayOrderId,
                                   @NotBlank String razorpayPaymentId, @NotBlank String razorpaySignature) {}
