package br.com.trilhaia.orquestrador;

import br.com.trilhaia.orquestrador.seguranca.MascaradorDadosPessoais;
import br.com.trilhaia.orquestrador.seguranca.PoliticaAcessoFerramentas;
import br.com.trilhaia.orquestrador.seguranca.UsuarioAutenticado;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** RNF03 (Luiz) — controle de acesso dos agentes e minimização de dados. */
class PoliticaAcessoFerramentasTest {

    private final PoliticaAcessoFerramentas politica = new PoliticaAcessoFerramentas();
    private final UsuarioAutenticado colaborador = new UsuarioAutenticado("ana", "Ana", Set.of("COLABORADOR"), 1L);
    private final UsuarioAutenticado gestor = new UsuarioAutenticado("gestor", "Gestor", Set.of("GESTOR"), null);

    @Test
    void colaboradorNaoAcessaDadosDeOutroColaborador() {
        assertFalse(politica.avaliar(colaborador, "consultarPerfilColaborador", 2L).permitido());
        assertTrue(politica.avaliar(colaborador, "consultarPerfilColaborador", 1L).permitido());
    }

    @Test
    void agendarCheckpointExigeGestor() {
        assertFalse(politica.avaliar(colaborador, "agendarCheckpoint", 1L).permitido());
        assertTrue(politica.avaliar(gestor, "agendarCheckpoint", 1L).permitido());
    }

    @Test
    void ferramentaForaDaPoliticaEhNegada() {
        assertFalse(politica.avaliar(gestor, "apagarBancoDeDados", 1L).permitido());
    }

    @Test
    void mascaraDadosPessoaisAntesDoLlm() {
        String texto = new MascaradorDadosPessoais()
                .mascarar("{\"nome\":\"Ana Souza\"} ana@empresa.com 123.456.789-09");
        assertFalse(texto.contains("Ana Souza"));
        assertFalse(texto.contains("ana@empresa.com"));
        assertFalse(texto.contains("123.456.789-09"));
    }
}
