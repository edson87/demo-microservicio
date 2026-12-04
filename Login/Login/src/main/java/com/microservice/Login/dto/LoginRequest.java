package com.microservice.Login.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Datos que envia el frontend al endpoint POST /auth/login.
 */
public record LoginRequest(
        @NotBlank(message = "El usuario es obligatorio") String username,
        @NotBlank(message = "La contrasena es obligatoria") String password) {
}
