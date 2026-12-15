package com.adelok.marketplace_order.service;

import com.adelok.marketplace_order.client.CatalogClient;
import com.adelok.marketplace_order.client.WalletClient;
import com.adelok.marketplace_order.dto.CreateOrderRequest;
import com.adelok.marketplace_order.dto.OrderHistoryResponse;
import com.adelok.marketplace_order.dto.SellOrderRequest;
import com.adelok.marketplace_order.dto.SkinInfoResponse;
import com.adelok.marketplace_order.dto.UserItemInfoResponse;
import com.adelok.marketplace_order.dto.listing.ListingResponse;
import com.adelok.marketplace_order.dto.wallet.*;
import com.adelok.marketplace_order.entity.Order;
import com.adelok.marketplace_order.entity.enumerated.OrderStatus;
import com.adelok.marketplace_order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {
    @Value("${app.trade-protection-minutes}")
    long tradeProtectionMinutes;
    @Value("${app.mock-seller-id}")
    UUID sellerId;
    private final OrderRepository orderRepository;
    private final WalletClient walletClient;
    private final CatalogClient catalogClient;

    @Transactional
    public void buy(CreateOrderRequest request) {
        ListingResponse listing = catalogClient.getListing(request.listingId());

        if (!listing.status().equals("AVAILABLE")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Listing is not available");
        }

        String itemName = listing.skin() != null ? listing.skin().name() : null;
        String itemImage = listing.skin() != null ? listing.skin().image_url() : null;
        String itemRarity = listing.skin() != null ? listing.skin().rarity() : null;
        String itemWeapon = listing.skin() != null ? listing.skin().weapon() : null;

        Order order = Order.builder()
                .sellerId(sellerId)
                .buyerId(request.buyerId())
                .listingId(request.listingId())
                .price(listing.price())
                .skinId(listing.skin().id())
                .itemName(itemName)
                .itemImage(itemImage)
                .itemRarity(itemRarity)
                .itemWeapon(itemWeapon)
                .status(OrderStatus.COMPLETED)
                .build();
        orderRepository.save(order);
        catalogClient.markAsReserved(request.listingId());
        catalogClient.markAsSold(request.listingId(), request.buyerId());

        try {
            WithdrawRequest withdrawRequest = new WithdrawRequest(
                    listing.price(),
                    order.getId(),
                    "Bought item"
            );
            walletClient.withdraw(withdrawRequest);
            log.info("Money withdrawn for order {}", order.getId());
        } catch (Exception e) {
            log.error("Failed to withdraw money for order {}. Item already transferred.", order.getId(), e);
        }
    }

    @Transactional
    public void sell(SellOrderRequest request) {

        BigDecimal buyoutPrice = catalogClient.sellToSystem(request.userItemId(), request.sellerId());

        UserItemInfoResponse itemInfo = null;
        try {
            itemInfo = catalogClient.getUserItemInfo(request.userItemId());
        } catch (Exception e) {
            log.warn("Failed to load item info for user item {}", request.userItemId(), e);
        }

        Order order = Order.builder()
                .sellerId(request.sellerId())
                .buyerId(sellerId)
                .price(buyoutPrice)
                .itemName(itemInfo != null ? itemInfo.name() : null)
                .itemImage(itemInfo != null ? itemInfo.imageUrl() : null)
                .itemRarity(itemInfo != null ? itemInfo.rarity() : null)
                .itemWeapon(itemInfo != null ? itemInfo.weapon() : null)
                .status(OrderStatus.COMPLETED)
                .build();
        orderRepository.save(order);

        try {
            DepositRequest depositRequest = new DepositRequest(
                    buyoutPrice,
                    order.getId(),
                    "Sell to system"
            );
            walletClient.deposit(depositRequest);
            log.info("Money deposited for order {}", order.getId());
        } catch (Exception e) {
            log.error("Failed to deposit money for order {}. Item already sold to system.", order.getId(), e);
        }
    }

    @Transactional
    public void buyMultiple(List<UUID> listingIds, UUID buyerId) {
        BigDecimal totalPrice = BigDecimal.ZERO;

        for (UUID listingId : listingIds) {
            ListingResponse listing = catalogClient.getListing(listingId);

            if (!listing.status().equals("AVAILABLE")) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Listing " + listingId + " is not available");
            }

            Order order = Order.builder()
                    .sellerId(sellerId)
                    .buyerId(buyerId)
                    .listingId(listingId)
                    .price(listing.price())
                    .skinId(listing.skin().id())
                    .itemName(listing.skin() != null ? listing.skin().name() : null)
                    .itemImage(listing.skin() != null ? listing.skin().image_url() : null)
                    .itemRarity(listing.skin() != null ? listing.skin().rarity() : null)
                    .itemWeapon(listing.skin() != null ? listing.skin().weapon() : null)
                    .status(OrderStatus.COMPLETED)
                    .build();
            orderRepository.save(order);

            catalogClient.markAsReserved(listingId);
            catalogClient.markAsSold(listingId, buyerId);

            totalPrice = totalPrice.add(listing.price());
        }

        try {
            WithdrawRequest withdrawRequest = new WithdrawRequest(
                    totalPrice,
                    listingIds.get(0),
                    "Buy multiple items"
            );
            walletClient.withdraw(withdrawRequest);
            log.info("Money withdrawn for {} items, total: {}", listingIds.size(), totalPrice);
        } catch (Exception e) {
            log.error("Failed to withdraw money for buyer {}. Items already transferred.", buyerId, e);
        }
    }

    @Transactional(readOnly = true)
    public List<OrderHistoryResponse> getHistory(UUID userId) {
        List<Order> orders = orderRepository.findTop50ByBuyerIdOrSellerIdOrderByCreatedAtDesc(userId, userId);
        return orders.stream().map(order -> {
            String role = userId.equals(order.getBuyerId()) ? "BUY" : "SELL";
            String itemName = order.getItemName();
            String itemImage = order.getItemImage();
            String itemRarity = order.getItemRarity();
            String itemWeapon = order.getItemWeapon();

            if (itemName == null && order.getListingId() != null) {
                try {
                    ListingResponse listing = catalogClient.getListing(order.getListingId());
                    if (listing != null && listing.skin() != null) {
                        itemName = listing.skin().name();
                        itemImage = listing.skin().image_url();
                        itemRarity = listing.skin().rarity();
                        itemWeapon = listing.skin().weapon();
                    }
                } catch (Exception e) {
                    log.warn("Failed to load listing {} for order history", order.getListingId());
                }
            }

            if (itemName == null && order.getSkinId() != null) {
                try {
                    SkinInfoResponse skin = catalogClient.getSkinInfo(order.getSkinId());
                    if (skin != null) {
                        itemName = skin.name();
                        itemImage = skin.imageUrl();
                        itemRarity = skin.rarity();
                        itemWeapon = skin.weapon();
                    }
                } catch (Exception e) {
                    log.warn("Failed to load skin {} for order history", order.getSkinId());
                }
            }

            return new OrderHistoryResponse(
                    order.getId(),
                    order.getListingId(),
                    order.getSkinId(),
                    order.getPrice(),
                    order.getStatus(),
                    role,
                    order.getBuyerId(),
                    order.getSellerId(),
                    itemName,
                    itemImage,
                    itemRarity,
                    itemWeapon,
                    order.getCreatedAt()
            );
        }).toList();
    }
}
