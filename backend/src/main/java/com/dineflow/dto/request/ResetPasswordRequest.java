package com.dineflow.dto.request;

import jakarta.validation.constraints.*;

public record ResetPasswordRequest(@NotBlank String token,
                                   @NotBlank @Size(min = 6, message = "must be at least 6 characters") String password) {}
