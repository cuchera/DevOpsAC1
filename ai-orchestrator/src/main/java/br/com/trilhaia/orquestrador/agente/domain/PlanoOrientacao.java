package br.com.trilhaia.orquestrador.agente.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Plano coordenado pelos agentes de IA (RF04 — Luiz).
 * Invariante central: nenhuma ação é executada enquanto o plano não for autorizado.
 */
public class PlanoOrientacao {

    private final UUID id;
    private final Long colaboradorId;
    private final String objetivo;
    private final String nivelInformado;
    private final String solicitanteId;
    private final Instant criadoEm;
    private StatusPlano status;
    private Instant decididoEm;
    private String resumo;
    private String geradoPor;
    private final List<AcaoPlanejada> acoes;

    public PlanoOrientacao(UUID id, Long colaboradorId, String objetivo, String nivelInformado, String solicitanteId,
                           Instant criadoEm, StatusPlano status, Instant decididoEm, String resumo, String geradoPor,
                           List<AcaoPlanejada> acoes) {
        this.id = id;
        this.colaboradorId = colaboradorId;
        this.objetivo = objetivo;
        this.nivelInformado = nivelInformado;
        this.solicitanteId = solicitanteId;
        this.criadoEm = criadoEm;
        this.status = status;
        this.decididoEm = decididoEm;
        this.resumo = resumo;
        this.geradoPor = geradoPor;
        this.acoes = new ArrayList<>(acoes);
        this.acoes.sort(Comparator.comparingInt(AcaoPlanejada::getOrdem));
    }

    public static PlanoOrientacao novo(Long colaboradorId, String objetivo, String nivelInformado,
                                       String solicitanteId, List<AcaoPlanejada> propostas) {
        if (propostas.isEmpty()) {
            throw new IllegalArgumentException("Os agentes não propuseram nenhuma ação.");
        }
        PlanoOrientacao plano = new PlanoOrientacao(UUID.randomUUID(), colaboradorId, objetivo, nivelInformado,
                solicitanteId, Instant.now(), StatusPlano.AGUARDANDO_AUTORIZACAO, null, null, null, propostas);
        for (int i = 0; i < plano.acoes.size(); i++) {
            plano.acoes.get(i).definirCodigo("A" + (i + 1));
        }
        return plano;
    }

    public void exigirAguardandoAutorizacao() {
        if (status != StatusPlano.AGUARDANDO_AUTORIZACAO) {
            throw new IllegalStateException("Plano já decidido (status " + status + ").");
        }
    }

    public void rejeitar() {
        exigirAguardandoAutorizacao();
        acoes.forEach(AcaoPlanejada::naoAutorizada);
        status = StatusPlano.REJEITADO;
        decididoEm = Instant.now();
        resumo = "Plano rejeitado pelo usuário. Nenhuma ação foi executada.";
        geradoPor = "usuário";
    }

    public void concluirExecucao(String resumo, String geradoPor) {
        exigirAguardandoAutorizacao();
        this.status = StatusPlano.EXECUTADO;
        this.decididoEm = Instant.now();
        this.resumo = resumo;
        this.geradoPor = geradoPor;
    }

    public UUID getId() { return id; }
    public Long getColaboradorId() { return colaboradorId; }
    public String getObjetivo() { return objetivo; }
    public String getNivelInformado() { return nivelInformado; }
    public String getSolicitanteId() { return solicitanteId; }
    public Instant getCriadoEm() { return criadoEm; }
    public StatusPlano getStatus() { return status; }
    public Instant getDecididoEm() { return decididoEm; }
    public String getResumo() { return resumo; }
    public String getGeradoPor() { return geradoPor; }
    public List<AcaoPlanejada> getAcoes() { return Collections.unmodifiableList(acoes); }
}
