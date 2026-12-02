package br.com.trilhaia.orquestrador.agente.adapter.in.web;

import jakarta.validation.constraints.NotNull;

import java.util.Set;

/** autorizado=false rejeita o plano; acoesAutorizadas=null autoriza todas as ações. */
public record DecisaoPlanoRequest(@NotNull Boolean autorizado, Set<String> acoesAutorizadas) {
}
