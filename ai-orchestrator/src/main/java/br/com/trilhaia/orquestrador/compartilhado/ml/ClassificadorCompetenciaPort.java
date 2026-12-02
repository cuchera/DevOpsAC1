package br.com.trilhaia.orquestrador.compartilhado.ml;

/** Porta de saída para o serviço de Machine Learning (comunicação síncrona REST). */
public interface ClassificadorCompetenciaPort {

    ClassificacaoCompetencia classificar(PerfilCompetencia perfil);
}
