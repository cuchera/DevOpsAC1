package br.com.trilhaia.orquestrador.treinamento.application;

import br.com.trilhaia.orquestrador.compartilhado.web.RecursoNaoEncontradoException;
import br.com.trilhaia.orquestrador.treinamento.application.port.out.PublicadorSolicitacaoPort;
import br.com.trilhaia.orquestrador.treinamento.application.port.out.SolicitacaoTreinamentoRepositoryPort;
import br.com.trilhaia.orquestrador.treinamento.domain.SolicitacaoTreinamento;
import br.com.trilhaia.orquestrador.treinamento.domain.StatusTreinamento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Casos de uso de treinamento de modelos (Ariane — RF05 e RNF02).
 *
 * RNF02 — continuar aceitando solicitações com o ML indisponível:
 *  1. a solicitação é PERSISTIDA antes de qualquer integração (aceite garantido, HTTP 202);
 *  2. é publicada numa fila DURÁVEL do RabbitMQ: se o ml-service estiver fora, ela espera na fila;
 *  3. se o próprio broker estiver fora, fica PENDENTE_ENVIO e o agendador reenvia (padrão outbox).
 */
@Service
public class TreinamentoService {

    private static final Logger log = LoggerFactory.getLogger(TreinamentoService.class);

    private final SolicitacaoTreinamentoRepositoryPort repositorio;
    private final PublicadorSolicitacaoPort publicador;

    public TreinamentoService(SolicitacaoTreinamentoRepositoryPort repositorio, PublicadorSolicitacaoPort publicador) {
        this.repositorio = repositorio;
        this.publicador = publicador;
    }

    public SolicitacaoTreinamento solicitar(String algoritmo, int quantidadeAmostras, boolean ativarModelo,
                                            String descricao, String solicitanteId) {
        SolicitacaoTreinamento solicitacao =
                SolicitacaoTreinamento.nova(algoritmo, quantidadeAmostras, ativarModelo, descricao, solicitanteId);
        repositorio.salvar(solicitacao);
        tentarPublicar(solicitacao);
        return repositorio.buscarPorId(solicitacao.getId()).orElse(solicitacao);
    }

    /** Usado no aceite e pelo agendador de reenvio. */
    public void tentarPublicar(SolicitacaoTreinamento solicitacao) {
        solicitacao.marcarNaFila();
        repositorio.salvar(solicitacao);
        try {
            publicador.publicar(solicitacao);
            log.info("Solicitação {} publicada na fila de treinamento", solicitacao.getId());
        } catch (RuntimeException e) {
            log.warn("Broker indisponível para a solicitação {}: {}. Ficará pendente de reenvio.",
                    solicitacao.getId(), e.getMessage());
            SolicitacaoTreinamento atual = repositorio.buscarPorId(solicitacao.getId()).orElse(solicitacao);
            atual.reverterParaPendente("mensageria indisponível");
            repositorio.salvar(atual);
        }
    }

    public void reenviarPendentes() {
        for (SolicitacaoTreinamento pendente : repositorio.listarPendentesDeEnvio()) {
            tentarPublicar(pendente);
        }
    }

    public void atualizarStatus(UUID id, StatusTreinamento status, int progresso, String mensagem,
                                Integer versaoModelo, Double acuracia, Instant ocorridoEm) {
        repositorio.buscarPorId(id).ifPresentOrElse(solicitacao -> {
            if (solicitacao.aplicarAtualizacao(status, progresso, mensagem, versaoModelo, acuracia, ocorridoEm)) {
                repositorio.salvar(solicitacao);
            } else {
                log.debug("Atualização ignorada para {} ({} {}%)", id, status, progresso);
            }
        }, () -> log.warn("Atualização recebida para solicitação desconhecida {}", id));
    }

    public SolicitacaoTreinamento buscar(UUID id) {
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Solicitação de treinamento " + id + " não encontrada"));
    }

    public List<SolicitacaoTreinamento> listar() {
        return repositorio.listarRecentes();
    }
}
