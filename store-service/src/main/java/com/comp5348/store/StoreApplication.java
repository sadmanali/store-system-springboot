package com.comp5348.store;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
public class StoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(StoreApplication.class, args);
        System.out.println("\n==============================================");
        System.out.println("🚀 Store Service is RUNNING!");
        System.out.println("==============================================");
        System.out.println("📍 API: http://localhost:8090");
        System.out.println("💚 Health: http://localhost:8090/actuator/health");
        System.out.println("==============================================\n");
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
    
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}