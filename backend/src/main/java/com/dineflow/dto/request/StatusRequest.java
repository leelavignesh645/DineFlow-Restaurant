package com.dineflow.dto.request;

import com.dineflow.enums.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull OrderStatus status) {}
