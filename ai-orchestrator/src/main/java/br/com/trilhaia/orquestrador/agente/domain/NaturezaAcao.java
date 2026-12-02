package br.com.trilhaia.orquestrador.agente.domain;

/** Leitura apenas consulta dados; escrita altera o histórico do colaborador. */
public enum NaturezaAcao {
    LEITURA,
    ESCRITA
}
