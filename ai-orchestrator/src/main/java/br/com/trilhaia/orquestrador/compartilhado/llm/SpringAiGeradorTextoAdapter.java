package br.com.trilhaia.orquestrador.compartilhado.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Adapter de saída que usa o ChatClient do Spring AI (modelo servido pelo Ollama).
 * Degradação graciosa: se o modelo ainda está sendo baixado, travou ou demorou demais,
 * devolve Optional.empty() e o caso de uso aplica a resposta por regras (fallback).
 */
@Component
public class SpringAiGeradorTextoAdapter implements GeradorTextoPort {

    private static final Logger log = LoggerFactory.getLogger(SpringAiGeradorTextoAdapter.class);

    private final ChatClient chatClient;
    private final long timeoutSegundos;
    private final String modelo;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    public SpringAiGeradorTextoAdapter(ObjectProvider<ChatClient.Builder> chatClientBuilder,
                                       @Value("${trilhaia.llm.habilitado:true}") boolean habilitado,
                                       @Value("${trilhaia.llm.timeout-segundos:45}") long timeoutSegundos,
                                       @Value("${spring.ai.ollama.chat.options.model:desconhecido}") String modelo) {
        ChatClient.Builder builder = chatClientBuilder.getIfAvailable();
        this.chatClient = (habilitado && builder != null) ? builder.build() : null;
        this.timeoutSegundos = timeoutSegundos;
        this.modelo = modelo;
        log.info("LLM {} (modelo {})", chatClient != null ? "habilitado" : "desabilitado", modelo);
    }

    @Override
    public Optional<String> gerar(String instrucaoSistema, String mensagemUsuario) {
        if (chatClient == null) {
            return Optional.empty();
        }
        CompletableFuture<String> futuro = CompletableFuture.supplyAsync(() -> chatClient.prompt()
                .system(instrucaoSistema)
                .user(mensagemUsuario)
                .call()
                .content(), executor);
        try {
            String resposta = futuro.get(timeoutSegundos, TimeUnit.SECONDS);
            if (resposta == null || resposta.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(resposta.trim());
        } catch (TimeoutException e) {
            futuro.cancel(true);
            log.warn("LLM excedeu {}s; usando resposta por regras", timeoutSegundos);
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception e) {
            log.warn("LLM indisponível ({}); usando resposta por regras", e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public String descricaoModelo() {
        return "Spring AI + Ollama (" + modelo + ")";
    }

    @PreDestroy
    void encerrar() {
        executor.shutdownNow();
    }
}
