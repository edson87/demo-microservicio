package com.microservice.api_gatewat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ApiGatewatApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewatApplication.class, args);
    }

}
