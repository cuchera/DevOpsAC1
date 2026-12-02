package br.com.trilhaia.orquestrador.agente.ferramentas;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

/** Registros escritos pelas ferramentas dos agentes: plano de PDI e checkpoints. */
@Entity
@Table(name = "registro_acompanhamento")
public class RegistroAcompanhamentoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long colaboradorId;
    private String tipo;
    @Column(length = 1000)
    private String descricao;
    private LocalDate dataPrevista;
    private Instant criadoEm;

    protected RegistroAcompanhamentoEntity() {
    }

    public RegistroAcompanhamentoEntity(Long colaboradorId, String tipo, String descricao, LocalDate dataPrevista) {
        this.colaboradorId = colaboradorId;
        this.tipo = tipo;
        this.descricao = descricao;
        this.dataPrevista = dataPrevista;
        this.criadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public Long getColaboradorId() { return colaboradorId; }
    public String getTipo() { return tipo; }
    public String getDescricao() { return descricao; }
    public LocalDate getDataPrevista() { return dataPrevista; }
    public Instant getCriadoEm() { return criadoEm; }
}
