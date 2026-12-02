package br.com.trilhaia.orquestrador.rag.domain;

/** Fonte citada na resposta: garante rastreabilidade da recomendação até o documento. */
public record FonteConsultada(int indice, String documento, String secao, double score, String trecho) {
}
