package br.com.trilhaia.orquestrador.treinamento.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topologia RabbitMQ do treinamento (Ariane). Precisa ser IDÊNTICA à declarada no
 * ml-service (app/config.py), senão o broker recusa a declaração.
 *
 *  treinamento.exchange (topic)
 *    ├─ treinamento.solicitado → ml.treinamento.solicitacoes (durável, DLQ) → ml-service
 *    └─ treinamento.status     → ia.treinamento.status (durável)           → ai-orchestrator
 *  treinamento.dlx (direct) → ml.treinamento.solicitacoes.dlq (mensagens inválidas)
 */
@Configuration
public class RabbitTreinamentoConfig {

    public static final String EXCHANGE = "treinamento.exchange";
    public static final String FILA_SOLICITACOES = "ml.treinamento.solicitacoes";
    public static final String ROUTING_SOLICITADO = "treinamento.solicitado";
    public static final String FILA_STATUS = "ia.treinamento.status";
    public static final String ROUTING_STATUS = "treinamento.status";
    public static final String EXCHANGE_DLX = "treinamento.dlx";
    public static final String FILA_DLQ = "ml.treinamento.solicitacoes.dlq";
    public static final String ROUTING_DLQ = "treinamento.solicitacoes.dlq";

    @Bean
    public TopicExchange treinamentoExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange treinamentoDlx() {
        return new DirectExchange(EXCHANGE_DLX, true, false);
    }

    @Bean
    public Queue filaSolicitacoes() {
        return QueueBuilder.durable(FILA_SOLICITACOES)
                .deadLetterExchange(EXCHANGE_DLX)
                .deadLetterRoutingKey(ROUTING_DLQ)
                .build();
    }

    @Bean
    public Queue filaDlq() {
        return QueueBuilder.durable(FILA_DLQ).build();
    }

    @Bean
    public Queue filaStatus() {
        return QueueBuilder.durable(FILA_STATUS).build();
    }

    @Bean
    public Binding bindingSolicitacoes() {
        return BindingBuilder.bind(filaSolicitacoes()).to(treinamentoExchange()).with(ROUTING_SOLICITADO);
    }

    @Bean
    public Binding bindingStatus() {
        return BindingBuilder.bind(filaStatus()).to(treinamentoExchange()).with(ROUTING_STATUS);
    }

    @Bean
    public Binding bindingDlq() {
        return BindingBuilder.bind(filaDlq()).to(treinamentoDlx()).with(ROUTING_DLQ);
    }

    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
