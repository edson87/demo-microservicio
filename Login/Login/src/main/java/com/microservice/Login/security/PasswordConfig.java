package com.microservice.Login.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Solo registramos el encriptador de contrasenas.
 *
 * No usamos spring-boot-starter-security completo porque este servicio
 * no protege endpoints: su unica responsabilidad es autenticar y emitir
 * el token. La validacion del token la hace el API Gateway.
 */
@Configuration
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
