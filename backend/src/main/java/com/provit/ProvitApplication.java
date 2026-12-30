package com.provit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ProvitApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProvitApplication.class, args);
    }
}
