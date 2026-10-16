package com.papertrade.api;

import com.papertrade.api.config.PaperTradeProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(PaperTradeProperties.class)
public class PaperTradeApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaperTradeApiApplication.class, args);
    }
}
