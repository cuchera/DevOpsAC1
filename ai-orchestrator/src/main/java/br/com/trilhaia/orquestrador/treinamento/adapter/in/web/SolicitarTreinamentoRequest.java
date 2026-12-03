package br.com.trilhaia.orquestrador.treinamento.adapter.in.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SolicitarTreinamentoRequest(
        @NotBlank @Pattern(regexp = "random_forest|decision_tree|logistic_regression") String algoritmo,
        @Min(500) @Max(200000) int quantidadeAmostras,
        Boolean ativarModelo,
        @Size(max = 500) String descricao
) {
}
