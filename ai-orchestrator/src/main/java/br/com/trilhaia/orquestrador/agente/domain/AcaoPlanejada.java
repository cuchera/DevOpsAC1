package br.com.trilhaia.orquestrador.agente.domain;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Ação proposta por um agente. Fica PROPOSTA até o usuário decidir (RF04).
 * O usuário vê, antes de autorizar, a ferramenta e os dados que serão acessados.
 */
public class AcaoPlanejada {

    private String codigo;
    private final int ordem;
    private final String agente;
    private final String ferramenta;
    private final String descricao;
    private final NaturezaAcao natureza;
    private final String dadosAcessados;
    private final Map<String, Object> parametros;
    private StatusAcao status;
    private String resultado;
    private String avisoPolitica;

    public AcaoPlanejada(String codigo, int ordem, String agente, String ferramenta, String descricao,
                         NaturezaAcao natureza, String dadosAcessados, Map<String, Object> parametros,
                         StatusAcao status, String resultado, String avisoPolitica) {
        this.codigo = codigo;
        this.ordem = ordem;
        this.agente = agente;
        this.ferramenta = ferramenta;
        this.descricao = descricao;
        this.natureza = natureza;
        this.dadosAcessados = dadosAcessados;
        this.parametros = new LinkedHashMap<>(parametros);
        this.status = status;
        this.resultado = resultado;
        this.avisoPolitica = avisoPolitica;
    }

    public static AcaoPlanejada proposta(int ordem, String agente, String ferramenta, String descricao,
                                         NaturezaAcao natureza, String dadosAcessados, Map<String, Object> parametros) {
        return new AcaoPlanejada(null, ordem, agente, ferramenta, descricao, natureza, dadosAcessados, parametros,
                StatusAcao.PROPOSTA, null, null);
    }

    void definirCodigo(String codigo) {
        this.codigo = codigo;
    }

    public void anotarAvisoPolitica(String aviso) {
        this.avisoPolitica = aviso;
    }

    public void executada(String resultado) {
        this.status = StatusAcao.EXECUTADA;
        this.resultado = resultado;
    }

    public void naoAutorizada() {
        this.status = StatusAcao.NAO_AUTORIZADA;
        this.resultado = "Ação não autorizada pelo usuário; nada foi executado.";
    }

    public void bloqueadaPelaPolitica(String motivo) {
        this.status = StatusAcao.BLOQUEADA_POLITICA;
        this.resultado = motivo;
    }

    public void falhou(String erro) {
        this.status = StatusAcao.FALHOU;
        this.resultado = erro;
    }

    public String getCodigo() { return codigo; }
    public int getOrdem() { return ordem; }
    public String getAgente() { return agente; }
    public String getFerramenta() { return ferramenta; }
    public String getDescricao() { return descricao; }
    public NaturezaAcao getNatureza() { return natureza; }
    public String getDadosAcessados() { return dadosAcessados; }
    public Map<String, Object> getParametros() { return parametros; }
    public StatusAcao getStatus() { return status; }
    public String getResultado() { return resultado; }
    public String getAvisoPolitica() { return avisoPolitica; }
}
