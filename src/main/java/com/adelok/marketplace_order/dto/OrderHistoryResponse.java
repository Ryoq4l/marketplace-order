package com.adelok.marketplace_order.dto;

import com.adelok.marketplace_order.entity.enumerated.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderHistoryResponse(
        UUID id,
        BigDecimal price,
        OrderStatus status,
        String role,
        String itemName,
        String itemImage,
        String itemRarity,
        LocalDateTime createdAt
) {
}
