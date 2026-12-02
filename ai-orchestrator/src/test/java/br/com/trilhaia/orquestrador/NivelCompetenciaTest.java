package br.com.trilhaia.orquestrador;

import br.com.trilhaia.orquestrador.rag.domain.NivelCompetencia;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** RF03 (Leonardo) — regra de progressão da Política de Trilhas. */
class NivelCompetenciaTest {

    @Test
    void recomendaMesmoNivelOuUmAcima() {
        assertTrue(NivelCompetencia.compativel("INICIANTE", "INICIANTE"));
        assertTrue(NivelCompetencia.compativel("INICIANTE", "INTERMEDIARIO"));
        assertFalse(NivelCompetencia.compativel("INICIANTE", "AVANCADO"));
        assertFalse(NivelCompetencia.compativel("AVANCADO", "INTERMEDIARIO"));
    }

    @Test
    void semNivelInformadoNaoFiltra() {
        assertTrue(NivelCompetencia.compativel(NivelCompetencia.NAO_INFORMADO, "ESPECIALISTA"));
    }
}
