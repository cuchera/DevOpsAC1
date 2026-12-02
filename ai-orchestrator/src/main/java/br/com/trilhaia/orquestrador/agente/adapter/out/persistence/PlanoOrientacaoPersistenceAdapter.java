package br.com.trilhaia.orquestrador.agente.adapter.out.persistence;

import br.com.trilhaia.orquestrador.agente.application.port.out.PlanoOrientacaoRepositoryPort;
import br.com.trilhaia.orquestrador.agente.domain.AcaoPlanejada;
import br.com.trilhaia.orquestrador.agente.domain.PlanoOrientacao;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class PlanoOrientacaoPersistenceAdapter implements PlanoOrientacaoRepositoryPort {

    private static final TypeReference<Map<String, Object>> TIPO_MAPA = new TypeReference<>() {
    };

    private final PlanoOrientacaoJpaRepository jpa;
    private final ObjectMapper objectMapper;

    public PlanoOrientacaoPersistenceAdapter(PlanoOrientacaoJpaRepository jpa, ObjectMapper objectMapper) {
        this.jpa = jpa;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void salvar(PlanoOrientacao p) {
        PlanoOrientacaoEntity e = jpa.findById(p.getId()).orElseGet(PlanoOrientacaoEntity::new);
        e.setId(p.getId());
        e.setColaboradorId(p.getColaboradorId());
        e.setObjetivo(p.getObjetivo());
        e.setNivelInformado(p.getNivelInformado());
        e.setSolicitanteId(p.getSolicitanteId());
        e.setCriadoEm(p.getCriadoEm());
        e.setStatus(p.getStatus());
        e.setDecididoEm(p.getDecididoEm());
        e.setResumo(limitar(p.getResumo(), 4000));
        e.setGeradoPor(p.getGeradoPor());

        Map<String, AcaoPlanejadaEntity> existentes = e.getAcoes().stream()
                .collect(Collectors.toMap(AcaoPlanejadaEntity::getCodigo, Function.identity()));
        for (AcaoPlanejada a : p.getAcoes()) {
            AcaoPlanejadaEntity ae = existentes.get(a.getCodigo());
            if (ae == null) {
                ae = new AcaoPlanejadaEntity();
                ae.setPlano(e);
                e.getAcoes().add(ae);
            }
            ae.setCodigo(a.getCodigo());
            ae.setOrdem(a.getOrdem());
            ae.setAgente(a.getAgente());
            ae.setFerramenta(a.getFerramenta());
            ae.setDescricao(a.getDescricao());
            ae.setNatureza(a.getNatureza());
            ae.setDadosAcessados(a.getDadosAcessados());
            ae.setParametrosJson(json(a.getParametros()));
            ae.setStatus(a.getStatus());
            ae.setResultado(limitar(a.getResultado(), 20000));
            ae.setAvisoPolitica(limitar(a.getAvisoPolitica(), 500));
        }
        jpa.save(e);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PlanoOrientacao> buscarPorId(UUID id) {
        return jpa.findById(id).map(this::paraDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlanoOrientacao> listarPorColaborador(Long colaboradorId) {
        return jpa.findTop20ByColaboradorIdOrderByCriadoEmDesc(colaboradorId).stream().map(this::paraDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlanoOrientacao> listarRecentes() {
        return jpa.findTop20ByOrderByCriadoEmDesc().stream().map(this::paraDominio).toList();
    }

    private PlanoOrientacao paraDominio(PlanoOrientacaoEntity e) {
        List<AcaoPlanejada> acoes = e.getAcoes().stream()
                .map(a -> new AcaoPlanejada(a.getCodigo(), a.getOrdem(), a.getAgente(), a.getFerramenta(),
                        a.getDescricao(), a.getNatureza(), a.getDadosAcessados(), mapa(a.getParametrosJson()),
                        a.getStatus(), a.getResultado(), a.getAvisoPolitica()))
                .toList();
        return new PlanoOrientacao(e.getId(), e.getColaboradorId(), e.getObjetivo(), e.getNivelInformado(),
                e.getSolicitanteId(), e.getCriadoEm(), e.getStatus(), e.getDecididoEm(), e.getResumo(),
                e.getGeradoPor(), acoes);
    }

    private String json(Map<String, Object> valor) {
        try {
            return objectMapper.writeValueAsString(valor);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Falha ao serializar parâmetros da ação", ex);
        }
    }

    private Map<String, Object> mapa(String json) {
        try {
            return json == null ? Map.of() : objectMapper.readValue(json, TIPO_MAPA);
        } catch (JsonProcessingException ex) {
            return Map.of();
        }
    }

    private static String limitar(String texto, int max) {
        return texto == null || texto.length() <= max ? texto : texto.substring(0, max);
    }
}
