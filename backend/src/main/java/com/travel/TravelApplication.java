package com.travel;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@MapperScan("com.travel.mapper")
@EnableScheduling
public class TravelApplication {
    public static void main(String[] args) {
        SpringApplication.run(TravelApplication.class, args);
        System.out.println("\n==============================================");
        System.out.println("  Smart Travel Assistant started on :8080/api ");
        System.out.println("  H2 console: http://localhost:8080/api/h2");
        System.out.println("==============================================\n");
    }
}
