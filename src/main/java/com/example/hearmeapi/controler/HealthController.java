package com.example.hearmeapi.controler;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController // Indica que esta clase es un controlador REST
@RequestMapping("/api") // Todas las rutas de este controlador empezarán con /api
public class HealthController {

    // Mapea peticiones GET a /api/health
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> healthCheck() {
        Map<String, String> response = new HashMap<>();
        response.put("status", "ok");
        response.put("message", "HearMe API (Java/Spring Boot) está funcionando!");
        return ResponseEntity.ok(response); // Devuelve un JSON con status 200 OK
    }
}