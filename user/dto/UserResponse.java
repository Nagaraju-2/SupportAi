package com.tms.demo.user.dto;

import java.time.LocalDateTime;
import java.util.Set;

public record UserResponse(
        Long id,
        String name,
        String email,
        String profilePicture,
        boolean active,
        Set<String> roles,
        LocalDateTime createdAt
) {
}