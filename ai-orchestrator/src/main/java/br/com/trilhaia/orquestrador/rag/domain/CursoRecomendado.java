package br.com.trilhaia.orquestrador.rag.domain;

public record CursoRecomendado(
        String codigo,
        String titulo,
        String nivel,
        String cargaHoraria,
        double relevancia,
        String motivo,
        int fonte
) {
}
