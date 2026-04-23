package com.example.dorisdemo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(exclude = {
        org.springframework.boot.autoconfigure.sql.init.SqlInitializationAutoConfiguration.class
})
public class DorisDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(DorisDemoApplication.class, args);
    }

}
