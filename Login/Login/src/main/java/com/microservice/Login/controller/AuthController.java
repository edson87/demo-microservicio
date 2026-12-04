package com.microservice.Login.controller;

import com.microservice.Login.dto.LoginRequest;
import com.microservice.Login.dto.LoginResponse;
import com.microservice.Login.service.AuthService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * POST /auth/login
     * Body: {"username":"admin","password":"admin123"}
     *
     * 200 -> devuelve el token JWT
     * 401 -> credenciales incorrectas
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /**
     * Endpoint de apoyo para comprobar que el servicio esta vivo.
     */
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of(
                "service", "login-service",
                "status", "UP");
    }
}
