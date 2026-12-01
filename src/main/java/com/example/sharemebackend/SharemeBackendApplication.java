package com.example.sharemebackend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;


@SpringBootApplication
@EnableScheduling
public class SharemeBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(SharemeBackendApplication.class, args);
    }

}
