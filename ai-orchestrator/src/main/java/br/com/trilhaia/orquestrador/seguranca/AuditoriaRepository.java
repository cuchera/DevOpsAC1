package br.com.trilhaia.orquestrador.seguranca;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditoriaRepository extends JpaRepository<AuditoriaRegistro, Long> {

    List<AuditoriaRegistro> findTop100ByOrderByIdDesc();
}
