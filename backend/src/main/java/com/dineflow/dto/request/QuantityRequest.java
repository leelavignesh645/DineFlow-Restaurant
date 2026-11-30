package com.dineflow.dto.request;

import jakarta.validation.constraints.*;

public record QuantityRequest(@Min(1) @Max(20) int quantity) {}
