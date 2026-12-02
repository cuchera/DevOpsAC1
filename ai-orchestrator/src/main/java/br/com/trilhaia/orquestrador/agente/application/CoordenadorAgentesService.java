package br.com.trilhaia.orquestrador.agente.application;

import br.com.trilhaia.orquestrador.agente.application.agentes.AgenteAcompanhamento;
import br.com.trilhaia.orquestrador.agente.application.agentes.AgenteOrientador;
import br.com.trilhaia.orquestrador.agente.application.agentes.ContextoOrientacao;
import br.com.trilhaia.orquestrador.agente.application.port.out.PlanoOrientacaoRepositoryPort;
import br.com.trilhaia.orquestrador.agente.domain.AcaoPlanejada;
import br.com.trilhaia.orquestrador.agente.domain.PlanoOrientacao;
import br.com.trilhaia.orquestrador.agente.domain.StatusAcao;
import br.com.trilhaia.orquestrador.agente.ferramentas.CatalogoFerramentas;
import br.com.trilhaia.orquestrador.compartilhado.llm.GeradorTextoPort;
import br.com.trilhaia.orquestrador.compartilhado.ml.PerfilCompetencia;
import br.com.trilhaia.orquestrador.compartilhado.web.RecursoNaoEncontradoException;
import br.com.trilhaia.orquestrador.seguranca.AuditoriaService;
import br.com.trilhaia.orquestrador.seguranca.MascaradorDadosPessoais;
import br.com.trilhaia.orquestrador.seguranca.PoliticaAcessoFerramentas;
import br.com.trilhaia.orquestrador.seguranca.UsuarioAutenticado;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Agente coordenador (RF04 — Luiz). Fluxo human-in-the-loop:
 *
 *  1. criarPlano  → os agentes especialistas PROPÕEM ações (nada é executado);
 *  2. o usuário vê ferramentas e dados envolvidos e AUTORIZA todas, algumas ou nenhuma;
 *  3. decidir     → para cada ação autorizada: checa a política (RNF03), executa a Tool do
 *                   Spring AI, encadeia resultados (nível classificado → trilha) e audita;
 *  4. o LLM resume o resultado a partir de dados MASCARADOS (sem dados pessoais).
 */
@Service
public class CoordenadorAgentesService {

    private static final String INSTRUCAO_SISTEMA = """
            Você é o agente coordenador de orientação da TrilhaIA.
            Resuma para o colaborador, em português do Brasil e em no máximo 5 frases,
            o que foi feito no plano de desenvolvimento e os próximos passos.
            Use apenas os RESULTADOS fornecidos. Não mencione dados pessoais.
            """;

    private final AgenteAcompanhamento agenteAcompanhamento;
    private final AgenteOrientador agenteOrientador;
    private final PlanoOrientacaoRepositoryPort repositorio;
    private final CatalogoFerramentas ferramentas;
    private final PoliticaAcessoFerramentas politica;
    private final AuditoriaService auditoria;
    private final GeradorTextoPort geradorTexto;
    private final MascaradorDadosPessoais mascarador;
    private final ObjectMapper objectMapper;

    public CoordenadorAgentesService(AgenteAcompanhamento agenteAcompanhamento, AgenteOrientador agenteOrientador,
                                     PlanoOrientacaoRepositoryPort repositorio, CatalogoFerramentas ferramentas,
                                     PoliticaAcessoFerramentas politica, AuditoriaService auditoria,
                                     GeradorTextoPort geradorTexto, MascaradorDadosPessoais mascarador,
                                     ObjectMapper objectMapper) {
        this.agenteAcompanhamento = agenteAcompanhamento;
        this.agenteOrientador = agenteOrientador;
        this.repositorio = repositorio;
        this.ferramentas = ferramentas;
        this.politica = politica;
        this.auditoria = auditoria;
        this.geradorTexto = geradorTexto;
        this.mascarador = mascarador;
        this.objectMapper = objectMapper;
    }

    public PlanoOrientacao criarPlano(Long colaboradorId, String objetivo, String nivel, PerfilCompetencia perfil,
                                      UsuarioAutenticado usuario) {
        usuario.exigirAcessoAoColaborador(colaboradorId);
        ContextoOrientacao contexto = new ContextoOrientacao(colaboradorId, objetivo, nivel, perfil);

        List<AcaoPlanejada> propostas = new ArrayList<>();
        propostas.addAll(agenteAcompanhamento.proporAcoes(contexto));
        propostas.addAll(agenteOrientador.proporAcoes(contexto));

        PlanoOrientacao plano = PlanoOrientacao.novo(colaboradorId, objetivo, nivel, usuario.id(), propostas);
        // transparência: o usuário já vê, antes de autorizar, o que a política vai bloquear
        for (AcaoPlanejada acao : plano.getAcoes()) {
            PoliticaAcessoFerramentas.Decisao decisao = politica.avaliar(usuario, acao.getFerramenta(), colaboradorId);
            if (!decisao.permitido()) {
                acao.anotarAvisoPolitica(decisao.motivo());
            }
        }
        repositorio.salvar(plano);
        auditoria.registrar(usuario, "AGENTE_PLANO_PROPOSTO", "plano:" + plano.getId(), "AGUARDANDO_AUTORIZACAO",
                "acoes=" + plano.getAcoes().stream().map(AcaoPlanejada::getFerramenta).collect(Collectors.joining(",")));
        return plano;
    }

