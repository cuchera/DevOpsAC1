package br.com.trilhaia.orquestrador.rag.config;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * EmbeddingModel do Spring AI implementado localmente (feature hashing de termos, prefixos e bigramas).
 *
 * Por quê: roda sem GPU, sem chave de API e sem download de modelo, o que mantém o
 * {@code docker compose up --build} autossuficiente e o custo baixo (RNF05).
 * Limitação: captura similaridade lexical, não semântica profunda. Trocar por
 * OllamaEmbeddingModel/OpenAiEmbeddingModel é só substituir este bean (RNF04).
 */
public class LocalHashingEmbeddingModel implements EmbeddingModel {

    public static final int DIMENSOES = 1024;

    private static final Set<String> STOPWORDS = Set.of(
            "a", "o", "as", "os", "um", "uma", "de", "do", "da", "dos", "das", "em", "no", "na", "nos", "nas",
            "para", "por", "com", "sem", "que", "e", "ou", "se", "ao", "aos", "como", "mais", "menos", "ser",
            "quero", "gostaria", "deseja", "desejo", "meu", "minha", "sobre", "cada", "todo", "toda", "deve",
            "devem", "pode", "podem", "este", "esta", "esse", "essa", "isso", "the", "and", "of", "to");

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<Embedding> embeddings = new ArrayList<>();
        List<String> textos = request.getInstructions();
        for (int i = 0; i < textos.size(); i++) {
            embeddings.add(new Embedding(vetorizar(textos.get(i)), i));
        }
        return new EmbeddingResponse(embeddings);
    }

    @Override
    public float[] embed(Document document) {
        return vetorizar(document.getText());
    }

    @Override
    public int dimensions() {
        return DIMENSOES;
    }

    public float[] vetorizar(String texto) {
        float[] vetor = new float[DIMENSOES];
        List<String> tokens = tokenizar(texto == null ? "" : texto);
        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            somar(vetor, token, 1.0f);
            if (token.length() > 5) {
                somar(vetor, "#" + token.substring(0, 5), 0.6f); // aproxima flexões: "microsserviço(s)"
            }
            if (i + 1 < tokens.size()) {
                somar(vetor, token + "_" + tokens.get(i + 1), 0.8f);
            }
        }
        normalizar(vetor);
        return vetor;
    }

    static List<String> tokenizar(String texto) {
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        List<String> tokens = new ArrayList<>();
        for (String bruto : semAcento.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (bruto.length() >= 2 && !STOPWORDS.contains(bruto)) {
                tokens.add(bruto);
            }
        }
        return tokens;
    }

    private static void somar(float[] vetor, String termo, float peso) {
        int hash = termo.hashCode();
        int indice = Math.floorMod(hash, DIMENSOES);
        float sinal = ((hash >>> 20) & 1) == 0 ? 1f : -1f;
        vetor[indice] += sinal * peso;
    }

    private static void normalizar(float[] vetor) {
        double soma = 0;
        for (float v : vetor) {
            soma += v * v;
        }
        if (soma == 0) {
            return;
        }
        float norma = (float) Math.sqrt(soma);
        for (int i = 0; i < vetor.length; i++) {
            vetor[i] /= norma;
        }
    }
}
