"""Caso de uso: treinar um novo modelo de classificação de competências.

Usado em dois momentos:
- bootstrap: na subida do serviço, se não houver modelo ativo (Gabriel — RF02);
- solicitações assíncronas vindas do RabbitMQ (Ariane — RF05/RNF02), com
  callback de progresso para publicar o andamento.
"""
from typing import Callable

import numpy as np
from sklearn.ensemble import RandomForestClassifier
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import train_test_split
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler
from sklearn.tree import DecisionTreeClassifier

from app.adapters.model_registry import ModelRegistry
from app.domain.competencia import rotular

ALGORITMOS = {"random_forest", "decision_tree", "logistic_regression"}

ProgressoCallback = Callable[[int, str], None]


def gerar_base_sintetica(n: int, semente: int = 42) -> tuple[np.ndarray, np.ndarray]:
    """Gera perfis plausíveis e rotula pela regra de negócio, com ruído de avaliação."""
    rng = np.random.default_rng(semente)
    x = np.column_stack([
        rng.uniform(0, 10, n),            # nota técnica
        rng.uniform(0, 10, n),            # nota comportamental
        rng.gamma(2.0, 25.0, n).clip(0, 300),  # horas de treinamento
        rng.gamma(2.0, 2.0, n).clip(0, 30),    # anos de experiência
        rng.poisson(4, n).clip(0, 40),    # cursos concluídos
    ])
    ruido = x.copy()
    ruido[:, 0] = (ruido[:, 0] + rng.normal(0, 0.4, n)).clip(0, 10)
    ruido[:, 1] = (ruido[:, 1] + rng.normal(0, 0.4, n)).clip(0, 10)
    y = np.array([rotular(list(linha)) for linha in ruido])
    return x, y


def _criar_estimador(algoritmo: str):
    if algoritmo == "decision_tree":
        return DecisionTreeClassifier(max_depth=8, random_state=42)
    if algoritmo == "logistic_regression":
        return make_pipeline(StandardScaler(), LogisticRegression(max_iter=2000))
    # Floresta enxuta: boa acurácia com predição em poucos ms (RNF01)
    return RandomForestClassifier(n_estimators=60, max_depth=10, n_jobs=1, random_state=42)


def treinar(
    registry: ModelRegistry,
    algoritmo: str = "random_forest",
    quantidade_amostras: int = 5000,
    ativar: bool = True,
    progresso: ProgressoCallback | None = None,
) -> dict:
    if algoritmo not in ALGORITMOS:
        raise ValueError(f"Algoritmo inválido: {algoritmo}. Use um de {sorted(ALGORITMOS)}.")
    if not 500 <= quantidade_amostras <= 200_000:
        raise ValueError("quantidade_amostras deve estar entre 500 e 200000.")

    avisar = progresso or (lambda _p, _m: None)

    avisar(20, f"Gerando base de treinamento com {quantidade_amostras} amostras")
    x, y = gerar_base_sintetica(quantidade_amostras)
    x_treino, x_teste, y_treino, y_teste = train_test_split(
        x, y, test_size=0.2, random_state=7, stratify=y
    )

    avisar(50, f"Treinando modelo {algoritmo}")
    estimador = _criar_estimador(algoritmo)
    estimador.fit(x_treino, y_treino)

    avisar(80, "Avaliando modelo com base de teste")
    acuracia = float(estimador.score(x_teste, y_teste))

    versao = registry.salvar(estimador, algoritmo, acuracia, ativar)
    avisar(95, f"Modelo v{versao} salvo (acurácia {acuracia:.2%})")
    return {"versaoModelo": versao, "acuracia": round(acuracia, 4), "algoritmo": algoritmo, "ativado": ativar}
