package br.com.trilhaia.gateway.status;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Painel de saúde agregado: mostra que cada componente tem ciclo de vida próprio (RNF04).
 * Usado pela faixa de status do front-end.
 */
@RestController
public class StatusController {

    private final WebClient webClient;
    private final String core;
    private final String ml;
    private final String ia;

    public StatusController(WebClient.Builder builder,
                            @Value("${trilhaia.servicos.core}") String core,
                            @Value("${trilhaia.servicos.ml}") String ml,
                            @Value("${trilhaia.servicos.ia}") String ia) {
        this.webClient = builder.build();
        this.core = core;
        this.ml = ml;
        this.ia = ia;
    }

    @GetMapping("/status")
    public Mono<Map<String, Object>> status() {
        return Mono.zip(verificar(core + "/actuator/health"), verificar(ml + "/health"), verificar(ia + "/actuator/health"))
                .map(t -> {
                    Map<String, Object> corpo = new LinkedHashMap<>();
                    corpo.put("gateway", "UP");
                    corpo.put("core", t.getT1());
                    corpo.put("mlService", t.getT2());
                    corpo.put("aiOrchestrator", t.getT3());
                    corpo.put("verificadoEm", Instant.now().toString());
                    return corpo;
                });
    }

    private Mono<String> verificar(String url) {
        return webClient.get().uri(url)
                .retrieve()
                .toBodilessEntity()
                .map(r -> r.getStatusCode().is2xxSuccessful() ? "UP" : "DOWN")
                .timeout(Duration.ofSeconds(2))
                .onErrorReturn("DOWN");
    }
}
