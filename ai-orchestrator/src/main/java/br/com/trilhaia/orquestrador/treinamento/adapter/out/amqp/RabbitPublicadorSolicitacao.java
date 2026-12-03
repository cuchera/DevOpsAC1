package br.com.trilhaia.orquestrador.treinamento.adapter.out.amqp;

import br.com.trilhaia.orquestrador.treinamento.application.port.out.PublicadorSolicitacaoPort;
import br.com.trilhaia.orquestrador.treinamento.config.RabbitTreinamentoConfig;
import br.com.trilhaia.orquestrador.treinamento.domain.SolicitacaoTreinamento;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Adapter de saída assíncrono. Usa publisher confirms: só considera a mensagem
 * entregue quando o broker confirma que ela foi gravada na fila durável.
 */
@Component
public class RabbitPublicadorSolicitacao implements PublicadorSolicitacaoPort {

    private static final long TIMEOUT_CONFIRMACAO_MS = 5000;

    private final RabbitTemplate rabbitTemplate;

    public RabbitPublicadorSolicitacao(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publicar(SolicitacaoTreinamento s) {
        SolicitacaoTreinamentoMensagem mensagem = new SolicitacaoTreinamentoMensagem(
                s.getId().toString(), s.getAlgoritmo(), s.getQuantidadeAmostras(), s.isAtivarModelo(),
                s.getSolicitanteId(), s.getCriadaEm().toString());
        rabbitTemplate.invoke(operacoes -> {
            operacoes.convertAndSend(RabbitTreinamentoConfig.EXCHANGE, RabbitTreinamentoConfig.ROUTING_SOLICITADO, mensagem);
            operacoes.waitForConfirmsOrDie(TIMEOUT_CONFIRMACAO_MS);
            return Boolean.TRUE;
        });
    }
}
