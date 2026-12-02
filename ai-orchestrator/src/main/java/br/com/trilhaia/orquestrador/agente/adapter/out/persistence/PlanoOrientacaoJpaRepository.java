package br.com.trilhaia.orquestrador.agente.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PlanoOrientacaoJpaRepository extends JpaRepository<PlanoOrientacaoEntity, UUID> {

    List<PlanoOrientacaoEntity> findTop20ByColaboradorIdOrderByCriadoEmDesc(Long colaboradorId);

    List<PlanoOrientacaoEntity> findTop20ByOrderByCriadoEmDesc();
}
