package br.com.trilhaia.orquestrador.rag.application;

import br.com.trilhaia.orquestrador.compartilhado.llm.GeradorTextoPort;
import br.com.trilhaia.orquestrador.compartilhado.ml.ClassificadorCompetenciaPort;
import br.com.trilhaia.orquestrador.rag.application.port.in.RecomendacaoCommand;
import br.com.trilhaia.orquestrador.rag.application.port.in.RecomendarCursosUseCase;
import br.com.trilhaia.orquestrador.rag.application.port.out.BaseConhecimentoPort;
import br.com.trilhaia.orquestrador.rag.domain.CursoRecomendado;
import br.com.trilhaia.orquestrador.rag.domain.FonteConsultada;
import br.com.trilhaia.orquestrador.rag.domain.NivelCompetencia;
import br.com.trilhaia.orquestrador.rag.domain.Recomendacao;
import br.com.trilhaia.orquestrador.rag.domain.TrechoDocumento;
import br.com.trilhaia.orquestrador.seguranca.MascaradorDadosPessoais;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Caso de uso do RF03 (Leonardo) — Retrieval-Augmented Generation em 4 etapas:
 *  1. Nível: usa o nível informado ou classifica via ml-service (RF02);
 *  2. Retrieval: busca semântica nos documentos institucionais (catálogo + políticas);
 *  3. Seleção: aplica a Política de Trilhas (progressão de nível, máx. 3 cursos);
 *  4. Generation: o LLM (Spring AI) explica a recomendação citando as fontes [n].
 * Se o LLM estiver indisponível, a resposta é montada por regras — a recomendação
 * continua fundamentada nos documentos recuperados.
 */
@Service
public class RecomendacaoCursosService implements RecomendarCursosUseCase {

    static final int MAX_CURSOS = 3;

    private static final String INSTRUCAO_SISTEMA = """
            Você é o agente orientador de carreira da TrilhaIA, plataforma de educação corporativa.
            Regras obrigatórias:
            - responda em português do Brasil, em no máximo 6 frases;
            - use SOMENTE as informações do CONTEXTO; não invente cursos, códigos ou regras;
            - cite as fontes no formato [n] logo após cada afirmação;
            - não solicite nem mencione dados pessoais.
            """;

    private final BaseConhecimentoPort baseConhecimento;
    private final ClassificadorCompetenciaPort classificador;
    private final GeradorTextoPort geradorTexto;
    private final MascaradorDadosPessoais mascarador;

    public RecomendacaoCursosService(BaseConhecimentoPort baseConhecimento,
                                     ClassificadorCompetenciaPort classificador,
                                     GeradorTextoPort geradorTexto,
                                     MascaradorDadosPessoais mascarador) {
        this.baseConhecimento = baseConhecimento;
        this.classificador = classificador;
        this.geradorTexto = geradorTexto;
        this.mascarador = mascarador;
    }

    @Override
    public Recomendacao recomendar(RecomendacaoCommand comando, boolean usarLlm) {
        if (comando.objetivo() == null || comando.objetivo().isBlank()) {
            throw new IllegalArgumentException("Informe o objetivo de aprendizagem do colaborador.");
        }
        List<String> avisos = new ArrayList<>();

        // 1. Nível de competência
        String nivel = NivelCompetencia.NAO_INFORMADO;
        String origemNivel = "NAO_INFORMADO";
        String nivelInformado = comando.nivel() == null ? null : comando.nivel().trim().toUpperCase();
        if (NivelCompetencia.conhecido(nivelInformado)) {
            nivel = nivelInformado;
            origemNivel = "INFORMADO";
        } else if (comando.perfil() != null) {
            try {
                nivel = classificador.classificar(comando.perfil()).nivel();
                origemNivel = "ML_SERVICE";
            } catch (RuntimeException e) {
                origemNivel = "ML_INDISPONIVEL";
                avisos.add("ml-service indisponível: recomendação feita sem filtro de nível.");
            }
        }

        // 2. Retrieval (o objetivo é mascarado antes de virar consulta/prompt)
        String objetivo = mascarador.mascarar(comando.objetivo());
        String area = comando.areaInteresse() == null ? "" : " " + mascarador.mascarar(comando.areaInteresse());
        String sufixoNivel = NivelCompetencia.conhecido(nivel) ? " nível " + nivel : "";
        List<TrechoDocumento> trechos = new ArrayList<>(baseConhecimento.buscar(objetivo + area + sufixoNivel, 10));
        if (NivelCompetencia.conhecido(nivel)) {
            trechos.addAll(baseConhecimento.buscar("curso nível indicado " + nivel + " " + objetivo + area, 15));
        }

        // 3. Seleção pelas regras da Política de Trilhas
        List<TrechoDocumento> trechosCursos = selecionarCursos(trechos, nivel, avisos);
        List<TrechoDocumento> politicas = trechos.stream()
                .filter(t -> !t.ehCurso())
                .collect(Collectors.toMap(t -> t.documento() + "#" + t.secao(), t -> t, (a, b) -> a, LinkedHashMap::new))
                .values().stream()
                .sorted(Comparator.comparingDouble(TrechoDocumento::score).reversed())
                .limit(3)
                .toList();

        List<FonteConsultada> fontes = new ArrayList<>();
        List<CursoRecomendado> cursos = new ArrayList<>();
        for (TrechoDocumento t : trechosCursos) {
            int indice = fontes.size() + 1;
            fontes.add(fonte(indice, t));
            cursos.add(new CursoRecomendado(
                    t.atributo("codigo"), t.atributo("tituloCurso"), t.atributo("nivel"), t.atributo("cargaHoraria"),
                    arredondar(t.score()), motivo(t, nivel), indice));
        }
        for (TrechoDocumento t : politicas) {
            fontes.add(fonte(fontes.size() + 1, t));
        }

        // 4. Generation
        String justificativa = null;
        String geradoPor = "Regras + recuperação de documentos (LLM não utilizado)";
        if (usarLlm && !cursos.isEmpty()) {
            Optional<String> texto = geradorTexto.gerar(INSTRUCAO_SISTEMA, montarPrompt(nivel, objetivo, cursos, fontes));
            if (texto.isPresent()) {
                justificativa = texto.get();
                geradoPor = geradorTexto.descricaoModelo();
            } else {
                avisos.add("LLM indisponível no momento: justificativa gerada por regras.");
            }
        }
        if (justificativa == null) {
            justificativa = justificativaPorRegras(nivel, objetivo, cursos, fontes);
        }
        return new Recomendacao(comando.colaboradorId(), nivel, origemNivel, cursos, justificativa, geradoPor, fontes, avisos);
    }

