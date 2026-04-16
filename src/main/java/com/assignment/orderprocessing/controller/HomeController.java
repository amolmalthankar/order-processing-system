package com.assignment.orderprocessing.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HomeController {

    @GetMapping("/")
    public Map<String, Object> home() {
        return Map.of(
                "service", "order-processing-system",
                "status", "UP",
                "apiBasePath", "/api/v1/orders"
        );
    }
}
