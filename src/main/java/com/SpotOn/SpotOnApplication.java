package com.SpotOn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SpotOnApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpotOnApplication.class, args);
    }
}
