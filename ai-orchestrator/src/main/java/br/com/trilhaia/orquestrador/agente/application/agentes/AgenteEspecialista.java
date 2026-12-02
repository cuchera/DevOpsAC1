package br.com.trilhaia.orquestrador.agente.application.agentes;

import br.com.trilhaia.orquestrador.agente.domain.AcaoPlanejada;

import java.util.List;

/** Contrato dos agentes especialistas coordenados pelo CoordenadorAgentesService. */
public interface AgenteEspecialista {

    String nome();

    List<AcaoPlanejada> proporAcoes(ContextoOrientacao contexto);
}
