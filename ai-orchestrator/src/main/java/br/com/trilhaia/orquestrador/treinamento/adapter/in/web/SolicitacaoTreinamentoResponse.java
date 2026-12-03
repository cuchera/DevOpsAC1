package br.com.trilhaia.orquestrador.treinamento.adapter.in.web;

import br.com.trilhaia.orquestrador.treinamento.domain.EventoStatus;
import br.com.trilhaia.orquestrador.treinamento.domain.SolicitacaoTreinamento;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SolicitacaoTreinamentoResponse(
        UUID id,
        String algoritmo,
        int quantidadeAmostras,
        boolean ativarModelo,
        String descricao,
        String solicitanteId,
        String status,
        int progresso,
        String ultimaMensagem,
        Integer versaoModelo,
        Double acuracia,
        int tentativasEnvio,
        Instant criadaEm,
        Instant atualizadaEm,
        List<EventoStatus> historico
) {
    public static SolicitacaoTreinamentoResponse de(SolicitacaoTreinamento s) {
        return new SolicitacaoTreinamentoResponse(s.getId(), s.getAlgoritmo(), s.getQuantidadeAmostras(),
                s.isAtivarModelo(), s.getDescricao(), s.getSolicitanteId(), s.getStatus().name(), s.getProgresso(),
                s.getUltimaMensagem(), s.getVersaoModelo(), s.getAcuracia(), s.getTentativasEnvio(),
                s.getCriadaEm(), s.getAtualizadaEm(), s.getHistorico());
    }
}
