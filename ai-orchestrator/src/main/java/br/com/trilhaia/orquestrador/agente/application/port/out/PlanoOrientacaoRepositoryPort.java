package br.com.trilhaia.orquestrador.agente.application.port.out;

import br.com.trilhaia.orquestrador.agente.domain.PlanoOrientacao;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlanoOrientacaoRepositoryPort {

    void salvar(PlanoOrientacao plano);

    Optional<PlanoOrientacao> buscarPorId(UUID id);

    List<PlanoOrientacao> listarPorColaborador(Long colaboradorId);

    List<PlanoOrientacao> listarRecentes();
}
