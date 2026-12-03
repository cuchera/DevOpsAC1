package br.com.trilhaia.orquestrador.treinamento.domain;

import java.time.Instant;

/** Linha do tempo exibida ao usuário para acompanhar o andamento (RF05). */
public record EventoStatus(StatusTreinamento status, int progresso, String mensagem, Instant ocorridoEm) {
}
