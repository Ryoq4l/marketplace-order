package com.adelok.marketplace_order.dto.listing;

import java.util.UUID;

public record SkinResponse(
        UUID id,
        String name,
        String weapon,
        String image_url,
        String rarity
) {}
