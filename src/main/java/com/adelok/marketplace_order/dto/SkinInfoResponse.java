package com.adelok.marketplace_order.dto;

import java.util.UUID;

public record SkinInfoResponse(
        UUID id,
        String name,
        String imageUrl,
        String rarity,
        String weapon
) {
}
