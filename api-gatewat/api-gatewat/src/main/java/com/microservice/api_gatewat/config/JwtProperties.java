package com.microservice.api_gatewat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades leidas de application.yml.
 *
 * El secreto y el issuer deben coincidir con los del proyecto Login.
 */
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    private String secret;
    private String issuer = "login-service";

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }
}
