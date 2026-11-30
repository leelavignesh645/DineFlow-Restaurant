package com.dineflow.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ProfileRequest(@NotBlank String name) {}
