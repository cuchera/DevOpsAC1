"""Adapter de saída: armazenamento versionado de modelos em disco (volume Docker).

Cada treinamento gera `modelo-vN.joblib`. O arquivo `ativo.json` aponta para a
versão em uso. Como o uvicorn roda com mais de um worker (RNF01), cada processo
verifica o `mtime` do ponteiro a cada requisição e recarrega o modelo quando
outro processo publica uma nova versão (troca a quente, sem reiniciar).
"""
import json
import os
import threading
from dataclasses import dataclass
from datetime import datetime, timezone
from typing import Any

import joblib


@dataclass
class ModeloCarregado:
    versao: int
    algoritmo: str
    acuracia: float
    treinado_em: str
    estimador: Any


class ModelRegistry:
    def __init__(self, diretorio: str):
        self.diretorio = diretorio
        os.makedirs(diretorio, exist_ok=True)
        self._ponteiro = os.path.join(diretorio, "ativo.json")
        self._lock = threading.Lock()
        self._atual: ModeloCarregado | None = None
        self._mtime: float | None = None

    # ---------- escrita ----------
    def proxima_versao(self) -> int:
        versoes = [
            int(nome[len("modelo-v"):-len(".joblib")])
            for nome in os.listdir(self.diretorio)
            if nome.startswith("modelo-v") and nome.endswith(".joblib")
        ]
        return max(versoes, default=0) + 1

    def salvar(self, estimador: Any, algoritmo: str, acuracia: float, ativar: bool) -> int:
        with self._lock:
            versao = self.proxima_versao()
            caminho = os.path.join(self.diretorio, f"modelo-v{versao}.joblib")
            meta = {
                "versao": versao,
                "algoritmo": algoritmo,
                "acuracia": round(float(acuracia), 4),
                "treinado_em": datetime.now(timezone.utc).isoformat(),
                "arquivo": os.path.basename(caminho),
            }
            joblib.dump({"meta": meta, "estimador": estimador}, caminho)
            if ativar or not os.path.exists(self._ponteiro):
                tmp = self._ponteiro + ".tmp"
                with open(tmp, "w", encoding="utf-8") as f:
                    json.dump(meta, f)
                os.replace(tmp, self._ponteiro)  # troca atômica
            return versao

    # ---------- leitura ----------
    def existe_modelo_ativo(self) -> bool:
        return os.path.exists(self._ponteiro)

    def ativo(self) -> ModeloCarregado:
        mtime = os.stat(self._ponteiro).st_mtime
        if self._atual is None or mtime != self._mtime:
            with self._lock:
                with open(self._ponteiro, encoding="utf-8") as f:
                    meta = json.load(f)
                dados = joblib.load(os.path.join(self.diretorio, meta["arquivo"]))
                self._atual = ModeloCarregado(
                    versao=meta["versao"],
                    algoritmo=meta["algoritmo"],
                    acuracia=meta["acuracia"],
                    treinado_em=meta["treinado_em"],
                    estimador=dados["estimador"],
                )
                self._mtime = mtime
        return self._atual
