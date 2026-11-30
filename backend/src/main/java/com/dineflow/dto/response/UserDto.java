package com.dineflow.dto.response;

import com.dineflow.entity.User;
import com.dineflow.enums.Role;
import java.time.LocalDateTime;

public record UserDto(Long id, String name, String email, Role role, boolean blocked,
                      LocalDateTime createdAt, boolean emailVerified) {
    public static UserDto of(User u) {
        return new UserDto(u.getId(), u.getName(), u.getEmail(), u.getRole(), u.isBlocked(),
                u.getCreatedAt(), u.isEmailVerified());
    }
}
