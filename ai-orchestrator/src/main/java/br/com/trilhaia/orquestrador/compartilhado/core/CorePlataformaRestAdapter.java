package br.com.trilhaia.orquestrador.compartilhado.core;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

/**
 * Adapter REST para o core (monólito modular da AC1). A IA só LÊ dados de cadastro:
 * o core não depende do ai-orchestrator, então a evolução da IA não afeta o cadastro (RNF04).
 */
@Component
public class CorePlataformaRestAdapter {

    private final RestClient restClient;

    public CorePlataformaRestAdapter(RestClient.Builder builder,
                                     @Value("${trilhaia.servicos.core-url}") String coreUrl) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(2000);
        fabrica.setReadTimeout(3000);
        this.restClient = builder.clone().baseUrl(coreUrl).requestFactory(fabrica).build();
    }

    public Optional<ColaboradorResumo> buscarColaborador(Long id) {
        List<ColaboradorResumo> todos = restClient.get()
                .uri("/api/alunos")
                .retrieve()
                .body(new ParameterizedTypeReference<List<ColaboradorResumo>>() {
                });
        if (todos == null) {
            return Optional.empty();
        }
        return todos.stream().filter(c -> c.id() != null && c.id().equals(id)).findFirst();
    }
}
