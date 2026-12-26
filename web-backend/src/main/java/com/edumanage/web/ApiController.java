package com.edumanage.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ApiController {
    @GetMapping("/health")
    public Health health() {
        return new Health("ok", "EduManager Java API");
    }

    public record Health(String status, String service) {}
}
