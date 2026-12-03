package br.com.trilhaia.orquestrador.treinamento.adapter.in.amqp;

import java.util.Map;

/** Contrato da mensagem de status publicada pelo ml-service. */
public record AtualizacaoStatusMensagem(
        String solicitacaoId,
        String status,
        Integer progresso,
        String mensagem,
        Map<String, Object> metricas,
        String ocorridoEm
) {
}
