package br.com.trilhaia.orquestrador.rag.adapter.out.vectorstore;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Divide um documento Markdown em seções "## ..." (chunking semântico):
 * cada seção vira um trecho recuperável, com metadados (curso, nível, carga horária).
 */
public final class DocumentoMarkdownParser {

    public record Secao(String titulo, String texto, Map<String, String> atributos) {
    }

    public record DocumentoProcessado(String titulo, List<Secao> secoes) {
    }

    private DocumentoMarkdownParser() {
    }

    public static DocumentoProcessado processar(String nomeDocumento, String markdown) {
        String titulo = nomeDocumento;
        List<Secao> secoes = new ArrayList<>();
        String tituloSecao = null;
        StringBuilder corpo = new StringBuilder();
        StringBuilder introducao = new StringBuilder();

        for (String linha : markdown.split("\\R")) {
            if (linha.startsWith("# ")) {
                titulo = linha.substring(2).trim();
            } else if (linha.startsWith("## ")) {
                if (tituloSecao != null) {
                    secoes.add(criarSecao(tituloSecao, corpo.toString()));
                }
                tituloSecao = linha.substring(3).trim();
                corpo.setLength(0);
            } else if (tituloSecao != null) {
                corpo.append(linha).append('\n');
            } else {
                introducao.append(linha).append('\n');
            }
        }
        if (tituloSecao != null) {
            secoes.add(criarSecao(tituloSecao, corpo.toString()));
        }
        if (secoes.isEmpty() && !introducao.toString().isBlank()) {
            secoes.add(criarSecao("Conteúdo", introducao.toString()));
        }
        return new DocumentoProcessado(titulo, secoes);
    }

    private static Secao criarSecao(String titulo, String texto) {
        Map<String, String> atributos = new LinkedHashMap<>();
        atributos.put("tipo", "secao");
        for (String linha : texto.split("\\R")) {
            String l = linha.trim();
            if (l.startsWith("- Código:")) {
                atributos.put("tipo", "curso");
                atributos.put("codigo", valor(l));
            } else if (l.startsWith("- Nível indicado:")) {
                atributos.put("nivel", valor(l).toUpperCase());
            } else if (l.startsWith("- Carga horária:")) {
                atributos.put("cargaHoraria", valor(l));
            } else if (l.startsWith("- Competências:")) {
                atributos.put("competencias", valor(l));
            }
        }
        if ("curso".equals(atributos.get("tipo"))) {
            int separador = titulo.indexOf('—');
            atributos.put("tituloCurso", separador >= 0 ? titulo.substring(separador + 1).trim() : titulo);
        }
        return new Secao(titulo, texto.trim(), atributos);
    }

    private static String valor(String linha) {
        return linha.substring(linha.indexOf(':') + 1).trim();
    }
}
