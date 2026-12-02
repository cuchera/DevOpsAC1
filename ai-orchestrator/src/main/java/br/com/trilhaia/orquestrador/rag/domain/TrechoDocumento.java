package br.com.trilhaia.orquestrador.rag.domain;

import java.util.Map;

/** Trecho (seção) de um documento institucional recuperado da base vetorial. */
public record TrechoDocumento(
        String documento,
        String tituloDocumento,
        String secao,
        String texto,
        double score,
        Map<String, String> atributos
) {
    public boolean ehCurso() {
        return "curso".equals(atributos.get("tipo"));
    }

    public String atributo(String chave) {
        return atributos.getOrDefault(chave, "");
    }
}
