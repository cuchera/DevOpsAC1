package br.com.trilhaia.orquestrador.seguranca;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Trilha de auditoria: quem acessou o quê, por qual agente/ferramenta e com qual decisão (RNF03). */
@Entity
@Table(name = "auditoria_acesso")
public class AuditoriaRegistro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Instant ocorridoEm;
    private String usuarioId;
    private String papeis;
    private String acao;
    private String recurso;
    private String decisao;

    @Column(length = 2000)
    private String detalhe;

    protected AuditoriaRegistro() {
    }

    public AuditoriaRegistro(String usuarioId, String papeis, String acao, String recurso, String decisao, String detalhe) {
        this.ocorridoEm = Instant.now();
        this.usuarioId = usuarioId;
        this.papeis = papeis;
        this.acao = acao;
        this.recurso = recurso;
        this.decisao = decisao;
        this.detalhe = detalhe == null ? null : detalhe.substring(0, Math.min(detalhe.length(), 2000));
    }

    public Long getId() { return id; }
    public Instant getOcorridoEm() { return ocorridoEm; }
    public String getUsuarioId() { return usuarioId; }
    public String getPapeis() { return papeis; }
    public String getAcao() { return acao; }
    public String getRecurso() { return recurso; }
    public String getDecisao() { return decisao; }
    public String getDetalhe() { return detalhe; }
}
