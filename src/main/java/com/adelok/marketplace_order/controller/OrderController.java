package com.adelok.marketplace_order.controller;

import com.adelok.marketplace_order.dto.CreateOrderRequest;
import com.adelok.marketplace_order.dto.OrderHistoryResponse;
import com.adelok.marketplace_order.dto.SellOrderRequest;
import com.adelok.marketplace_order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/orders")
public class OrderController {
    private final OrderService orderService;

    @PostMapping("/buy")
    public ResponseEntity<Void> buy(
            @RequestBody CreateOrderRequest request,
            @AuthenticationPrincipal String tokenUserId) {
        if (!request.buyerId().toString().equals(tokenUserId)) throw new RuntimeException("Access Denied");
        orderService.buy(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/sell")
    public ResponseEntity<Void> sell(
            @RequestBody SellOrderRequest request,
            @AuthenticationPrincipal String userId) {
        orderService.sell(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/buy-multiple")
    public ResponseEntity<Void> buyMultiple(
            @RequestBody List<UUID> listingIds,
            @AuthenticationPrincipal String userId) {
        orderService.buyMultiple(listingIds, UUID.fromString(userId));
        return ResponseEntity.ok().build();
    }

    @GetMapping("/history")
    public ResponseEntity<List<OrderHistoryResponse>> history(@AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(orderService.getHistory(UUID.fromString(userId)));
    }
}
