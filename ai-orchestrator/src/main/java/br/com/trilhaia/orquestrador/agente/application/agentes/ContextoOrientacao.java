package br.com.trilhaia.orquestrador.agente.application.agentes;

import br.com.trilhaia.orquestrador.compartilhado.ml.PerfilCompetencia;

public record ContextoOrientacao(Long colaboradorId, String objetivo, String nivelInformado, PerfilCompetencia perfil) {
}
