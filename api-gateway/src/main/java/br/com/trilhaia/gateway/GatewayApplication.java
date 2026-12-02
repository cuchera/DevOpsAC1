package br.com.trilhaia.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * api-gateway — ponto único de entrada da TrilhaIA.
 *  - Roteamento para core, ml-service e ai-orchestrator (prefixos /api/core, /api/ml, /api/ia)
 *  - RNF03 (Luiz): autenticação JWT, autorização por papel e propagação de identidade
 *  - RNF04 (Leonardo): circuit breaker + fallback por rota: falha da IA não derruba o cadastro
 */
@SpringBootApplication
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
