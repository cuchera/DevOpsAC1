package br.com.trilhaia.orquestrador.seguranca;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auditoria")
@Tag(name = "Segurança (RNF03)")
public class AuditoriaController {

    private final AuditoriaService service;

    public AuditoriaController(AuditoriaService service) {
        this.service = service;
    }

    @GetMapping
    public List<AuditoriaRegistro> listar(@Parameter(hidden = true) UsuarioAutenticado usuario) {
        usuario.exigirAlgumPapel(UsuarioAutenticado.GESTOR, UsuarioAutenticado.ADMIN);
        return service.ultimos();
    }
}
