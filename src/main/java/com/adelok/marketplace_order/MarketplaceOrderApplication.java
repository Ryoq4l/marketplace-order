package com.adelok.marketplace_order;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.ComponentScan;

@ComponentScan(basePackages = {"com.adelok.marketplace_order", "org.adelok.common"})
@SpringBootApplication
@EnableFeignClients
public class MarketplaceOrderApplication {

	public static void main(String[] args) {
		SpringApplication.run(MarketplaceOrderApplication.class, args);
	}

}
