package br.com.trilhaia.orquestrador.rag.adapter.in.web;

import br.com.trilhaia.orquestrador.compartilhado.ml.PerfilCompetencia;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecomendacaoRequest(
        Long colaboradorId,
        @NotBlank @Size(max = 500) String objetivo,
        @Size(max = 120) String areaInteresse,
        String nivel,
        @Valid PerfilCompetencia perfil
) {
}
