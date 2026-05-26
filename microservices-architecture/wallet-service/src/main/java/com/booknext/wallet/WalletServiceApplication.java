package com.booknext.wallet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
@EnableDiscoveryClient
public class WalletServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(WalletServiceApplication.class, args);
    }

    /**
     * Plain RestTemplate — calls notification-service directly on localhost:8088.
     * Not @LoadBalanced since we use a direct port URL.
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}