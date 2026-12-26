package com.edumanage.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import com.edumanage.service.DatabaseBackupScheduler;

@SpringBootApplication
public class WebApiApplication {
    public static void main(String[] args) {
        DatabaseBackupScheduler.start();
        SpringApplication.run(WebApiApplication.class, args);
    }
}
