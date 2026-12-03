package br.com.trilhaia.orquestrador.treinamento.adapter.out.persistence;

import br.com.trilhaia.orquestrador.treinamento.domain.StatusTreinamento;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;

@Embeddable
public class EventoStatusEmbeddable {

    @Enumerated(EnumType.STRING)
    private StatusTreinamento status;
    private int progresso;
    @Column(length = 1000)
    private String mensagem;
    private Instant ocorridoEm;

    protected EventoStatusEmbeddable() {
    }

    public EventoStatusEmbeddable(StatusTreinamento status, int progresso, String mensagem, Instant ocorridoEm) {
        this.status = status;
        this.progresso = progresso;
        this.mensagem = mensagem;
        this.ocorridoEm = ocorridoEm;
    }

    public StatusTreinamento getStatus() { return status; }
    public int getProgresso() { return progresso; }
    public String getMensagem() { return mensagem; }
    public Instant getOcorridoEm() { return ocorridoEm; }
}
