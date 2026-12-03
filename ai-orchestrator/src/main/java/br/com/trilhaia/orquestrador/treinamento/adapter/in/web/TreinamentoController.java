package br.com.trilhaia.orquestrador.treinamento.adapter.in.web;

import br.com.trilhaia.orquestrador.seguranca.AuditoriaService;
import br.com.trilhaia.orquestrador.seguranca.UsuarioAutenticado;
import br.com.trilhaia.orquestrador.treinamento.application.TreinamentoService;
import br.com.trilhaia.orquestrador.treinamento.domain.SolicitacaoTreinamento;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/** Adapter de entrada REST do RF05 / RNF02 (Ariane). */
@RestController
@RequestMapping("/api/v1/treinamentos")
@Tag(name = "Treinamento de modelos (RF05 / RNF02)")
public class TreinamentoController {

    private final TreinamentoService service;
    private final AuditoriaService auditoria;

    public TreinamentoController(TreinamentoService service, AuditoriaService auditoria) {
        this.service = service;
        this.auditoria = auditoria;
    }

    @PostMapping
    @Operation(summary = "Solicita treinamento de um novo modelo. Responde 202: o processamento é assíncrono.")
    public ResponseEntity<SolicitacaoTreinamentoResponse> solicitar(@Valid @RequestBody SolicitarTreinamentoRequest request,
                                                                    @Parameter(hidden = true) UsuarioAutenticado usuario) {
        usuario.exigirAlgumPapel(UsuarioAutenticado.GESTOR, UsuarioAutenticado.ADMIN);
        SolicitacaoTreinamento s = service.solicitar(request.algoritmo(), request.quantidadeAmostras(),
                request.ativarModelo() == null || request.ativarModelo(), request.descricao(), usuario.id());
        auditoria.registrar(usuario, "TREINAMENTO_SOLICITADO", "treinamento:" + s.getId(), "PERMITIDO", s.getStatus().name());
        return ResponseEntity.accepted()
                .location(URI.create("/api/ia/v1/treinamentos/" + s.getId()))
                .body(SolicitacaoTreinamentoResponse.de(s));
    }

    @GetMapping
    @Operation(summary = "Lista as solicitações recentes com status e progresso")
    public List<SolicitacaoTreinamentoResponse> listar() {
        return service.listar().stream().map(SolicitacaoTreinamentoResponse::de).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Acompanha o andamento de uma solicitação (linha do tempo completa)")
    public SolicitacaoTreinamentoResponse buscar(@PathVariable("id") UUID id) {
        return SolicitacaoTreinamentoResponse.de(service.buscar(id));
    }
}
