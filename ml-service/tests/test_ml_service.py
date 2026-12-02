import os

import pytest
from fastapi.testclient import TestClient


@pytest.fixture()
def client(tmp_path):
    os.environ["MODELS_DIR"] = str(tmp_path)
    os.environ["TRAINING_WORKER_ENABLED"] = "false"
    import importlib

    import app.config
    import app.main
    importlib.reload(app.config)
    importlib.reload(app.main)
    with TestClient(app.main.app) as c:
        yield c


def test_classifica_perfil_especialista(client):
    r = client.post("/api/v1/classificacoes", json={
        "colaboradorId": 1, "notaTecnica": 9.8, "notaComportamental": 9.5,
        "horasTreinamento": 150, "anosExperiencia": 10, "cursosConcluidos": 12,
    })
    assert r.status_code == 200
    corpo = r.json()
    assert corpo["nivel"] == "ESPECIALISTA"
    assert "X-Tempo-Processamento-Ms" in r.headers


def test_classifica_perfil_iniciante(client):
    r = client.post("/api/v1/classificacoes", json={
        "notaTecnica": 1.5, "notaComportamental": 3, "horasTreinamento": 2,
        "anosExperiencia": 0, "cursosConcluidos": 0,
    })
    assert r.json()["nivel"] == "INICIANTE"


def test_segunda_consulta_vem_do_cache(client):
    corpo = {"notaTecnica": 6, "notaComportamental": 6, "horasTreinamento": 40,
             "anosExperiencia": 3, "cursosConcluidos": 4}
    assert client.post("/api/v1/classificacoes", json=corpo).json()["emCache"] is False
    assert client.post("/api/v1/classificacoes", json=corpo).json()["emCache"] is True


def test_valida_nota_fora_do_intervalo(client):
    r = client.post("/api/v1/classificacoes", json={
        "notaTecnica": 11, "notaComportamental": 5, "horasTreinamento": 1,
        "anosExperiencia": 1, "cursosConcluidos": 1,
    })
    assert r.status_code == 422


def test_novo_treinamento_troca_modelo_a_quente(client):
    from app.application.treinador import treinar
    registry = client.app.state.registry
    v1 = registry.ativo().versao
    etapas = []
    resultado = treinar(registry, "decision_tree", 1000, True, lambda p, m: etapas.append(p))
    assert resultado["versaoModelo"] == v1 + 1
    assert registry.ativo().algoritmo == "decision_tree"
    assert etapas == sorted(etapas) and etapas[-1] == 95
    assert client.get("/api/v1/modelo").json()["versao"] == v1 + 1


def test_treinamento_rejeita_algoritmo_invalido(client):
    from app.application.treinador import treinar
    with pytest.raises(ValueError):
        treinar(client.app.state.registry, "svm_quantico", 1000)
