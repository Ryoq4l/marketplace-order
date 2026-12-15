package com.adelok.marketplace_order.dto;

import java.util.UUID;

public record UserItemInfoResponse(
        UUID userItemId,
        String name,
        String imageUrl,
        String rarity,
        String weapon
) {
}
