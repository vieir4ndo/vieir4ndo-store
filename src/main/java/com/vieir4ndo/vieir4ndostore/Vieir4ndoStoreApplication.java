package com.vieir4ndo.vieir4ndostore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class Vieir4ndoStoreApplication {

    public static void main(String[] args) {
        SpringApplication.run(Vieir4ndoStoreApplication.class, args);
    }

}


