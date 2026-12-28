package com.example.user.controller;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class VersionController {
    @Value("${APP_VERSION:1.0}")
    private String version;

    @GetMapping("/version")
    public Map<String, String> version() {
        return Map.of("version", version);
    }

    @GetMapping("/demo/rollback")
    public Map<String, String> simulate() {
        if ("1.1".equals(version)) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Simulation TP17");
        }
        return version();
    }
}
