package br.com.trilhaia.orquestrador.agente.adapter.out.persistence;

import br.com.trilhaia.orquestrador.agente.domain.StatusPlano;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "plano_orientacao")
public class PlanoOrientacaoEntity {

    @Id
    private UUID id;
    private Long colaboradorId;
    @Column(length = 500)
    private String objetivo;
    private String nivelInformado;
    private String solicitanteId;
    private Instant criadoEm;
    @Enumerated(EnumType.STRING)
    private StatusPlano status;
    private Instant decididoEm;
    @Column(length = 4000)
    private String resumo;
    private String geradoPor;

    @OneToMany(mappedBy = "plano", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("ordem ASC")
    private List<AcaoPlanejadaEntity> acoes = new ArrayList<>();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Long getColaboradorId() { return colaboradorId; }
    public void setColaboradorId(Long colaboradorId) { this.colaboradorId = colaboradorId; }
    public String getObjetivo() { return objetivo; }
    public void setObjetivo(String objetivo) { this.objetivo = objetivo; }
    public String getNivelInformado() { return nivelInformado; }
    public void setNivelInformado(String nivelInformado) { this.nivelInformado = nivelInformado; }
    public String getSolicitanteId() { return solicitanteId; }
    public void setSolicitanteId(String solicitanteId) { this.solicitanteId = solicitanteId; }
    public Instant getCriadoEm() { return criadoEm; }
    public void setCriadoEm(Instant criadoEm) { this.criadoEm = criadoEm; }
    public StatusPlano getStatus() { return status; }
    public void setStatus(StatusPlano status) { this.status = status; }
    public Instant getDecididoEm() { return decididoEm; }
    public void setDecididoEm(Instant decididoEm) { this.decididoEm = decididoEm; }
    public String getResumo() { return resumo; }
    public void setResumo(String resumo) { this.resumo = resumo; }
    public String getGeradoPor() { return geradoPor; }
    public void setGeradoPor(String geradoPor) { this.geradoPor = geradoPor; }
    public List<AcaoPlanejadaEntity> getAcoes() { return acoes; }
}
