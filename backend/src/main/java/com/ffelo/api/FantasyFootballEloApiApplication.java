package com.ffelo.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FantasyFootballEloApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(FantasyFootballEloApiApplication.class, args);
    }

}