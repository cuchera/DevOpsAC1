package br.com.trilhaia.orquestrador.rag.domain;

import java.util.List;

/** Regra de progressão da Política de Trilhas: mesmo nível ou um nível acima. */
public final class NivelCompetencia {

    public static final String NAO_INFORMADO = "NAO_INFORMADO";
    public static final List<String> ORDEM = List.of("INICIANTE", "INTERMEDIARIO", "AVANCADO", "ESPECIALISTA");

    private NivelCompetencia() {
    }

    public static boolean conhecido(String nivel) {
        return nivel != null && ORDEM.contains(nivel);
    }

    public static boolean compativel(String nivelColaborador, String nivelCurso) {
        if (!conhecido(nivelColaborador) || !conhecido(nivelCurso)) {
            return true;
        }
        int colaborador = ORDEM.indexOf(nivelColaborador);
        int curso = ORDEM.indexOf(nivelCurso);
        return curso == colaborador || curso == colaborador + 1;
    }
}
