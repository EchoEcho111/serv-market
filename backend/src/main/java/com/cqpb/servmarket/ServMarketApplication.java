package com.cqpb.servmarket;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ServMarketApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServMarketApplication.class, args);
    }
}
