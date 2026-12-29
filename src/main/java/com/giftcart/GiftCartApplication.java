package com.giftcart;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class GiftCartApplication {

    public static void main(String[] args) {
        SpringApplication.run(GiftCartApplication.class, args);
    }
}
