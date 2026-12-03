package br.com.trilhaia.orquestrador.treinamento.adapter.in.scheduler;

import br.com.trilhaia.orquestrador.treinamento.application.TreinamentoService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Outbox: reenvia periodicamente solicitações que não chegaram ao broker (RNF02). */
@Component
public class ReenvioPendentesScheduler {

    private final TreinamentoService service;

    public ReenvioPendentesScheduler(TreinamentoService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${trilhaia.treinamento.reenvio-intervalo-ms:5000}", initialDelay = 10000)
    public void reenviar() {
        service.reenviarPendentes();
    }
}
