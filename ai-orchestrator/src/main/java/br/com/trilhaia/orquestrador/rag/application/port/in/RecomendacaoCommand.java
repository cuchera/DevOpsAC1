package br.com.trilhaia.orquestrador.rag.application.port.in;

import br.com.trilhaia.orquestrador.compartilhado.ml.PerfilCompetencia;

public record RecomendacaoCommand(
        Long colaboradorId,
        String objetivo,
        String areaInteresse,
        String nivel,
        PerfilCompetencia perfil
) {
}
