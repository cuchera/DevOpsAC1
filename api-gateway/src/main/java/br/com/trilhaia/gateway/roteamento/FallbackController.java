package br.com.trilhaia.gateway.roteamento;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/** Resposta degradada do circuit breaker (RNF04 — Leonardo). */
@RestController
public class FallbackController {

    private static final Map<String, String> DESCRICOES = Map.of(
            "core", "Cadastro e consulta (core)",
            "ml", "Classificação por Machine Learning",
            "ia", "Componentes de IA (RAG, agentes e treinamento)");

    @RequestMapping("/fallback/{servico}")
    public ResponseEntity<Map<String, Object>> fallback(@PathVariable("servico") String servico) {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("status", 503);
        corpo.put("servico", servico);
        corpo.put("mensagem", DESCRICOES.getOrDefault(servico, servico)
                + " temporariamente indisponível. As demais funcionalidades continuam operando.");
        corpo.put("timestamp", Instant.now().toString());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(corpo);
    }
}
