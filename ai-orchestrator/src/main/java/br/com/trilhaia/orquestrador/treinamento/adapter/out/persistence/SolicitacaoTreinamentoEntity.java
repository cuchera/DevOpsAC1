package br.com.trilhaia.orquestrador.treinamento.adapter.out.persistence;

import br.com.trilhaia.orquestrador.treinamento.domain.StatusTreinamento;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "solicitacao_treinamento")
public class SolicitacaoTreinamentoEntity {

    @Id
    private UUID id;
    private String algoritmo;
    private int quantidadeAmostras;
    private boolean ativarModelo;
    @Column(length = 500)
    private String descricao;
    private String solicitanteId;
    private Instant criadaEm;
    @Enumerated(EnumType.STRING)
    private StatusTreinamento status;
    private int progresso;
    @Column(length = 1000)
    private String ultimaMensagem;
    private Integer versaoModelo;
    private Double acuracia;
    private int tentativasEnvio;
    private Instant atualizadaEm;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "solicitacao_treinamento_evento", joinColumns = @JoinColumn(name = "solicitacao_id"))
    @OrderColumn(name = "ordem")
    private List<EventoStatusEmbeddable> historico = new ArrayList<>();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getAlgoritmo() { return algoritmo; }
    public void setAlgoritmo(String algoritmo) { this.algoritmo = algoritmo; }
    public int getQuantidadeAmostras() { return quantidadeAmostras; }
    public void setQuantidadeAmostras(int quantidadeAmostras) { this.quantidadeAmostras = quantidadeAmostras; }
    public boolean isAtivarModelo() { return ativarModelo; }
    public void setAtivarModelo(boolean ativarModelo) { this.ativarModelo = ativarModelo; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public String getSolicitanteId() { return solicitanteId; }
    public void setSolicitanteId(String solicitanteId) { this.solicitanteId = solicitanteId; }
    public Instant getCriadaEm() { return criadaEm; }
    public void setCriadaEm(Instant criadaEm) { this.criadaEm = criadaEm; }
    public StatusTreinamento getStatus() { return status; }
    public void setStatus(StatusTreinamento status) { this.status = status; }
    public int getProgresso() { return progresso; }
    public void setProgresso(int progresso) { this.progresso = progresso; }
    public String getUltimaMensagem() { return ultimaMensagem; }
    public void setUltimaMensagem(String ultimaMensagem) { this.ultimaMensagem = ultimaMensagem; }
    public Integer getVersaoModelo() { return versaoModelo; }
    public void setVersaoModelo(Integer versaoModelo) { this.versaoModelo = versaoModelo; }
    public Double getAcuracia() { return acuracia; }
    public void setAcuracia(Double acuracia) { this.acuracia = acuracia; }
    public int getTentativasEnvio() { return tentativasEnvio; }
    public void setTentativasEnvio(int tentativasEnvio) { this.tentativasEnvio = tentativasEnvio; }
    public Instant getAtualizadaEm() { return atualizadaEm; }
    public void setAtualizadaEm(Instant atualizadaEm) { this.atualizadaEm = atualizadaEm; }
    public List<EventoStatusEmbeddable> getHistorico() { return historico; }
}
