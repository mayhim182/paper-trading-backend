package com.papertrade.api;

import com.papertrade.api.config.PaperTradeProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableConfigurationProperties(PaperTradeProperties.class)
@EnableScheduling
public class PaperTradeApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaperTradeApiApplication.class, args);
    }
}
