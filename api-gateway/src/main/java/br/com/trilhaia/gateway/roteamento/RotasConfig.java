package br.com.trilhaia.gateway.roteamento;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.circuitbreaker.resilience4j.ReactiveResilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Rotas do API Gateway.
 *
 *   /api/core/**  → core (monólito modular AC1)   — cadastro e consulta de colaboradores (RF01)
 *   /api/ml/**    → ml-service (FastAPI)          — classificação de competências (RF02 / RNF01)
 *   /api/ia/**    → ai-orchestrator (Spring AI)   — RAG, agentes e treinamento (RF03, RF04, RF05)
 *
 * RNF04 (Leonardo): cada rota tem seu próprio circuit breaker e fallback. Se os componentes de IA
 * falharem ou forem reimplantados, o circuito "ia" abre e responde 503 rápido, enquanto
 * a rota "core" (cadastro/consulta) continua funcionando normalmente.
 */
@Configuration
public class RotasConfig {

    @Bean
    public RouteLocator rotas(RouteLocatorBuilder builder,
                              @Value("${trilhaia.servicos.core}") String core,
                              @Value("${trilhaia.servicos.ml}") String ml,
                              @Value("${trilhaia.servicos.ia}") String ia) {
        return builder.routes()
                .route("core", r -> r.path("/api/core/**")
                        .filters(f -> f.rewritePath("/api/core/(?<caminho>.*)", "/api/${caminho}")
                                .circuitBreaker(c -> c.setName("core").setFallbackUri("forward:/fallback/core")))
                        .uri(core))
                .route("ml", r -> r.path("/api/ml/**")
                        .filters(f -> f.rewritePath("/api/ml/(?<caminho>.*)", "/api/${caminho}")
                                .circuitBreaker(c -> c.setName("ml").setFallbackUri("forward:/fallback/ml")))
                        .uri(ml))
                .route("ia", r -> r.path("/api/ia/**")
                        .filters(f -> f.rewritePath("/api/ia/(?<caminho>.*)", "/api/${caminho}")
                                .circuitBreaker(c -> c.setName("ia").setFallbackUri("forward:/fallback/ia")))
                        .uri(ia))
                .build();
    }

    /**
     * Padrão: janela de 10 chamadas, abre com 50% de falhas, tenta de novo após 15 s, timeout de 5 s.
     * Rota "ia": timeout maior (90 s), pois a geração por LLM em CPU é lenta.
     */
    @Bean
    public Customizer<ReactiveResilience4JCircuitBreakerFactory> configuracaoCircuitBreakers() {
        CircuitBreakerConfig circuito = CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .minimumNumberOfCalls(5)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(15))
                .permittedNumberOfCallsInHalfOpenState(2)
                .build();
        return fabrica -> {
            fabrica.configureDefault(id -> new Resilience4JConfigBuilder(id)
                    .circuitBreakerConfig(circuito)
                    .timeLimiterConfig(TimeLimiterConfig.custom().timeoutDuration(Duration.ofSeconds(5)).build())
                    .build());
            fabrica.configure(b -> b
                    .circuitBreakerConfig(circuito)
                    .timeLimiterConfig(TimeLimiterConfig.custom().timeoutDuration(Duration.ofSeconds(90)).build()), "ia");
        };
    }
}
