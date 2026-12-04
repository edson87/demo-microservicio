package com.microservice.api_gatewat.security;

import com.microservice.api_gatewat.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Filtro global del Gateway.
 *
 * Regla:
 *   - Las rutas /auth/** son publicas (login).
 *   - Cualquier ruta /api/** exige la cabecera:
 *         Authorization: Bearer <token>
 *   - Si el token falta, esta vencido o la firma no es valida -> 401.
 *   - Si es valido, agrega X-Auth-User y X-Auth-Role para que el
 *     microservicio sepa quien hizo la peticion.
 */
@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private static final String PROTECTED_PREFIX = "/api/";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String USER_HEADER = "X-Auth-User";
    private static final String ROLE_HEADER = "X-Auth-Role";

    private final JwtProperties properties;
    private final JwtParser parser;

    public JwtAuthenticationFilter(JwtProperties properties) {
        this.properties = properties;

        byte[] secretBytes = properties.getSecret() == null
                ? new byte[0]
                : properties.getSecret().getBytes(StandardCharsets.UTF_8);

        if (secretBytes.length < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret debe tener al menos 32 caracteres para validar HS256");
        }

        SecretKey key = Keys.hmacShaKeyFor(secretBytes);
        this.parser = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(properties.getIssuer())
                .build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();

        // Las rutas que no son /api/** (login, index.html, css, js) pasan sin token.
        if (!path.startsWith(PROTECTED_PREFIX)) {
            return chain.filter(exchange);
        }

        // El preflight de CORS nunca lleva Authorization.
        if (request.getMethod() == HttpMethod.OPTIONS) {
            return chain.filter(exchange);
        }

        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            log.warn("Peticion rechazada sin token: {} {}", request.getMethod(), path);
            return unauthorized(exchange, "Falta el token. Envia el header Authorization: Bearer <token>");
        }

        String token = authorization.substring(BEARER_PREFIX.length()).trim();

        try {
            Claims claims = parser.parseSignedClaims(token).getPayload();
            String username = claims.getSubject();
            String role = claims.get("role", String.class);

            if (username == null || username.isBlank()) {
                return unauthorized(exchange, "El token no contiene un usuario valido");
            }

            log.info("Token valido para '{}' en {} {}", username, request.getMethod(), path);

            ServerHttpRequest authenticatedRequest = request.mutate()
                    .headers(headers -> {
                        // Evita que un cliente falsifique estos headers.
                        headers.set(USER_HEADER, username);
                        headers.set(ROLE_HEADER, role == null ? "USER" : role);
                    })
                    .build();

            return chain.filter(exchange.mutate().request(authenticatedRequest).build());

        } catch (ExpiredJwtException ex) {
            log.warn("Token vencido en {} {}", request.getMethod(), path);
            return unauthorized(exchange, "El token expiro. Inicia sesion nuevamente");

        } catch (JwtException | IllegalArgumentException ex) {
            log.warn("Token invalido en {} {}: {}", request.getMethod(), path, ex.getMessage());
            return unauthorized(exchange, "Token invalido o firma incorrecta");
        }
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();

        if (response.isCommitted()) {
            return response.setComplete();
        }

        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");

        String body = "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"" + message + "\"}";
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);

        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }

    @Override
    public int getOrder() {
        // Antes de los filtros de enrutamiento del Gateway.
        return -1;
    }
}
