package br.com.trilhaia.orquestrador.compartilhado.core;

/** Dados do colaborador mantidos pelo core (módulo Aluno da AC1 = colaborador em formação). */
public record ColaboradorResumo(
        Long id,
        String nome,
        boolean cursoConcluido,
        double mediaFinal,
        int quantidadeCursosExtras,
        String mensagem
) {
}
