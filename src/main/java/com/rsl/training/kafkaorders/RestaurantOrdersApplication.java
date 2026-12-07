package com.rsl.training.kafkaorders;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class RestaurantOrdersApplication {
    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(RestaurantOrdersApplication.class, args);
        if ("producer".equals(context.getEnvironment().getProperty("app.mode"))) {
            SpringApplication.exit(context);
        }
    }
}