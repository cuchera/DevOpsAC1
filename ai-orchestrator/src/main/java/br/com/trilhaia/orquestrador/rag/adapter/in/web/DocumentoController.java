package br.com.trilhaia.orquestrador.rag.adapter.in.web;

import br.com.trilhaia.orquestrador.rag.application.port.out.BaseConhecimentoPort;
import br.com.trilhaia.orquestrador.rag.domain.DocumentoIndexado;
import br.com.trilhaia.orquestrador.rag.domain.TrechoDocumento;
import br.com.trilhaia.orquestrador.seguranca.AuditoriaService;
import br.com.trilhaia.orquestrador.seguranca.UsuarioAutenticado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Gestão da base de conhecimento do RAG (Leonardo). */
@RestController
@RequestMapping("/api/v1/documentos")
@Tag(name = "RAG — Documentos institucionais (RF03)")
public class DocumentoController {

    public record NovoDocumentoRequest(@NotBlank @Size(max = 120) String nome, @NotBlank @Size(max = 50000) String conteudo) {
    }

    public record BuscaRequest(@NotBlank String consulta, @Min(1) @Max(20) Integer quantidade) {
    }

    private final BaseConhecimentoPort baseConhecimento;
    private final AuditoriaService auditoria;

    public DocumentoController(BaseConhecimentoPort baseConhecimento, AuditoriaService auditoria) {
        this.baseConhecimento = baseConhecimento;
        this.auditoria = auditoria;
    }

    @GetMapping
    public List<DocumentoIndexado> listar() {
        return baseConhecimento.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Indexa um novo documento institucional em Markdown (seções '## ')")
    public DocumentoIndexado indexar(@Valid @RequestBody NovoDocumentoRequest request,
                                     @Parameter(hidden = true) UsuarioAutenticado usuario) {
        usuario.exigirAlgumPapel(UsuarioAutenticado.GESTOR, UsuarioAutenticado.ADMIN);
        DocumentoIndexado indexado = baseConhecimento.indexar(request.nome(), request.conteudo(), "enviado por " + usuario.id());
        auditoria.registrar(usuario, "RAG_INDEXAR_DOCUMENTO", "documento:" + request.nome(), "PERMITIDO", null);
        return indexado;
    }

    @PostMapping("/busca")
    @Operation(summary = "Mostra apenas a etapa de recuperação (retrieval) do RAG")
    public List<TrechoDocumento> buscar(@Valid @RequestBody BuscaRequest request) {
        return baseConhecimento.buscar(request.consulta(), request.quantidade() == null ? 5 : request.quantidade());
    }
}
