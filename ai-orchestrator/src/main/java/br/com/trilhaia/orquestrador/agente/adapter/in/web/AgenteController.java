package br.com.trilhaia.orquestrador.agente.adapter.in.web;

import br.com.trilhaia.orquestrador.agente.application.CoordenadorAgentesService;
import br.com.trilhaia.orquestrador.agente.ferramentas.CatalogoFerramentas;
import br.com.trilhaia.orquestrador.agente.ferramentas.RegistroAcompanhamentoEntity;
import br.com.trilhaia.orquestrador.agente.ferramentas.RegistroAcompanhamentoRepository;
import br.com.trilhaia.orquestrador.seguranca.PoliticaAcessoFerramentas;
import br.com.trilhaia.orquestrador.seguranca.UsuarioAutenticado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Adapter de entrada REST do RF04 (Luiz). */
@RestController
@RequestMapping("/api/v1/agentes")
@Tag(name = "Agentes de IA com autorização (RF04)")
public class AgenteController {

    public record FerramentaResponse(String nome, String descricao, String esquemaEntrada, Set<String> papeisPermitidos) {
    }

    private final CoordenadorAgentesService coordenador;
    private final CatalogoFerramentas catalogo;
    private final PoliticaAcessoFerramentas politica;
    private final RegistroAcompanhamentoRepository registros;

    public AgenteController(CoordenadorAgentesService coordenador, CatalogoFerramentas catalogo,
                            PoliticaAcessoFerramentas politica, RegistroAcompanhamentoRepository registros) {
        this.coordenador = coordenador;
        this.catalogo = catalogo;
        this.politica = politica;
        this.registros = registros;
    }

    @PostMapping("/planos")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Agentes propõem um plano de orientação. Nada é executado sem autorização.")
    public PlanoResponse criarPlano(@Valid @RequestBody CriarPlanoRequest request,
                                    @Parameter(hidden = true) UsuarioAutenticado usuario) {
        return PlanoResponse.de(coordenador.criarPlano(request.colaboradorId(), request.objetivo(), request.nivel(),
                request.perfil(), usuario));
    }

    @PostMapping("/planos/{id}/decisao")
    @Operation(summary = "Usuário autoriza (total ou parcialmente) ou rejeita o plano")
    public PlanoResponse decidir(@PathVariable("id") UUID id, @Valid @RequestBody DecisaoPlanoRequest request,
                                 @Parameter(hidden = true) UsuarioAutenticado usuario) {
        return PlanoResponse.de(coordenador.decidir(id, request.autorizado(), request.acoesAutorizadas(), usuario));
    }

    @GetMapping("/planos/{id}")
    public PlanoResponse buscar(@PathVariable("id") UUID id, @Parameter(hidden = true) UsuarioAutenticado usuario) {
        return PlanoResponse.de(coordenador.buscar(id, usuario));
    }

    @GetMapping("/planos")
    public List<PlanoResponse> listar(@RequestParam(name = "colaboradorId", required = false) Long colaboradorId,
                                      @Parameter(hidden = true) UsuarioAutenticado usuario) {
        return coordenador.listar(colaboradorId, usuario).stream().map(PlanoResponse::de).toList();
    }

    @GetMapping("/ferramentas")
    @Operation(summary = "Ferramentas (Spring AI Tools) disponíveis aos agentes e papéis autorizados")
    public List<FerramentaResponse> ferramentas() {
        return catalogo.definicoes().stream()
                .map(d -> new FerramentaResponse(d.name(), d.description(), d.inputSchema(), politica.papeisPermitidos(d.name())))
                .toList();
    }

    @GetMapping("/acompanhamentos")
    @Operation(summary = "Registros de PDI e checkpoints gravados pelos agentes")
    public List<RegistroAcompanhamentoEntity> acompanhamentos(@RequestParam("colaboradorId") Long colaboradorId,
                                                              @Parameter(hidden = true) UsuarioAutenticado usuario) {
        usuario.exigirAcessoAoColaborador(colaboradorId);
        return registros.findByColaboradorIdOrderByIdDesc(colaboradorId);
    }
}
