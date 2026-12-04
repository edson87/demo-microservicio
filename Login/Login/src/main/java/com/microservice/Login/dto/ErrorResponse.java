package com.microservice.Login.dto;

import java.time.Instant;

/**
 * Formato uniforme de error para que el frontend pueda mostrar el mensaje.
 */
public record ErrorResponse(
        int status,
        String error,
        String message,
        String path,
        Instant timestamp) {
}
