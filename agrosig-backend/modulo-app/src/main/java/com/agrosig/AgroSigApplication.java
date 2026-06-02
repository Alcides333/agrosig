package com.agrosig;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.agrosig")
public class AgroSigApplication {
    public static void main(String[] args) {
        SpringApplication.run(AgroSigApplication.class, args);
    }
}
