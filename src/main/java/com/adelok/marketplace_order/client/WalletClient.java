package com.adelok.marketplace_order.client;

import com.adelok.marketplace_order.dto.wallet.DepositRequest;
import com.adelok.marketplace_order.dto.wallet.WithdrawRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "marketplace-wallet")
public interface WalletClient {

    @PostMapping("/user/deposit")
    void deposit(@RequestBody DepositRequest request);

    @PostMapping("/user/withdraw")
    void withdraw(@RequestBody WithdrawRequest request);
}
