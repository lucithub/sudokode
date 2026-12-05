package com.sudokode;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@SpringBootApplication
@EnableCaching
public class SudokodeApplication {

    public static void main(String[] args) {
        SpringApplication.run(SudokodeApplication.class, args);
    }
}
