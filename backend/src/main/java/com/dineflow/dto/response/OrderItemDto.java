package com.dineflow.dto.response;

import java.math.BigDecimal;

public record OrderItemDto(String foodName, BigDecimal price, int quantity) {}
