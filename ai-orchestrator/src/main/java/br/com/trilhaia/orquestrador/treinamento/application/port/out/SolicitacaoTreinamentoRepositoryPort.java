package br.com.trilhaia.orquestrador.treinamento.application.port.out;

import br.com.trilhaia.orquestrador.treinamento.domain.SolicitacaoTreinamento;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SolicitacaoTreinamentoRepositoryPort {

    void salvar(SolicitacaoTreinamento solicitacao);

    Optional<SolicitacaoTreinamento> buscarPorId(UUID id);

    List<SolicitacaoTreinamento> listarRecentes();

    List<SolicitacaoTreinamento> listarPendentesDeEnvio();
}
