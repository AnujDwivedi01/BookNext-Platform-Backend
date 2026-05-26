package com.booknext.order;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
@EnableDiscoveryClient
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }

    /**
     * Plain RestTemplate — NOT @LoadBalanced.
     * We call notification-service directly on localhost:8088
     * so Eureka name resolution is not needed here.
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}