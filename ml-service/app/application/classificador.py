"""Caso de uso: classificar o nível de competência (RF02) com baixa latência (RNF01).

Decisões de desempenho (RNF01 — 95% das consultas em até 2 s com 300 usuários):
- o modelo fica em memória (carregado uma única vez por processo);
- cache LRU por perfil arredondado + versão do modelo (consultas repetidas = O(1));
- endpoint síncrono executado no threadpool do FastAPI, sem I/O externo;
- uvicorn com múltiplos workers (Dockerfile).
"""
import time
from collections import OrderedDict
from threading import Lock

from app.adapters.model_registry import ModelRegistry
from app.domain.competencia import PerfilCompetencia


class CacheLRU:
    def __init__(self, capacidade: int):
        self.capacidade = capacidade
        self._dados: OrderedDict = OrderedDict()
        self._lock = Lock()
        self.acertos = 0
        self.falhas = 0

    def obter(self, chave):
        with self._lock:
            if chave in self._dados:
                self._dados.move_to_end(chave)
                self.acertos += 1
                return self._dados[chave]
            self.falhas += 1
            return None

    def guardar(self, chave, valor) -> None:
        with self._lock:
            self._dados[chave] = valor
            self._dados.move_to_end(chave)
            if len(self._dados) > self.capacidade:
                self._dados.popitem(last=False)


class ClassificadorCompetencias:
    def __init__(self, registry: ModelRegistry, cache_tamanho: int = 4096):
        self.registry = registry
        self.cache = CacheLRU(cache_tamanho)

    def classificar(self, perfil: PerfilCompetencia) -> dict:
        inicio = time.perf_counter()
        perfil.validar()
        modelo = self.registry.ativo()
        chave = (modelo.versao, perfil.chave_cache())

        resultado = self.cache.obter(chave)
        em_cache = resultado is not None
        if resultado is None:
            estimador = modelo.estimador
            probabilidades = estimador.predict_proba([perfil.como_vetor()])[0]
            classes = list(estimador.classes_)
            indice = int(probabilidades.argmax())
            resultado = {
                "nivel": classes[indice],
                "confianca": round(float(probabilidades[indice]), 4),
                "probabilidades": {c: round(float(p), 4) for c, p in zip(classes, probabilidades)},
                "versaoModelo": modelo.versao,
                "algoritmo": modelo.algoritmo,
            }
            self.cache.guardar(chave, resultado)

        return {
            **resultado,
            "emCache": em_cache,
            "tempoProcessamentoMs": round((time.perf_counter() - inicio) * 1000, 3),
        }
