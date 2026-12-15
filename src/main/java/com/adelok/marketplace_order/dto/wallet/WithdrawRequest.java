package com.adelok.marketplace_order.dto.wallet;

import java.math.BigDecimal;
import java.util.UUID;

public record WithdrawRequest(
        BigDecimal amount,
        UUID dealId,
        String description
) {
}
