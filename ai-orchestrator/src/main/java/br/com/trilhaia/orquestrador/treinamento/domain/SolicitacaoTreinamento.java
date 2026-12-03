package br.com.trilhaia.orquestrador.treinamento.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Agregado do RF05/RNF02 (Ariane). Regras de negócio puras (sem Spring/JPA):
 *  - a solicitação é aceita e persistida mesmo com o ML ou o broker fora (RNF02);
 *  - atualizações fora de ordem ou após o fim são ignoradas (idempotência);
 *  - todo avanço gera um evento na linha do tempo.
 */
public class SolicitacaoTreinamento {

    public static final Set<String> ALGORITMOS = Set.of("random_forest", "decision_tree", "logistic_regression");

    private final UUID id;
    private final String algoritmo;
    private final int quantidadeAmostras;
    private final boolean ativarModelo;
    private final String descricao;
    private final String solicitanteId;
    private final Instant criadaEm;
    private StatusTreinamento status;
    private int progresso;
    private String ultimaMensagem;
    private Integer versaoModelo;
    private Double acuracia;
    private int tentativasEnvio;
    private Instant atualizadaEm;
    private final List<EventoStatus> historico;

    public SolicitacaoTreinamento(UUID id, String algoritmo, int quantidadeAmostras, boolean ativarModelo,
                                  String descricao, String solicitanteId, Instant criadaEm, StatusTreinamento status,
                                  int progresso, String ultimaMensagem, Integer versaoModelo, Double acuracia,
                                  int tentativasEnvio, Instant atualizadaEm, List<EventoStatus> historico) {
        this.id = id;
        this.algoritmo = algoritmo;
        this.quantidadeAmostras = quantidadeAmostras;
        this.ativarModelo = ativarModelo;
        this.descricao = descricao;
        this.solicitanteId = solicitanteId;
        this.criadaEm = criadaEm;
        this.status = status;
        this.progresso = progresso;
        this.ultimaMensagem = ultimaMensagem;
        this.versaoModelo = versaoModelo;
        this.acuracia = acuracia;
        this.tentativasEnvio = tentativasEnvio;
        this.atualizadaEm = atualizadaEm;
        this.historico = new ArrayList<>(historico);
    }

    public static SolicitacaoTreinamento nova(String algoritmo, int quantidadeAmostras, boolean ativarModelo,
                                             String descricao, String solicitanteId) {
        if (algoritmo == null || !ALGORITMOS.contains(algoritmo)) {
            throw new IllegalArgumentException("Algoritmo inválido. Use um de " + ALGORITMOS);
        }
        if (quantidadeAmostras < 500 || quantidadeAmostras > 200_000) {
            throw new IllegalArgumentException("quantidadeAmostras deve estar entre 500 e 200000.");
        }
        Instant agora = Instant.now();
        SolicitacaoTreinamento s = new SolicitacaoTreinamento(UUID.randomUUID(), algoritmo, quantidadeAmostras,
                ativarModelo, descricao, solicitanteId, agora, StatusTreinamento.PENDENTE_ENVIO, 0,
                "Solicitação registrada", null, null, 0, agora, List.of());
        s.registrar(StatusTreinamento.PENDENTE_ENVIO, 0, "Solicitação registrada e aceita", agora);
        return s;
    }

    /** Marcada antes de publicar: evita sobrescrever um status mais novo vindo do ML. */
    public void marcarNaFila() {
        if (status == StatusTreinamento.PENDENTE_ENVIO) {
            tentativasEnvio++;
            status = StatusTreinamento.NA_FILA;
            registrar(StatusTreinamento.NA_FILA, 0,
                    "Publicada na fila; aguardando o serviço de ML", Instant.now());
        }
    }

    /** Broker indisponível: volta para PENDENTE_ENVIO e o agendador reenviará (outbox). */
    public void reverterParaPendente(String motivo) {
        if (status == StatusTreinamento.NA_FILA) {
            status = StatusTreinamento.PENDENTE_ENVIO;
            ultimaMensagem = "Aguardando reenvio: " + motivo;
            atualizadaEm = Instant.now();
            if (tentativasEnvio == 1) {
                historico.add(new EventoStatus(status, 0, ultimaMensagem, atualizadaEm));
            }
        }
    }

    /** Aplica atualização publicada pelo ml-service. Retorna false se foi ignorada. */
    public boolean aplicarAtualizacao(StatusTreinamento novoStatus, int novoProgresso, String mensagem,
                                      Integer novaVersaoModelo, Double novaAcuracia, Instant ocorridoEm) {
        if (status.finalizado()) {
            return false;
        }
        if (novoStatus.ordinal() < status.ordinal()) {
            return false;
        }
        if (novoStatus == status && novoProgresso <= progresso) {
            return false;
        }
        if (novaVersaoModelo != null) {
            versaoModelo = novaVersaoModelo;
        }
        if (novaAcuracia != null) {
            acuracia = novaAcuracia;
        }
        status = novoStatus;
        registrar(novoStatus, Math.max(0, Math.min(100, novoProgresso)), mensagem,
                ocorridoEm == null ? Instant.now() : ocorridoEm);
        return true;
    }

    private void registrar(StatusTreinamento s, int p, String mensagem, Instant quando) {
        this.progresso = p;
        this.ultimaMensagem = mensagem;
        this.atualizadaEm = quando;
        this.historico.add(new EventoStatus(s, p, mensagem, quando));
    }

    public UUID getId() { return id; }
    public String getAlgoritmo() { return algoritmo; }
    public int getQuantidadeAmostras() { return quantidadeAmostras; }
    public boolean isAtivarModelo() { return ativarModelo; }
    public String getDescricao() { return descricao; }
    public String getSolicitanteId() { return solicitanteId; }
    public Instant getCriadaEm() { return criadaEm; }
    public StatusTreinamento getStatus() { return status; }
    public int getProgresso() { return progresso; }
    public String getUltimaMensagem() { return ultimaMensagem; }
    public Integer getVersaoModelo() { return versaoModelo; }
    public Double getAcuracia() { return acuracia; }
    public int getTentativasEnvio() { return tentativasEnvio; }
    public Instant getAtualizadaEm() { return atualizadaEm; }
    public List<EventoStatus> getHistorico() { return Collections.unmodifiableList(historico); }
}
