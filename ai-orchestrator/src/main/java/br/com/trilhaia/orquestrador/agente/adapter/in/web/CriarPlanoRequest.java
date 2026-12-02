package br.com.trilhaia.orquestrador.agente.adapter.in.web;

import br.com.trilhaia.orquestrador.compartilhado.ml.PerfilCompetencia;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CriarPlanoRequest(
        @NotNull Long colaboradorId,
        @NotBlank @Size(max = 500) String objetivo,
        String nivel,
        @Valid PerfilCompetencia perfil
) {
}
