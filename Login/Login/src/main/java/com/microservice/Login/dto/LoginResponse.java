package com.microservice.Login.dto;

/**
 * Respuesta del login cuando las credenciales son correctas.
 *
 * token       -> JWT que el frontend debe enviar al gateway
 * tokenType   -> siempre "Bearer"
 * expiresIn   -> segundos de vida del token
 */
public record LoginResponse(
        String token,
        String tokenType,
        String username,
        String role,
        long expiresIn) {
}
