package br.com.trilhaia.orquestrador.treinamento.adapter.in.amqp;

import br.com.trilhaia.orquestrador.treinamento.application.TreinamentoService;
import br.com.trilhaia.orquestrador.treinamento.config.RabbitTreinamentoConfig;
import br.com.trilhaia.orquestrador.treinamento.domain.StatusTreinamento;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/** Adapter de entrada assíncrono: recebe o andamento publicado pelo ml-service (RF05). */
@Component
public class StatusTreinamentoListener {

    private final TreinamentoService service;
    private final ObjectMapper objectMapper;

    public StatusTreinamentoListener(TreinamentoService service, ObjectMapper objectMapper) {
        this.service = service;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitTreinamentoConfig.FILA_STATUS)
    public void receber(Message message) {
        AtualizacaoStatusMensagem m;
        try {
            m = objectMapper.readValue(message.getBody(), AtualizacaoStatusMensagem.class);
        } catch (IOException e) {
            throw new AmqpRejectAndDontRequeueException("Mensagem de status inválida", e);
        }
        Map<String, Object> metricas = m.metricas() == null ? Map.of() : m.metricas();
        Integer versao = metricas.get("versaoModelo") instanceof Number n ? n.intValue() : null;
        Double acuracia = metricas.get("acuracia") instanceof Number n ? n.doubleValue() : null;
        service.atualizarStatus(
                UUID.fromString(m.solicitacaoId()),
                StatusTreinamento.valueOf(m.status()),
                m.progresso() == null ? 0 : m.progresso(),
                m.mensagem(),
                versao,
                acuracia,
                converterData(m.ocorridoEm()));
    }

    private static Instant converterData(String valor) {
        if (valor == null || valor.isBlank()) {
            return Instant.now();
        }
        try {
            return OffsetDateTime.parse(valor).toInstant();
        } catch (RuntimeException e) {
            return Instant.now();
        }
    }
}
