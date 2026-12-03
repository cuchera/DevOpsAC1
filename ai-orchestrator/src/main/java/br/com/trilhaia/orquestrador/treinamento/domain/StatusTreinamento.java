package br.com.trilhaia.orquestrador.treinamento.domain;

/**
 * Ciclo de vida de uma solicitação de treinamento (RF05).
 * PENDENTE_ENVIO → NA_FILA → EM_PROCESSAMENTO → CONCLUIDA | FALHOU
 */
public enum StatusTreinamento {
    PENDENTE_ENVIO,
    NA_FILA,
    EM_PROCESSAMENTO,
    CONCLUIDA,
    FALHOU;

    public boolean finalizado() {
        return this == CONCLUIDA || this == FALHOU;
    }
}
