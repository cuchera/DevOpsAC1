package br.com.trilhaia.orquestrador.rag.config;

import br.com.trilhaia.orquestrador.rag.application.port.out.BaseConhecimentoPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.nio.charset.StandardCharsets;

@Configuration
public class RagConfig {

    private static final Logger log = LoggerFactory.getLogger(RagConfig.class);

    @Bean
    public EmbeddingModel embeddingModel() {
        return new LocalHashingEmbeddingModel();
    }

    /** Base vetorial em memória do Spring AI (adequada ao volume atual de documentos). */
    @Bean
    public VectorStore vectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }

    /** Ingestão: indexa os documentos institucionais versionados em resources/documentos na subida. */
    @Bean
    public ApplicationRunner indexarDocumentosInstitucionais(BaseConhecimentoPort baseConhecimento) {
        return args -> {
            Resource[] arquivos = new PathMatchingResourcePatternResolver().getResources("classpath*:documentos/*.md");
            for (Resource arquivo : arquivos) {
                String conteudo = arquivo.getContentAsString(StandardCharsets.UTF_8);
                var indexado = baseConhecimento.indexar(arquivo.getFilename(), conteudo, "institucional");
                log.info("RAG: documento {} indexado com {} trechos", indexado.documento(), indexado.secoes());
            }
        };
    }
}
