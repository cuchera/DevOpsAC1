package br.com.trilhaia.orquestrador.rag.adapter.in.web;

import br.com.trilhaia.orquestrador.rag.application.port.in.RecomendacaoCommand;
import br.com.trilhaia.orquestrador.rag.application.port.in.RecomendarCursosUseCase;
import br.com.trilhaia.orquestrador.rag.domain.CursoRecomendado;
import br.com.trilhaia.orquestrador.rag.domain.Recomendacao;
import br.com.trilhaia.orquestrador.seguranca.AuditoriaService;
import br.com.trilhaia.orquestrador.seguranca.UsuarioAutenticado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.stream.Collectors;

/** Adapter de entrada REST do RF03 (Leonardo). */
@RestController
@RequestMapping("/api/v1/recomendacoes")
@Tag(name = "RAG — Recomendação de cursos (RF03)")
public class RecomendacaoController {

    private final RecomendarCursosUseCase recomendarCursos;
    private final AuditoriaService auditoria;

    public RecomendacaoController(RecomendarCursosUseCase recomendarCursos, AuditoriaService auditoria) {
        this.recomendarCursos = recomendarCursos;
        this.auditoria = auditoria;
    }

    @PostMapping
    @Operation(summary = "Recomenda cursos recuperando trechos de documentos institucionais (RAG)")
    public Recomendacao recomendar(@Valid @RequestBody RecomendacaoRequest request,
                                   @Parameter(hidden = true) UsuarioAutenticado usuario) {
        Long colaboradorId = request.colaboradorId() != null ? request.colaboradorId() : usuario.colaboradorId();
        if (colaboradorId != null) {
            usuario.exigirAcessoAoColaborador(colaboradorId);
        }
        Recomendacao recomendacao = recomendarCursos.recomendar(new RecomendacaoCommand(
                colaboradorId, request.objetivo(), request.areaInteresse(), request.nivel(), request.perfil()), true);
        auditoria.registrar(usuario, "RAG_RECOMENDACAO", "colaborador:" + colaboradorId, "PERMITIDO",
                "cursos=" + recomendacao.cursos().stream().map(CursoRecomendado::codigo).collect(Collectors.joining(",")));
        return recomendacao;
    }
}
