package com.food.expiring;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.food.expiring.mapper")
@EnableScheduling
public class ExpiringFoodApplication {
    public static void main(String[] args) {
        SpringApplication.run(ExpiringFoodApplication.class, args);
    }
}
