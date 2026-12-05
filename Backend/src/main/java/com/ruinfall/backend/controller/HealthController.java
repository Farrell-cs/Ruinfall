package com.ruinfall.backend.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class HealthController {

    @GetMapping("/health")
    public Map<String, Object> healthCheck() {
        Map<String, Object> map = new HashMap<>();
        map.put("status", "UP");
        map.put("message", "Ruinfall Backend is running");
        map.put("timestamp", System.currentTimeMillis());
        return map;
    }

    @GetMapping("/info")
    public Map<String, Object> appInfo() {
        Map<String, Object> main = new HashMap<>();
        main.put("appName", "Ruinfall Backend");
        main.put("version", "1.0.0");
        main.put("description", "Account & Speedrun Leaderboard Backend for Ruinfall");

        Map<String, String> endpoints = new HashMap<>();
        endpoints.put("health", "/api/health");
        endpoints.put("register", "/api/auth/register");
        endpoints.put("login", "/api/auth/login");
        endpoints.put("submit", "/api/leaderboard/submit");
        endpoints.put("leaderboard", "/api/leaderboard/{levelId}");
        main.put("endpoints", endpoints);

        return main;
    }
}
