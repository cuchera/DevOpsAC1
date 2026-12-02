package br.com.trilhaia.orquestrador.compartilhado.ml;

import java.util.Map;

/** Resposta do ml-service (RF02). */
public record ClassificacaoCompetencia(
        Long colaboradorId,
        String nivel,
        Double confianca,
        Map<String, Double> probabilidades,
        Integer versaoModelo,
        String algoritmo,
        Boolean emCache,
        Double tempoProcessamentoMs
) {
}
