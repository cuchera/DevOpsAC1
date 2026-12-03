package br.com.trilhaia.orquestrador.treinamento.adapter.out.persistence;

import br.com.trilhaia.orquestrador.treinamento.domain.StatusTreinamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SolicitacaoTreinamentoJpaRepository extends JpaRepository<SolicitacaoTreinamentoEntity, UUID> {

    List<SolicitacaoTreinamentoEntity> findTop50ByOrderByCriadaEmDesc();

    List<SolicitacaoTreinamentoEntity> findTop20ByStatusOrderByCriadaEmAsc(StatusTreinamento status);
}
