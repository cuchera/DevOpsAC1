package br.com.trilhaia.orquestrador.agente.ferramentas;

import br.com.trilhaia.orquestrador.compartilhado.core.ColaboradorResumo;
import br.com.trilhaia.orquestrador.compartilhado.core.CorePlataformaRestAdapter;
import br.com.trilhaia.orquestrador.compartilhado.ml.ClassificacaoCompetencia;
import br.com.trilhaia.orquestrador.compartilhado.ml.ClassificadorCompetenciaPort;
import br.com.trilhaia.orquestrador.compartilhado.ml.PerfilCompetencia;
import br.com.trilhaia.orquestrador.rag.application.port.in.RecomendacaoCommand;
import br.com.trilhaia.orquestrador.rag.application.port.in.RecomendarCursosUseCase;
import br.com.trilhaia.orquestrador.rag.domain.Recomendacao;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Ferramentas (Spring AI Tools) que os agentes podem usar (RF04 — Luiz).
 * Cada método vira um ToolCallback com nome, descrição e JSON Schema de entrada,
 * o mesmo contrato usado em tool calling por LLMs. A execução só acontece depois
 * da autorização do usuário e da checagem da PoliticaAcessoFerramentas (RNF03).
 */
@Component
public class FerramentasOrientacao {

    public record RegistroResultado(Long id, Long colaboradorId, String tipo, String descricao, String dataPrevista) {
    }

    private final CorePlataformaRestAdapter core;
    private final ClassificadorCompetenciaPort classificador;
    private final RecomendarCursosUseCase recomendarCursos;
    private final RegistroAcompanhamentoRepository registros;

    public FerramentasOrientacao(CorePlataformaRestAdapter core, ClassificadorCompetenciaPort classificador,
                                 RecomendarCursosUseCase recomendarCursos, RegistroAcompanhamentoRepository registros) {
        this.core = core;
        this.classificador = classificador;
        this.recomendarCursos = recomendarCursos;
        this.registros = registros;
    }

    @Tool(name = "consultarPerfilColaborador",
            description = "Consulta na plataforma core o perfil acadêmico do colaborador: curso concluído, média final e cursos extras.")
    public ColaboradorResumo consultarPerfilColaborador(
            @ToolParam(description = "Identificador do colaborador") Long colaboradorId) {
        return core.buscarColaborador(colaboradorId)
                .orElseThrow(() -> new IllegalArgumentException("Colaborador " + colaboradorId + " não encontrado no core"));
    }

    @Tool(name = "classificarCompetencia",
            description = "Classifica o nível de competência (INICIANTE a ESPECIALISTA) com o modelo de Machine Learning.")
    public ClassificacaoCompetencia classificarCompetencia(
            @ToolParam(description = "Identificador do colaborador") Long colaboradorId,
            @ToolParam(description = "Nota da avaliação técnica, de 0 a 10") Double notaTecnica,
            @ToolParam(description = "Nota da avaliação comportamental, de 0 a 10") Double notaComportamental,
            @ToolParam(description = "Horas de treinamento nos últimos 12 meses") Double horasTreinamento,
            @ToolParam(description = "Anos de experiência na função") Double anosExperiencia,
            @ToolParam(description = "Quantidade de cursos concluídos") Integer cursosConcluidos) {
        return classificador.classificar(new PerfilCompetencia(colaboradorId, notaTecnica, notaComportamental,
                horasTreinamento, anosExperiencia, cursosConcluidos));
    }

    @Tool(name = "recomendarTrilha",
            description = "Recomenda até 3 cursos recuperando trechos do catálogo e das políticas institucionais (RAG).")
    public Recomendacao recomendarTrilha(
            @ToolParam(description = "Identificador do colaborador") Long colaboradorId,
            @ToolParam(description = "Objetivo de aprendizagem") String objetivo,
            @ToolParam(description = "Nível de competência atual", required = false) String nivel) {
        return recomendarCursos.recomendar(new RecomendacaoCommand(colaboradorId, objetivo, null, nivel, null), false);
    }

    @Tool(name = "registrarPlanoAcompanhamento",
            description = "Registra o plano de desenvolvimento individual (PDI) no histórico do colaborador.")
    public RegistroResultado registrarPlanoAcompanhamento(
            @ToolParam(description = "Identificador do colaborador") Long colaboradorId,
            @ToolParam(description = "Descrição do plano") String descricao) {
        RegistroAcompanhamentoEntity salvo = registros.save(
                new RegistroAcompanhamentoEntity(colaboradorId, "PLANO_PDI", descricao, LocalDate.now()));
        return resultado(salvo);
    }

    @Tool(name = "agendarCheckpoint",
            description = "Agenda um checkpoint de acompanhamento do colaborador para daqui a N dias.")
    public RegistroResultado agendarCheckpoint(
            @ToolParam(description = "Identificador do colaborador") Long colaboradorId,
            @ToolParam(description = "Dias até o checkpoint") Integer diasAteCheckpoint) {
        int dias = diasAteCheckpoint == null ? 30 : diasAteCheckpoint;
        RegistroAcompanhamentoEntity salvo = registros.save(new RegistroAcompanhamentoEntity(colaboradorId,
                "CHECKPOINT", "Checkpoint de acompanhamento do PDI", LocalDate.now().plusDays(dias)));
        return resultado(salvo);
    }

    private static RegistroResultado resultado(RegistroAcompanhamentoEntity e) {
        return new RegistroResultado(e.getId(), e.getColaboradorId(), e.getTipo(), e.getDescricao(),
                e.getDataPrevista().toString());
    }
}
