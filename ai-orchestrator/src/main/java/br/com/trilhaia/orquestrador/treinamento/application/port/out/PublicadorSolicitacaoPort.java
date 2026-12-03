package br.com.trilhaia.orquestrador.treinamento.application.port.out;

import br.com.trilhaia.orquestrador.treinamento.domain.SolicitacaoTreinamento;

/** Porta de saída assíncrona: entrega a solicitação ao serviço de ML (via RabbitMQ). */
public interface PublicadorSolicitacaoPort {

    /** Lança exceção se o broker não confirmar o recebimento. */
    void publicar(SolicitacaoTreinamento solicitacao);
}