    public PlanoOrientacao decidir(UUID planoId, boolean autorizado, Set<String> acoesAutorizadas,
                                   UsuarioAutenticado usuario) {
        PlanoOrientacao plano = buscar(planoId, usuario);
        plano.exigirAguardandoAutorizacao();

        if (!autorizado) {
            plano.rejeitar();
            repositorio.salvar(plano);
            auditoria.registrar(usuario, "AGENTE_PLANO_REJEITADO", "plano:" + planoId, "NEGADO_PELO_USUARIO", null);
            return plano;
        }

        Map<String, String> memoria = new LinkedHashMap<>();
        memoria.put("nivel", plano.getNivelInformado() == null ? "NAO_INFORMADO" : plano.getNivelInformado());

        for (AcaoPlanejada acao : plano.getAcoes()) {
            String recurso = "plano:" + planoId + "/" + acao.getCodigo() + "/" + acao.getFerramenta();
            if (acoesAutorizadas != null && !acoesAutorizadas.contains(acao.getCodigo())) {
                acao.naoAutorizada();
                auditoria.registrar(usuario, "AGENTE_FERRAMENTA", recurso, "NAO_AUTORIZADA_PELO_USUARIO", null);
                continue;
            }
            PoliticaAcessoFerramentas.Decisao decisao = politica.avaliar(usuario, acao.getFerramenta(), plano.getColaboradorId());
            if (!decisao.permitido()) {
                acao.bloqueadaPelaPolitica(decisao.motivo());
                auditoria.registrar(usuario, "AGENTE_FERRAMENTA", recurso, "BLOQUEADA_POLITICA", decisao.motivo());
                continue;
            }
            try {
                String argumentos = objectMapper.writeValueAsString(resolverParametros(acao.getParametros(), memoria));
                String resultado = ferramentas.executar(acao.getFerramenta(), argumentos);
                acao.executada(resultado);
                lembrar(acao.getFerramenta(), resultado, memoria);
                auditoria.registrar(usuario, "AGENTE_FERRAMENTA", recurso, "EXECUTADA", null);
            } catch (Exception e) {
                String erro = e.getCause() != null ? e.getCause().getMessage() : e.getMessage();
                acao.falhou("Falha ao executar: " + erro);
                auditoria.registrar(usuario, "AGENTE_FERRAMENTA", recurso, "FALHOU", erro);
            }
        }

        String resultados = plano.getAcoes().stream()
                .map(a -> a.getCodigo() + " " + a.getFerramenta() + " → " + a.getStatus() + ": " + resumir(a.getResultado()))
                .collect(Collectors.joining("\n"));
        String resultadosSeguros = mascarador.mascarar(resultados);
        Optional<String> resumoLlm = geradorTexto.gerar(INSTRUCAO_SISTEMA,
                "Objetivo: " + mascarador.mascarar(plano.getObjetivo()) + "\nRESULTADOS:\n" + resultadosSeguros);

        plano.concluirExecucao(
                resumoLlm.orElseGet(() -> resumoPorRegras(plano)),
                resumoLlm.isPresent() ? geradorTexto.descricaoModelo() : "Regras (LLM indisponível)");
        repositorio.salvar(plano);
        return plano;
    }

    public PlanoOrientacao buscar(UUID planoId, UsuarioAutenticado usuario) {
        PlanoOrientacao plano = repositorio.buscarPorId(planoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Plano " + planoId + " não encontrado"));
        usuario.exigirAcessoAoColaborador(plano.getColaboradorId());
        return plano;
    }

    public List<PlanoOrientacao> listar(Long colaboradorId, UsuarioAutenticado usuario) {
        if (colaboradorId != null) {
            usuario.exigirAcessoAoColaborador(colaboradorId);
            return repositorio.listarPorColaborador(colaboradorId);
        }
        if (usuario.ehGestorOuAdmin()) {
            return repositorio.listarRecentes();
        }
        return usuario.colaboradorId() == null ? List.of() : repositorio.listarPorColaborador(usuario.colaboradorId());
    }

    private static Map<String, Object> resolverParametros(Map<String, Object> parametros, Map<String, String> memoria) {
        Map<String, Object> resolvidos = new LinkedHashMap<>();
        parametros.forEach((chave, valor) -> {
            if (AgenteOrientador.MARCADOR_NIVEL.equals(valor)) {
                resolvidos.put(chave, memoria.get("nivel"));
            } else {
                resolvidos.put(chave, valor);
            }
        });
        return resolvidos;
    }

    private void lembrar(String ferramenta, String resultado, Map<String, String> memoria) {
        if (!"classificarCompetencia".equals(ferramenta)) {
            return;
        }
        try {
            JsonNode no = objectMapper.readTree(resultado);
            if (no.hasNonNull("nivel")) {
                memoria.put("nivel", no.get("nivel").asText());
            }
        } catch (Exception ignorado) {
            // resultado não-JSON: mantém o nível anterior
        }
    }

    private String resumoPorRegras(PlanoOrientacao plano) {
        long executadas = plano.getAcoes().stream().filter(a -> a.getStatus() == StatusAcao.EXECUTADA).count();
        String cursos = plano.getAcoes().stream()
                .filter(a -> "recomendarTrilha".equals(a.getFerramenta()) && a.getStatus() == StatusAcao.EXECUTADA)
                .findFirst()
                .map(a -> extrairCursos(a.getResultado()))
                .orElse("");
        return executadas + " de " + plano.getAcoes().size() + " ações foram executadas com autorização. "
                + (cursos.isEmpty() ? "" : "Trilha sugerida: " + cursos + ". ")
                + "Ações não autorizadas ou bloqueadas pela política não acessaram nenhum dado.";
    }

    private String extrairCursos(String json) {
        try {
            List<String> codigos = new ArrayList<>();
            objectMapper.readTree(json).path("cursos").forEach(c -> codigos.add(c.path("codigo").asText()));
            return String.join(", ", codigos);
        } catch (Exception e) {
            return "";
        }
    }

    private static String resumir(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.length() > 600 ? texto.substring(0, 600) + "…" : texto;
    }
}
