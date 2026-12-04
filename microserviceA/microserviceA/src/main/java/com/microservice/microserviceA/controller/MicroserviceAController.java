package com.microservice.microserviceA.controller;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador sencillo del Microservicio A.
 *
 * Este servicio NO valida el token: confia en que el API Gateway ya lo hizo
 * antes de reenviar la peticion. Por eso solo deberia ser accesible desde
 * la red interna (en este demo escucha en localhost:8082).
 */
@RestController
public class MicroserviceAController {

    private final int port;

    public MicroserviceAController(@Value("${server.port:8082}") int port) {
        this.port = port;
    }

    /**
     * GET /  (a traves del gateway: GET /api/microserviceA)
     * Respuesta de texto plano: MICROSERVICIO A
     */
    @GetMapping(value = "/", produces = MediaType.TEXT_PLAIN_VALUE)
    public String hello() {
        return "MICROSERVICIO A";
    }

    /**
     * GET /info (a traves del gateway: GET /api/microserviceA/info)
     *
     * Devuelve informacion adicional y demuestra que el gateway agrego
     * los headers X-Auth-User y X-Auth-Role despues de validar el JWT.
     */
    @GetMapping(value = "/info", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> info(
            @RequestHeader(value = "X-Auth-User", required = false) String user,
            @RequestHeader(value = "X-Auth-Role", required = false) String role) {

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("service", "microserviceA");
        response.put("message", "MICROSERVICIO A");
        response.put("port", port);
        response.put("authenticatedUser", user != null ? user : "desconocido");
        response.put("role", role != null ? role : "desconocido");
        response.put("timestamp", Instant.now().toString());
        response.put("note", "X-Auth-User y X-Auth-Role los agrega el API Gateway al validar el JWT");
        return response;
    }
}
