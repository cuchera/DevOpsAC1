package br.com.trilhaia.orquestrador.rag.application.port.out;

import br.com.trilhaia.orquestrador.rag.domain.DocumentoIndexado;
import br.com.trilhaia.orquestrador.rag.domain.TrechoDocumento;

import java.util.List;

/** Porta de saída da etapa "Retrieval" do RAG. Hoje: SimpleVectorStore; amanhã: PGVector, sem mudar o caso de uso. */
public interface BaseConhecimentoPort {

    List<TrechoDocumento> buscar(String consulta, int quantidade);

    DocumentoIndexado indexar(String nomeDocumento, String conteudoMarkdown, String origem);

    List<DocumentoIndexado> listar();
}
