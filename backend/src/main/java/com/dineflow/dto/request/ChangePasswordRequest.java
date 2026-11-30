package com.dineflow.dto.request;

import jakarta.validation.constraints.*;

public record ChangePasswordRequest(@NotBlank String currentPassword,
                                    @NotBlank @Size(min = 6, message = "must be at least 6 characters") String newPassword) {}
