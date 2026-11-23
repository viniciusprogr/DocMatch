package com.smarthealth.gateway.filter;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Logs unificados e métricas de entrada (seções 2.3 e 5.4).
 * <ul>
 *   <li>Gera ou reaproveita o {@code X-Request-Id} e o propaga aos serviços internos e ao cliente;</li>
 *   <li>registra método, caminho, status e latência de toda requisição, inclusive as negadas
 *       pela segurança (401/403) ou pelo rate limit (429);</li>
 *   <li>métricas request_count, request_latency e error_count.</li>
 * </ul>
 * É um WebFilter (e não um filtro de rota) para enxergar também as respostas da camada de segurança.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AccessLogFilter implements WebFilter {

    public static final String REQUEST_ID_HEADER = "X-Request-Id";

    private static final Logger log = LoggerFactory.getLogger("access");

    private final MeterRegistry meterRegistry;

    public AccessLogFilter(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String incoming = exchange.getRequest().getHeaders().getFirst(REQUEST_ID_HEADER);
        String requestId = isValid(incoming) ? incoming : UUID.randomUUID().toString();
        ServerWebExchange mutated = exchange.mutate()
                .request(r -> r.headers(h -> h.set(REQUEST_ID_HEADER, requestId)))
                .build();
        mutated.getResponse().getHeaders().set(REQUEST_ID_HEADER, requestId);

        long start = System.nanoTime();
        return chain.filter(mutated).doFinally(signal -> record(mutated, requestId, start));
    }

    private void record(ServerWebExchange exchange, String requestId, long start) {
        long elapsedNanos = System.nanoTime() - start;
        HttpStatusCode status = exchange.getResponse().getStatusCode();
        int code = status == null ? 200 : status.value();
        String method = exchange.getRequest().getMethod().name();
        String path = exchange.getRequest().getPath().value();
        String route = routeTag(path);

        Counter.builder("request_count").tag("route", route).tag("method", method).tag("status", Integer.toString(code))
                .register(meterRegistry).increment();
        Timer.builder("request_latency").tag("route", route).tag("method", method)
                .register(meterRegistry).record(java.time.Duration.ofNanos(elapsedNanos));
        if (code >= 400) {
            Counter.builder("error_count").tag("route", route).tag("status", Integer.toString(code))
                    .register(meterRegistry).increment();
        }
        log.info("requestId={} method={} path={} status={} latencyMs={}",
                requestId, method, path, code, elapsedNanos / 1_000_000);
    }

    /** Agrupa caminhos para evitar explosão de cardinalidade nas métricas. */
    private static String routeTag(String path) {
        if (path.startsWith("/api/v1/recommendations")) {
            return "recommendations";
        }
        if (path.startsWith("/api/v1/auth")) {
            return "auth";
        }
        if (path.startsWith("/api/v1/users")) {
            return "users";
        }
        if (path.startsWith("/actuator")) {
            return "actuator";
        }
        return "other";
    }

    /** Aceita apenas identificadores curtos e seguros, evitando injeção em logs. */
    private static boolean isValid(String requestId) {
        return requestId != null && requestId.matches("[A-Za-z0-9-]{8,64}");
    }
}
