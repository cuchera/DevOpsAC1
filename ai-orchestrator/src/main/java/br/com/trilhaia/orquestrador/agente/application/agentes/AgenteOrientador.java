package br.com.trilhaia.orquestrador.agente.application.agentes;

import br.com.trilhaia.orquestrador.agente.domain.AcaoPlanejada;
import br.com.trilhaia.orquestrador.agente.domain.NaturezaAcao;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Agente orientador: monta a trilha de cursos (via RAG) e registra o plano no PDI.
 * O parâmetro "{{nivel}}" é resolvido na execução com o resultado da classificação.
 */
@Component
public class AgenteOrientador implements AgenteEspecialista {

    public static final String MARCADOR_NIVEL = "{{nivel}}";

    @Override
    public String nome() {
        return "AgenteOrientador";
    }

    @Override
    public List<AcaoPlanejada> proporAcoes(ContextoOrientacao ctx) {
        Map<String, Object> trilha = new LinkedHashMap<>();
        trilha.put("colaboradorId", ctx.colaboradorId());
        trilha.put("objetivo", ctx.objetivo());
        trilha.put("nivel", MARCADOR_NIVEL);

        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("colaboradorId", ctx.colaboradorId());
        registro.put("descricao", "PDI — objetivo: " + ctx.objetivo());

        return List.of(
                AcaoPlanejada.proposta(30, nome(), "recomendarTrilha",
                        "Recomendar trilha de cursos consultando documentos institucionais (RAG)",
                        NaturezaAcao.LEITURA, "Catálogo de cursos e políticas de trilha (sem dados pessoais)", trilha),
                AcaoPlanejada.proposta(40, nome(), "registrarPlanoAcompanhamento",
                        "Registrar o plano de desenvolvimento no histórico do colaborador",
                        NaturezaAcao.ESCRITA, "Histórico de PDI do colaborador", registro));
    }
}
