package br.com.trilhaia.orquestrador.seguranca;

import java.util.Arrays;
import java.util.Set;

/**
 * Identidade do usuário propagada pelo api-gateway depois de validar o JWT (RNF03 — Luiz).
 * O orquestrador nunca confia em dados de identidade vindos direto do cliente.
 */
public record UsuarioAutenticado(String id, String nome, Set<String> papeis, Long colaboradorId) {

    public static final String COLABORADOR = "COLABORADOR";
    public static final String GESTOR = "GESTOR";
    public static final String ADMIN = "ADMIN";

    public boolean temPapel(String papel) {
        return papeis.contains(papel);
    }

    public boolean ehGestorOuAdmin() {
        return temPapel(GESTOR) || temPapel(ADMIN);
    }

    /** Colaborador só acessa os próprios dados; gestor e admin acessam todos. */
    public boolean podeAcessarColaborador(Long colaboradorAlvo) {
        if (ehGestorOuAdmin()) {
            return true;
        }
        return colaboradorId != null && colaboradorId.equals(colaboradorAlvo);
    }

    public void exigirAcessoAoColaborador(Long colaboradorAlvo) {
        if (!podeAcessarColaborador(colaboradorAlvo)) {
            throw new AcessoNegadoException(
                    "Usuário " + id + " não tem permissão para acessar dados do colaborador " + colaboradorAlvo);
        }
    }

    public void exigirAlgumPapel(String... papeisAceitos) {
        boolean autorizado = Arrays.stream(papeisAceitos).anyMatch(this::temPapel);
        if (!autorizado) {
            throw new AcessoNegadoException(
                    "Operação exige um dos papéis " + Arrays.toString(papeisAceitos) + "; usuário possui " + papeis);
        }
    }
}
