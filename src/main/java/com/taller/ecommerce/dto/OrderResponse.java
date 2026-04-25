package com.taller.ecommerce.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;


public record OrderResponse(
        Long id,
        Long userId,
        String username,
        String status,
        BigDecimal total,
        List<OrderItemResponse> items,
        LocalDateTime createdAt
) {
}
