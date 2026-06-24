package dev.apigateway.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;

@Configuration
public class RoutesComponent {

    @Value("${service.auth.url:http://localhost:8081}")
    private String authServiceUrl;

    @Value("${service.chat.url:http://localhost:8082}")
    private String chatServiceUrl;

    @Value("${service.chat.ws.url:ws://localhost:8082}")
    private String chatWsUrl;

    @Value("${service.message.url:http://localhost:8083}")
    private String messageServiceUrl;

    @Value("${service.notification.url:http://localhost:8085}")
    private String notificationServiceUrl;

    @Bean
    @Primary
    public RedisRateLimiter redisRateLimiter() {
        return new RedisRateLimiter(200, 200, 1);
    }

    @Bean
    public RedisRateLimiter authRateLimiter() {
        return new RedisRateLimiter(1000, 1000, 1);
    }

    @Bean
    public RedisRateLimiter chatRateLimiter() {
        return new RedisRateLimiter(5, 10, 1);
    }

    @Bean
    public KeyResolver ipKeyResolver() {
        return exchange -> {
            String xForwardedFor = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
            if (xForwardedFor != null) return Mono.just(xForwardedFor.split(",")[0]);
            InetSocketAddress remoteAddress = exchange.getRequest().getRemoteAddress();
            if (remoteAddress == null) return Mono.empty();
            return Mono.just(remoteAddress.getAddress().getHostAddress());
        };
    }

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // WebRTC call signaling: high-frequency (ICE candidates) — must NOT be rate limited.
                // Declared before chat_service so it wins for /chat/call/**.
                .route("chat_call_signal", r -> r
                        .path("/chat/call/**")
                        .uri(chatServiceUrl))
                .route("auth_service", r -> r
                        .path("/auth/**")
                        .filters(f -> f.requestRateLimiter(c -> c
                                .setRateLimiter(authRateLimiter())
                                .setKeyResolver(ipKeyResolver())))
                        .uri(authServiceUrl))
                .route("chat_service", r -> r
                        .path("/chat/**", "/redis/**")
                        .filters(f -> f.requestRateLimiter(c -> c
                                .setRateLimiter(chatRateLimiter())
                                .setKeyResolver(ipKeyResolver())))
                        .uri(chatServiceUrl))
                .route("auth_images", r -> r
                        .path("/images/**")
                        .uri(authServiceUrl))
                .route("message_service", r -> r
                        .path("/messages/**")
                        .uri(messageServiceUrl))
                .route("notification_service", r -> r
                        .path("/notifications/**")
                        .uri(notificationServiceUrl))
                .route("websocket_chat_service", r -> r
                        .path("/ws/**")
                        .uri(chatWsUrl))
                .build();
    }

    @Bean
    public CorsWebFilter corsWebFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.addAllowedOriginPattern("*");
        config.addAllowedMethod("*");
        config.addAllowedHeader("*");
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsWebFilter(source);
    }
}
