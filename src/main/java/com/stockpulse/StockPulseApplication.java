package com.stockpulse;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/** Spring Boot entry point for the StockPulse API and asynchronous workers. */
@SpringBootApplication
@EnableAsync
public class StockPulseApplication {

    /** Starts the StockPulse application. */
    public static void main(String[] args) {
        SpringApplication.run(StockPulseApplication.class, args);
    }
}