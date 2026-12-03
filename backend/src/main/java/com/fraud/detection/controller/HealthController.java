package com.fraud.detection.controller;

import com.fraud.detection.client.FlaskMLClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;
    private final FlaskMLClient flaskMLClient;
    private final String flaskBaseUrl;

    public HealthController(JdbcTemplate jdbcTemplate, FlaskMLClient flaskMLClient,
                            @Value("${flask.base-url}") String flaskBaseUrl) {
        this.jdbcTemplate = jdbcTemplate;
        this.flaskMLClient = flaskMLClient;
        this.flaskBaseUrl = flaskBaseUrl;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("database", databaseStatus());
        body.put("mlService", flaskMLClient.isHealthy() ? "CONNECTED" : "NOT CONNECTED");
        body.put("flaskBaseUrl", flaskBaseUrl);
        return body;
    }

    private String databaseStatus() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return result != null && result == 1 ? "CONNECTED" : "NOT CONNECTED";
        } catch (Exception ex) {
            return "NOT CONNECTED: " + ex.getMessage();
        }
    }
}
