package br.com.trilhaia.orquestrador.seguranca;

import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

/**
 * Controle de acesso dos agentes às ferramentas (RNF03 — Luiz).
 *
 * Regras, avaliadas na execução de cada ação autorizada:
 *  1. deny by default — ferramenta fora da política nunca executa;
 *  2. o usuário precisa poder acessar os dados do colaborador-alvo;
 *  3. o papel do usuário precisa estar entre os papéis permitidos da ferramenta.
 * A autorização explícita do usuário (RF04) é necessária, mas não suficiente.
 */
@Component
public class PoliticaAcessoFerramentas {

    private static final Map<String, Set<String>> PAPEIS_POR_FERRAMENTA = Map.of(
            "consultarPerfilColaborador", Set.of(UsuarioAutenticado.COLABORADOR, UsuarioAutenticado.GESTOR, UsuarioAutenticado.ADMIN),
            "classificarCompetencia", Set.of(UsuarioAutenticado.COLABORADOR, UsuarioAutenticado.GESTOR, UsuarioAutenticado.ADMIN),
            "recomendarTrilha", Set.of(UsuarioAutenticado.COLABORADOR, UsuarioAutenticado.GESTOR, UsuarioAutenticado.ADMIN),
            "registrarPlanoAcompanhamento", Set.of(UsuarioAutenticado.COLABORADOR, UsuarioAutenticado.GESTOR, UsuarioAutenticado.ADMIN),
            // agendar compromissos na agenda do time é decisão de liderança
            "agendarCheckpoint", Set.of(UsuarioAutenticado.GESTOR, UsuarioAutenticado.ADMIN)
    );

    public record Decisao(boolean permitido, String motivo) {
        static Decisao permitir() {
            return new Decisao(true, "Permitido pela política");
        }

        static Decisao negar(String motivo) {
            return new Decisao(false, motivo);
        }
    }

    public Decisao avaliar(UsuarioAutenticado usuario, String ferramenta, Long colaboradorAlvo) {
        Set<String> permitidos = PAPEIS_POR_FERRAMENTA.get(ferramenta);
        if (permitidos == null) {
            return Decisao.negar("Ferramenta '" + ferramenta + "' não consta na política (deny by default)");
        }
        if (!usuario.podeAcessarColaborador(colaboradorAlvo)) {
            return Decisao.negar("Usuário não pode acessar dados de outro colaborador");
        }
        if (Collections.disjoint(permitidos, usuario.papeis())) {
            return Decisao.negar("Papel " + usuario.papeis() + " não autorizado para '" + ferramenta
                    + "' (exige " + permitidos + ")");
        }
        return Decisao.permitir();
    }

    public Set<String> papeisPermitidos(String ferramenta) {
        return PAPEIS_POR_FERRAMENTA.getOrDefault(ferramenta, Set.of());
    }
}
