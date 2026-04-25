package com.taller.ecommerce.dto;

import java.time.LocalDateTime;


public record UserResponse(
        Long id,
        String username,
        String email,
        String role,
        Boolean active,
        LocalDateTime createdAt
) {
}
