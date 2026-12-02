package br.com.trilhaia.orquestrador.rag.application.port.in;

import br.com.trilhaia.orquestrador.rag.domain.Recomendacao;

/** Porta de entrada do RF03: recomendar cursos com base em documentos institucionais (RAG). */
public interface RecomendarCursosUseCase {

    Recomendacao recomendar(RecomendacaoCommand comando, boolean usarLlm);
}
