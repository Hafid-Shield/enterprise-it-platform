package com.enterpriseit.company;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@org.springframework.scheduling.annotation.EnableScheduling
public class CompanyEmployeeApplication {
    public static void main(String[] args) {
        SpringApplication.run(CompanyEmployeeApplication.class, args);
    }
}
