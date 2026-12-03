package br.com.trilhaia.orquestrador.treinamento.adapter.out.amqp;

/** Contrato da mensagem publicada para o ml-service (JSON). */
public record SolicitacaoTreinamentoMensagem(
        String solicitacaoId,
        String algoritmo,
        int quantidadeAmostras,
        boolean ativarModelo,
        String solicitanteId,
        String solicitadaEm
) {
}
