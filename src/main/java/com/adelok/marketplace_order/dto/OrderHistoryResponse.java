package com.adelok.marketplace_order.dto;

import com.adelok.marketplace_order.entity.enumerated.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderHistoryResponse(
        UUID id,
        UUID listingId,
        UUID skinId,
        BigDecimal price,
        OrderStatus status,
        String role,
        UUID buyerId,
        UUID sellerId,
        String itemName,
        String itemImage,
        String itemRarity,
        String itemWeapon,
        LocalDateTime createdAt
) {
}
