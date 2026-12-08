package com.api_gateway.api_gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("ms-user-auth", r -> r
                        .path("/auth/**")
                        .uri("http://ms-user:8082"))
                .route("ms-location", r -> r
                        .path("/location/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("http://ms-location:8081"))
                .route("ms-user", r -> r
                        .path("/user/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("http://ms-user:8082"))
                .build();
    }
}
