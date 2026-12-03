package br.com.trilhaia.orquestrador.treinamento.adapter.out.persistence;

import br.com.trilhaia.orquestrador.treinamento.application.port.out.SolicitacaoTreinamentoRepositoryPort;
import br.com.trilhaia.orquestrador.treinamento.domain.EventoStatus;
import br.com.trilhaia.orquestrador.treinamento.domain.SolicitacaoTreinamento;
import br.com.trilhaia.orquestrador.treinamento.domain.StatusTreinamento;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adapter de saída: traduz o agregado de domínio para JPA e vice-versa. */
@Component
public class SolicitacaoTreinamentoPersistenceAdapter implements SolicitacaoTreinamentoRepositoryPort {

    private final SolicitacaoTreinamentoJpaRepository jpa;

    public SolicitacaoTreinamentoPersistenceAdapter(SolicitacaoTreinamentoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public void salvar(SolicitacaoTreinamento s) {
        SolicitacaoTreinamentoEntity e = jpa.findById(s.getId()).orElseGet(SolicitacaoTreinamentoEntity::new);
        e.setId(s.getId());
        e.setAlgoritmo(s.getAlgoritmo());
        e.setQuantidadeAmostras(s.getQuantidadeAmostras());
        e.setAtivarModelo(s.isAtivarModelo());
        e.setDescricao(s.getDescricao());
        e.setSolicitanteId(s.getSolicitanteId());
        e.setCriadaEm(s.getCriadaEm());
        e.setStatus(s.getStatus());
        e.setProgresso(s.getProgresso());
        e.setUltimaMensagem(s.getUltimaMensagem());
        e.setVersaoModelo(s.getVersaoModelo());
        e.setAcuracia(s.getAcuracia());
        e.setTentativasEnvio(s.getTentativasEnvio());
        e.setAtualizadaEm(s.getAtualizadaEm());
        e.getHistorico().clear();
        for (EventoStatus ev : s.getHistorico()) {
            e.getHistorico().add(new EventoStatusEmbeddable(ev.status(), ev.progresso(), ev.mensagem(), ev.ocorridoEm()));
        }
        jpa.save(e);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SolicitacaoTreinamento> buscarPorId(UUID id) {
        return jpa.findById(id).map(SolicitacaoTreinamentoPersistenceAdapter::paraDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitacaoTreinamento> listarRecentes() {
        return jpa.findTop50ByOrderByCriadaEmDesc().stream().map(SolicitacaoTreinamentoPersistenceAdapter::paraDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitacaoTreinamento> listarPendentesDeEnvio() {
        return jpa.findTop20ByStatusOrderByCriadaEmAsc(StatusTreinamento.PENDENTE_ENVIO).stream()
                .map(SolicitacaoTreinamentoPersistenceAdapter::paraDominio).toList();
    }

    private static SolicitacaoTreinamento paraDominio(SolicitacaoTreinamentoEntity e) {
        List<EventoStatus> historico = e.getHistorico().stream()
                .map(ev -> new EventoStatus(ev.getStatus(), ev.getProgresso(), ev.getMensagem(), ev.getOcorridoEm()))
                .toList();
        return new SolicitacaoTreinamento(e.getId(), e.getAlgoritmo(), e.getQuantidadeAmostras(), e.isAtivarModelo(),
                e.getDescricao(), e.getSolicitanteId(), e.getCriadaEm(), e.getStatus(), e.getProgresso(),
                e.getUltimaMensagem(), e.getVersaoModelo(), e.getAcuracia(), e.getTentativasEnvio(),
                e.getAtualizadaEm(), historico);
    }
}
