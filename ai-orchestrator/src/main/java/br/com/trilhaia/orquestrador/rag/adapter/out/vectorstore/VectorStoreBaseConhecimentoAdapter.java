package br.com.trilhaia.orquestrador.rag.adapter.out.vectorstore;

import br.com.trilhaia.orquestrador.rag.application.port.out.BaseConhecimentoPort;
import br.com.trilhaia.orquestrador.rag.domain.DocumentoIndexado;
import br.com.trilhaia.orquestrador.rag.domain.TrechoDocumento;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Adapter de saída: indexa e consulta documentos no VectorStore do Spring AI. */
@Component
public class VectorStoreBaseConhecimentoAdapter implements BaseConhecimentoPort {

    private final VectorStore vectorStore;
    private final Map<String, DocumentoIndexado> indexados = new ConcurrentHashMap<>();

    public VectorStoreBaseConhecimentoAdapter(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @Override
    public List<TrechoDocumento> buscar(String consulta, int quantidade) {
        List<Document> documentos = vectorStore.similaritySearch(SearchRequest.builder()
                .query(consulta)
                .topK(quantidade)
                .similarityThresholdAll()
                .build());
        List<TrechoDocumento> trechos = new ArrayList<>();
        if (documentos == null) {
            return trechos;
        }
        for (Document d : documentos) {
            Map<String, String> atributos = new HashMap<>();
            d.getMetadata().forEach((chave, valor) -> atributos.put(chave, String.valueOf(valor)));
            double score = d.getScore() == null ? 0.0 : d.getScore();
            trechos.add(new TrechoDocumento(
                    atributos.getOrDefault("documento", ""),
                    atributos.getOrDefault("tituloDocumento", ""),
                    atributos.getOrDefault("secao", ""),
                    d.getText(),
                    score,
                    atributos));
        }
        return trechos;
    }

    @Override
    public DocumentoIndexado indexar(String nomeDocumento, String conteudoMarkdown, String origem) {
        if (indexados.containsKey(nomeDocumento)) {
            throw new IllegalStateException("Documento '" + nomeDocumento + "' já indexado.");
        }
        DocumentoMarkdownParser.DocumentoProcessado processado = DocumentoMarkdownParser.processar(nomeDocumento, conteudoMarkdown);
        List<Document> documentos = new ArrayList<>();
        for (DocumentoMarkdownParser.Secao secao : processado.secoes()) {
            Map<String, Object> metadados = new HashMap<>(secao.atributos());
            metadados.put("documento", nomeDocumento);
            metadados.put("tituloDocumento", processado.titulo());
            metadados.put("secao", secao.titulo());
            // o texto embutido inclui título do documento e da seção para melhorar a recuperação
            String texto = processado.titulo() + "\n" + secao.titulo() + "\n" + secao.texto();
            documentos.add(new Document(texto, metadados));
        }
        if (documentos.isEmpty()) {
            throw new IllegalArgumentException("Documento sem conteúdo indexável.");
        }
        vectorStore.add(documentos);
        DocumentoIndexado indexado = new DocumentoIndexado(nomeDocumento, processado.titulo(), documentos.size(), origem);
        indexados.put(nomeDocumento, indexado);
        return indexado;
    }

    @Override
    public List<DocumentoIndexado> listar() {
        return new ArrayList<>(indexados.values());
    }
}
