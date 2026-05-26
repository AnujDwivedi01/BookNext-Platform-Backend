package com.booknext.wishlist;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
@EnableDiscoveryClient
public class WishlistServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(WishlistServiceApplication.class, args);
    }

    /**
     * RestTemplate bean for calling cart-service and book-service
     * when moving wishlist items to cart or validating book existence.
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}