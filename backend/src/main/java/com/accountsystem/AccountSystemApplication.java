package com.accountsystem;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.accountsystem.mapper")
public class AccountSystemApplication {
    public static void main(String[] args) {
        SpringApplication.run(AccountSystemApplication.class, args);
    }
}
