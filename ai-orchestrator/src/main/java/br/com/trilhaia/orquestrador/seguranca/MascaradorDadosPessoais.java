package br.com.trilhaia.orquestrador.seguranca;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * Minimização de dados (LGPD / RNF03 — Luiz): remove dados pessoais antes de qualquer
 * texto ser enviado ao LLM. O modelo recebe apenas o necessário para orientar.
 */
@Component
public class MascaradorDadosPessoais {

    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+\\.[\\w.]+");
    private static final Pattern CPF = Pattern.compile("\\b\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}\\b");
    private static final Pattern TELEFONE = Pattern.compile("\\(?\\b\\d{2}\\)?\\s?9?\\d{4}-?\\d{4}\\b");
    private static final Pattern CAMPO_NOME_JSON = Pattern.compile("\"nome\"\\s*:\\s*\"[^\"]*\"");

    public static final String OCULTO = "[DADO PESSOAL OCULTO]";

    public String mascarar(String texto) {
        if (texto == null) {
            return "";
        }
        String resultado = CAMPO_NOME_JSON.matcher(texto).replaceAll("\"nome\":\"" + OCULTO + "\"");
        resultado = EMAIL.matcher(resultado).replaceAll(OCULTO);
        resultado = CPF.matcher(resultado).replaceAll(OCULTO);
        resultado = TELEFONE.matcher(resultado).replaceAll(OCULTO);
        return resultado;
    }
}
