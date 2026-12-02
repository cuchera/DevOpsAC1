package br.com.trilhaia.orquestrador.compartilhado.ml;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Dados de avaliação enviados ao ml-service para classificar o nível de competência (RF02). */
public record PerfilCompetencia(
        Long colaboradorId,
        @NotNull @DecimalMin("0") @DecimalMax("10") Double notaTecnica,
        @NotNull @DecimalMin("0") @DecimalMax("10") Double notaComportamental,
        @NotNull @DecimalMin("0") Double horasTreinamento,
        @NotNull @DecimalMin("0") Double anosExperiencia,
        @NotNull @Min(0) Integer cursosConcluidos
) {
}
