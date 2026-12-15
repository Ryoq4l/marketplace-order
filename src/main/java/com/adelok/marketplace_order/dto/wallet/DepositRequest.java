package com.adelok.marketplace_order.dto.wallet;

import java.math.BigDecimal;
import java.util.UUID;

public record DepositRequest(
        BigDecimal amount,
        UUID dealId,
        String description
) {
}
