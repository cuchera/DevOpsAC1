package br.com.trilhaia.orquestrador.agente.application.agentes;

import br.com.trilhaia.orquestrador.agente.domain.AcaoPlanejada;
import br.com.trilhaia.orquestrador.agente.domain.NaturezaAcao;
import br.com.trilhaia.orquestrador.compartilhado.ml.PerfilCompetencia;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Agente de acompanhamento: levanta a situação atual do colaborador (perfil e nível)
 * e agenda o próximo checkpoint, seguindo a cadência das Diretrizes de PDI (30 dias).
 */
@Component
public class AgenteAcompanhamento implements AgenteEspecialista {

    static final int DIAS_ATE_CHECKPOINT = 30;

    @Override
    public String nome() {
        return "AgenteAcompanhamento";
    }

    @Override
    public List<AcaoPlanejada> proporAcoes(ContextoOrientacao ctx) {
        List<AcaoPlanejada> acoes = new ArrayList<>();
        acoes.add(AcaoPlanejada.proposta(10, nome(), "consultarPerfilColaborador",
                "Consultar o perfil atual do colaborador na plataforma",
                NaturezaAcao.LEITURA, "Nome, curso concluído, média final e cursos extras (core)",
                Map.of("colaboradorId", ctx.colaboradorId())));

        PerfilCompetencia p = ctx.perfil();
        if (p != null) {
            Map<String, Object> params = new LinkedHashMap<>();
            params.put("colaboradorId", ctx.colaboradorId());
            params.put("notaTecnica", p.notaTecnica());
            params.put("notaComportamental", p.notaComportamental());
            params.put("horasTreinamento", p.horasTreinamento());
            params.put("anosExperiencia", p.anosExperiencia());
            params.put("cursosConcluidos", p.cursosConcluidos());
            acoes.add(AcaoPlanejada.proposta(20, nome(), "classificarCompetencia",
                    "Classificar o nível de competência com o modelo de Machine Learning",
                    NaturezaAcao.LEITURA, "Notas de avaliação, horas de treinamento, experiência (ml-service)",
                    params));
        }

        acoes.add(AcaoPlanejada.proposta(50, nome(), "agendarCheckpoint",
                "Agendar checkpoint de acompanhamento em " + DIAS_ATE_CHECKPOINT + " dias",
                NaturezaAcao.ESCRITA, "Agenda de acompanhamento do colaborador",
                Map.of("colaboradorId", ctx.colaboradorId(), "diasAteCheckpoint", DIAS_ATE_CHECKPOINT)));
        return acoes;
    }
}
