package com.smarthealth.gateway.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Roteamento do ponto único de entrada (Especificação 2.3).
 * Endpoints internos (/internal/**) dos serviços nunca são expostos pelo gateway.
 */
@Configuration
@EnableConfigurationProperties(ServicesProperties.class)
public class GatewayRoutesConfig {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder, ServicesProperties services) {
        return builder.routes()
                .route("recommendations", r -> r.path("/api/v1/recommendations", "/api/v1/recommendations/**")
                        .uri(services.aiServiceUrl()))
                .route("auth", r -> r.path("/api/v1/auth/**")
                        .uri(services.userServiceUrl()))
                .route("users", r -> r.path("/api/v1/users/**")
                        .uri(services.userServiceUrl()))
                .build();
    }
}
