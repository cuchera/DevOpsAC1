package br.com.trilhaia.orquestrador.seguranca;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.TreeSet;

@Service
public class AuditoriaService {

    private static final Logger log = LoggerFactory.getLogger("AUDITORIA");

    private final AuditoriaRepository repository;

    public AuditoriaService(AuditoriaRepository repository) {
        this.repository = repository;
    }

    public void registrar(UsuarioAutenticado usuario, String acao, String recurso, String decisao, String detalhe) {
        String papeis = String.join(",", new TreeSet<>(usuario.papeis()));
        log.info("usuario={} papeis={} acao={} recurso={} decisao={}", usuario.id(), papeis, acao, recurso, decisao);
        try {
            repository.save(new AuditoriaRegistro(usuario.id(), papeis, acao, recurso, decisao, detalhe));
        } catch (RuntimeException e) {
            log.error("Falha ao gravar auditoria: {}", e.getMessage());
        }
    }

    public List<AuditoriaRegistro> ultimos() {
        return repository.findTop100ByOrderByIdDesc();
    }
}
