package br.com.trilhaia.orquestrador.compartilhado.ml;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Adapter REST síncrono para o ml-service (FastAPI).
 * Timeout curto (2 s de conexão / 3 s de leitura): a classificação precisa de resposta
 * imediata e não pode prender threads do orquestrador quando o ML está fora.
 */
@Component
public class MlServiceRestAdapter implements ClassificadorCompetenciaPort {

    private final RestClient restClient;

    public MlServiceRestAdapter(RestClient.Builder builder,
                                @Value("${trilhaia.servicos.ml-url}") String mlUrl) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(2000);
        fabrica.setReadTimeout(3000);
        this.restClient = builder.clone().baseUrl(mlUrl).requestFactory(fabrica).build();
    }

    @Override
    public ClassificacaoCompetencia classificar(PerfilCompetencia perfil) {
        return restClient.post()
                .uri("/api/v1/classificacoes")
                .contentType(MediaType.APPLICATION_JSON)
                .body(perfil)
                .retrieve()
                .body(ClassificacaoCompetencia.class);
    }
}
