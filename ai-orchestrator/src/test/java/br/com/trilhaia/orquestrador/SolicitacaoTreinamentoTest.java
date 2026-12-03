package br.com.trilhaia.orquestrador;

import br.com.trilhaia.orquestrador.treinamento.domain.SolicitacaoTreinamento;
import br.com.trilhaia.orquestrador.treinamento.domain.StatusTreinamento;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** RF05 / RNF02 (Ariane) — regras do ciclo de vida da solicitação. */
class SolicitacaoTreinamentoTest {

    @Test
    void solicitacaoNovaEhAceitaComoPendenteDeEnvio() {
        SolicitacaoTreinamento s = SolicitacaoTreinamento.nova("random_forest", 5000, true, "teste", "gestor");
        assertEquals(StatusTreinamento.PENDENTE_ENVIO, s.getStatus());
        assertEquals(1, s.getHistorico().size());
    }

    @Test
    void brokerForaVoltaParaPendenteEPodeSerReenviada() {
        SolicitacaoTreinamento s = SolicitacaoTreinamento.nova("random_forest", 5000, true, null, "gestor");
        s.marcarNaFila();
        s.reverterParaPendente("mensageria indisponível");
        assertEquals(StatusTreinamento.PENDENTE_ENVIO, s.getStatus());
        s.marcarNaFila();
        assertEquals(StatusTreinamento.NA_FILA, s.getStatus());
        assertEquals(2, s.getTentativasEnvio());
    }

    @Test
    void atualizacoesForaDeOrdemOuAposFimSaoIgnoradas() {
        SolicitacaoTreinamento s = SolicitacaoTreinamento.nova("decision_tree", 1000, true, null, "admin");
        s.marcarNaFila();
        assertTrue(s.aplicarAtualizacao(StatusTreinamento.EM_PROCESSAMENTO, 50, "treinando", null, null, Instant.now()));
        assertFalse(s.aplicarAtualizacao(StatusTreinamento.EM_PROCESSAMENTO, 20, "atrasada", null, null, Instant.now()));
        assertTrue(s.aplicarAtualizacao(StatusTreinamento.CONCLUIDA, 100, "ok", 3, 0.94, Instant.now()));
        assertFalse(s.aplicarAtualizacao(StatusTreinamento.FALHOU, 100, "duplicada", null, null, Instant.now()));
        assertEquals(3, s.getVersaoModelo());
        assertEquals(StatusTreinamento.CONCLUIDA, s.getStatus());
    }

    @Test
    void rejeitaAlgoritmoDesconhecido() {
        assertThrows(IllegalArgumentException.class,
                () -> SolicitacaoTreinamento.nova("svm", 5000, true, null, "gestor"));
    }
}
