package br.com.trilhaia.orquestrador.rag.domain;

import java.util.List;

public record Recomendacao(
        Long colaboradorId,
        String nivel,
        String origemNivel,
        List<CursoRecomendado> cursos,
        String justificativa,
        String geradoPor,
        List<FonteConsultada> fontes,
        List<String> avisos
) {
}
