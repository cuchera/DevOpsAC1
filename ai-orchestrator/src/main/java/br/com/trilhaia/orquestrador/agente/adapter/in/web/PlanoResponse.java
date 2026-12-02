package br.com.trilhaia.orquestrador.agente.adapter.in.web;

import br.com.trilhaia.orquestrador.agente.domain.AcaoPlanejada;
import br.com.trilhaia.orquestrador.agente.domain.PlanoOrientacao;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record PlanoResponse(
        UUID id,
        Long colaboradorId,
        String objetivo,
        String status,
        String solicitanteId,
        Instant criadoEm,
        Instant decididoEm,
        String resumo,
        String geradoPor,
        List<Acao> acoes
) {
    public record Acao(String codigo, String agente, String ferramenta, String descricao, String natureza,
                       String dadosAcessados, Map<String, Object> parametros, String status, String resultado,
                       String avisoPolitica) {
        static Acao de(AcaoPlanejada a) {
            return new Acao(a.getCodigo(), a.getAgente(), a.getFerramenta(), a.getDescricao(), a.getNatureza().name(),
                    a.getDadosAcessados(), a.getParametros(), a.getStatus().name(), a.getResultado(), a.getAvisoPolitica());
        }
    }

    public static PlanoResponse de(PlanoOrientacao p) {
        return new PlanoResponse(p.getId(), p.getColaboradorId(), p.getObjetivo(), p.getStatus().name(),
                p.getSolicitanteId(), p.getCriadoEm(), p.getDecididoEm(), p.getResumo(), p.getGeradoPor(),
                p.getAcoes().stream().map(Acao::de).toList());
    }
}
