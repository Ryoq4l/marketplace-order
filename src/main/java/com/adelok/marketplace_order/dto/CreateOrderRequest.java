package com.adelok.marketplace_order.dto;

import java.util.UUID;

public record CreateOrderRequest(
        UUID listingId,
        UUID buyerId
) {
}
