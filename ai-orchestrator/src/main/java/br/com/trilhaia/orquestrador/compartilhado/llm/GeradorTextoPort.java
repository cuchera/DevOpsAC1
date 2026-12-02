package br.com.trilhaia.orquestrador.compartilhado.llm;

import java.util.Optional;

/**
 * Porta de saída para geração de linguagem natural (LLM).
 * Os casos de uso dependem desta interface, nunca do Spring AI diretamente:
 * trocar Ollama por OpenAI/Bedrock altera apenas o adapter (RNF04).
 */
public interface GeradorTextoPort {

    /** Retorna vazio quando o LLM está desabilitado, indisponível ou estoura o tempo limite. */
    Optional<String> gerar(String instrucaoSistema, String mensagemUsuario);

    String descricaoModelo();
}
