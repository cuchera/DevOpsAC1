package br.com.trilhaia.orquestrador.agente.ferramentas;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Registra os métodos @Tool como ToolCallbacks do Spring AI e os executa por nome. */
@Component
public class CatalogoFerramentas {

    private final Map<String, ToolCallback> callbacks;

    public CatalogoFerramentas(FerramentasOrientacao ferramentas) {
        ToolCallback[] lista = MethodToolCallbackProvider.builder()
                .toolObjects(ferramentas)
                .build()
                .getToolCallbacks();
        this.callbacks = Arrays.stream(lista)
                .collect(Collectors.toMap(c -> c.getToolDefinition().name(), Function.identity()));
    }

    /** Executa a ferramenta com argumentos em JSON (mesmo formato do tool calling de um LLM). */
    public String executar(String nome, String argumentosJson) {
        ToolCallback callback = callbacks.get(nome);
        if (callback == null) {
            throw new IllegalArgumentException("Ferramenta desconhecida: " + nome);
        }
        return callback.call(argumentosJson);
    }

    public List<ToolDefinition> definicoes() {
        return callbacks.values().stream().map(ToolCallback::getToolDefinition).toList();
    }
}
