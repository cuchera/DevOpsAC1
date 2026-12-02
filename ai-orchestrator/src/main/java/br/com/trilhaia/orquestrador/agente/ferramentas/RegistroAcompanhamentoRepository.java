package br.com.trilhaia.orquestrador.agente.ferramentas;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RegistroAcompanhamentoRepository extends JpaRepository<RegistroAcompanhamentoEntity, Long> {

    List<RegistroAcompanhamentoEntity> findByColaboradorIdOrderByIdDesc(Long colaboradorId);
}
