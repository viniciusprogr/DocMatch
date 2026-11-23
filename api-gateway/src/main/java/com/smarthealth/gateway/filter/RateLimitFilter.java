package com.smarthealth.gateway.filter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Optional;

/**
 * Limitação de taxa (seção 2.3). A chave é o usuário autenticado ({@code X-User-Id},
 * definido pelo {@link UserContextFilter}) ou, sem autenticação, o IP do cliente.
 * <p>
 * Os contadores ficam em memória: com várias instâncias do gateway o limite vale por
 * instância. Para limite global, trocar por um backend compartilhado (ex.: Redis).
 */
@Component
@EnableConfigurationProperties(RateLimitProperties.class)
public class RateLimitFilter implements GlobalFilter, Ordered {

    private static final String BODY = """
            {"title":"Muitas requisições","status":429,"detail":"Limite de requisições atingido. Tente novamente em instantes."}""";

    private final RateLimitProperties properties;
    private final Cache<String, TokenBucket> buckets;

    public RateLimitFilter(RateLimitProperties properties) {
        this.properties = properties;
        this.buckets = Caffeine.newBuilder()
                .expireAfterAccess(properties.refillPeriod().plus(Duration.ofMinutes(5)))
                .maximumSize(100_000)
                .build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!properties.enabled()) {
            return chain.filter(exchange);
        }
        long now = System.nanoTime();
        TokenBucket bucket = buckets.get(clientKey(exchange),
                key -> new TokenBucket(properties.capacity(), properties.refillPeriod(), now));
        long remaining = bucket.tryConsume(now);
        ServerHttpResponse response = exchange.getResponse();
        if (remaining >= 0) {
            response.getHeaders().set("X-RateLimit-Remaining", Long.toString(remaining));
            return chain.filter(exchange);
        }
        response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        response.getHeaders().set("Retry-After", Long.toString(bucket.secondsUntilNextToken(now)));
        response.getHeaders().set("X-RateLimit-Remaining", "0");
        response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        DataBuffer body = response.bufferFactory().wrap(BODY.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(body));
    }

    private static String clientKey(ServerWebExchange exchange) {
        String userId = exchange.getRequest().getHeaders().getFirst(UserContextFilter.USER_ID_HEADER);
        if (userId != null) {
            return "user:" + userId;
        }
        return "ip:" + Optional.ofNullable(exchange.getRequest().getRemoteAddress())
                .map(InetSocketAddress::getAddress)
                .map(address -> address.getHostAddress())
                .orElse("unknown");
    }

    @Override
    public int getOrder() {
        // Depois do UserContextFilter, para usar o usuário autenticado como chave.
        return Ordered.HIGHEST_PRECEDENCE + 20;
    }
}