    private List<TrechoDocumento> selecionarCursos(List<TrechoDocumento> trechos, String nivel, List<String> avisos) {
        Map<String, TrechoDocumento> porCodigo = new LinkedHashMap<>();
        trechos.stream()
                .filter(TrechoDocumento::ehCurso)
                .sorted(Comparator.comparingDouble((TrechoDocumento t) -> pontuacao(t, nivel)).reversed())
                .forEach(t -> porCodigo.putIfAbsent(t.atributo("codigo"), t));

        List<TrechoDocumento> compativeis = porCodigo.values().stream()
                .filter(t -> NivelCompetencia.compativel(nivel, t.atributo("nivel")))
                .limit(MAX_CURSOS)
                .toList();
        if (!compativeis.isEmpty()) {
            return compativeis;
        }
        avisos.add("Nenhum curso compatível com o nível encontrado; exibindo os mais relevantes.");
        return porCodigo.values().stream().limit(MAX_CURSOS).toList();
    }

    /** Relevância semântica + bônus quando o curso é exatamente do nível do colaborador. */
    private static double pontuacao(TrechoDocumento t, String nivel) {
        return t.score() + (nivel.equals(t.atributo("nivel")) ? 0.05 : 0.0);
    }

    private static String motivo(TrechoDocumento t, String nivel) {
        String compat = NivelCompetencia.conhecido(nivel)
                ? "Nível " + t.atributo("nivel") + " compatível com " + nivel
                : "Nível " + t.atributo("nivel");
        return compat + ". Competências: " + t.atributo("competencias") + ".";
    }

    private static String montarPrompt(String nivel, String objetivo, List<CursoRecomendado> cursos, List<FonteConsultada> fontes) {
        StringBuilder sb = new StringBuilder();
        sb.append("Nível de competência: ").append(nivel).append('\n');
        sb.append("Objetivo do colaborador: ").append(objetivo).append('\n');
        sb.append("Cursos pré-selecionados pelo sistema: ");
        sb.append(cursos.stream().map(c -> c.codigo() + " (" + c.titulo() + ")").collect(Collectors.joining(", ")));
        sb.append("\n\nCONTEXTO:\n");
        for (FonteConsultada f : fontes) {
            sb.append('[').append(f.indice()).append("] (").append(f.documento()).append(" › ").append(f.secao()).append(") ")
                    .append(f.trecho()).append('\n');
        }
        sb.append("\nExplique por que esses cursos são recomendados e em que ordem cursá-los.");
        return sb.toString();
    }

    private static String justificativaPorRegras(String nivel, String objetivo, List<CursoRecomendado> cursos, List<FonteConsultada> fontes) {
        if (cursos.isEmpty()) {
            return "Não foram encontrados cursos no catálogo institucional relacionados ao objetivo informado.";
        }
        String lista = cursos.stream()
                .map(c -> c.codigo() + " — " + c.titulo() + " [" + c.fonte() + "]")
                .collect(Collectors.joining("; "));
        String regras = fontes.stream()
                .filter(f -> f.indice() > cursos.size())
                .map(f -> f.secao() + " [" + f.indice() + "]")
                .collect(Collectors.joining(", "));
        String nivelTexto = NivelCompetencia.conhecido(nivel) ? "Para o nível " + nivel + ", " : "";
        return nivelTexto + "os cursos recomendados para o objetivo \"" + objetivo + "\" são: " + lista + ". "
                + "A seleção respeita a progressão por nível e o limite de " + MAX_CURSOS + " cursos simultâneos"
                + (regras.isEmpty() ? "." : ", conforme " + regras + ".");
    }

    private static FonteConsultada fonte(int indice, TrechoDocumento t) {
        String texto = t.texto().replaceAll("\\s+", " ").trim();
        return new FonteConsultada(indice, t.documento(), t.secao(), arredondar(t.score()),
                texto.length() > 420 ? texto.substring(0, 420) + "…" : texto);
    }

    private static double arredondar(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
