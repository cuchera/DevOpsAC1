package br.com.trilhaia.orquestrador.agente.adapter.out.persistence;

import br.com.trilhaia.orquestrador.agente.domain.NaturezaAcao;
import br.com.trilhaia.orquestrador.agente.domain.StatusAcao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "acao_planejada")
public class AcaoPlanejadaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "plano_id")
    private PlanoOrientacaoEntity plano;

    private String codigo;
    private int ordem;
    private String agente;
    private String ferramenta;
    @Column(length = 500)
    private String descricao;
    @Enumerated(EnumType.STRING)
    private NaturezaAcao natureza;
    @Column(length = 500)
    private String dadosAcessados;
    @Column(length = 4000)
    private String parametrosJson;
    @Enumerated(EnumType.STRING)
    private StatusAcao status;
    @Column(length = 20000)
    private String resultado;
    @Column(length = 500)
    private String avisoPolitica;

    public Long getId() { return id; }
    public PlanoOrientacaoEntity getPlano() { return plano; }
    public void setPlano(PlanoOrientacaoEntity plano) { this.plano = plano; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public int getOrdem() { return ordem; }
    public void setOrdem(int ordem) { this.ordem = ordem; }
    public String getAgente() { return agente; }
    public void setAgente(String agente) { this.agente = agente; }
    public String getFerramenta() { return ferramenta; }
    public void setFerramenta(String ferramenta) { this.ferramenta = ferramenta; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public NaturezaAcao getNatureza() { return natureza; }
    public void setNatureza(NaturezaAcao natureza) { this.natureza = natureza; }
    public String getDadosAcessados() { return dadosAcessados; }
    public void setDadosAcessados(String dadosAcessados) { this.dadosAcessados = dadosAcessados; }
    public String getParametrosJson() { return parametrosJson; }
    public void setParametrosJson(String parametrosJson) { this.parametrosJson = parametrosJson; }
    public StatusAcao getStatus() { return status; }
    public void setStatus(StatusAcao status) { this.status = status; }
    public String getResultado() { return resultado; }
    public void setResultado(String resultado) { this.resultado = resultado; }
    public String getAvisoPolitica() { return avisoPolitica; }
    public void setAvisoPolitica(String avisoPolitica) { this.avisoPolitica = avisoPolitica; }
}
