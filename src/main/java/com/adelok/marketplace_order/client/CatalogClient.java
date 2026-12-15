package com.adelok.marketplace_order.client;

import com.adelok.marketplace_order.dto.SkinInfoResponse;
import com.adelok.marketplace_order.dto.UserItemInfoResponse;
import com.adelok.marketplace_order.dto.listing.ListingResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.UUID;

@FeignClient(name = "marketplace-catalog")
public interface CatalogClient {

    @GetMapping("/items/{id}")
    ListingResponse getListing(@PathVariable("id") UUID id);

    @PostMapping("/items/{id}/sold")
    void markAsSold(@PathVariable("id") UUID id, @RequestParam("buyerId") UUID buyerId);

    @PostMapping("/items/{id}/reserve")
    void markAsReserved(@PathVariable("id") UUID id);

    @PostMapping("/items/{id}/cancel")
    void cancelReservation(@PathVariable("id") UUID id);

    @PostMapping("/items/sell-to-system")
    BigDecimal sellToSystem(@RequestParam("userItemId") UUID userItemId,
                            @RequestParam("sellerId") UUID sellerId);

    @GetMapping("/items/user-item/{id}")
    UserItemInfoResponse getUserItemInfo(@PathVariable("id") UUID id);

    @GetMapping("/items/skin/{id}")
    SkinInfoResponse getSkinInfo(@PathVariable("id") UUID id);
}