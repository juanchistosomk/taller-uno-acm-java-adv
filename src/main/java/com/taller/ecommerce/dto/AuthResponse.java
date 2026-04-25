package com.taller.ecommerce.dto;


public record AuthResponse(
        String token,
        String username,
        String role
) {
}
