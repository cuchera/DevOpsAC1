"""ml-service — serviço Python de Machine Learning da plataforma TrilhaIA.

- RF02 (Gabriel): classificação do nível de competência via REST síncrono.
- RNF01 (Gabriel): modelo em memória + cache + múltiplos workers.
- RF05/RNF02 (Ariane): consumidor RabbitMQ que processa solicitações de treinamento.
"""
import fcntl
import logging
import os
from contextlib import asynccontextmanager

from fastapi import FastAPI
from prometheus_fastapi_instrumentator import Instrumentator

from app.adapters.model_registry import ModelRegistry
from app.api.routes import router
from app.application.classificador import ClassificadorCompetencias
from app.application.treinador import treinar
from app.config import settings

try:  # RF05/RNF02 (Ariane): o worker entra no PR dela; sem ele o serviço sobe só com a classificação
    from app.adapters.rabbitmq_worker import TreinamentoWorker
except ImportError:
    TreinamentoWorker = None

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s - %(message)s")
log = logging.getLogger("ml-service")


def garantir_modelo_inicial(registry: ModelRegistry) -> None:
    """Treina o modelo v1 na primeira subida. O lock evita que dois workers treinem juntos."""
    with open(os.path.join(registry.diretorio, ".bootstrap.lock"), "w") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX)
        try:
            if not registry.existe_modelo_ativo():
                log.info("Nenhum modelo ativo encontrado: treinando modelo inicial (v1)")
                treinar(registry, "random_forest", 5000, ativar=True)
        finally:
            fcntl.flock(lock, fcntl.LOCK_UN)


@asynccontextmanager
async def lifespan(app: FastAPI):
    registry = ModelRegistry(settings.models_dir)
    garantir_modelo_inicial(registry)
    registry.ativo()  # pré-carrega em memória (evita latência na 1ª consulta)

    app.state.registry = registry
    app.state.classificador = ClassificadorCompetencias(registry, settings.cache_tamanho)

    # --- RF05/RNF02 (Ariane): consumidor RabbitMQ das solicitações de treinamento ---
    worker = None
    if settings.worker_habilitado and TreinamentoWorker is not None:
        worker = TreinamentoWorker(registry, settings.rabbitmq_url, settings.atraso_etapa_segundos)
        await worker.iniciar()
    app.state.worker = worker
    # --- fim do bloco da Ariane ---
    yield
    if worker:
        await worker.parar()


app = FastAPI(title="TrilhaIA — ml-service", version="1.0.0", lifespan=lifespan)
app.include_router(router)
Instrumentator().instrument(app).expose(app, include_in_schema=False)


@app.get("/health")
def health() -> dict:
    worker = app.state.worker
    return {
        "status": "UP",
        "modeloVersao": app.state.registry.ativo().versao,
        "consumidorTreinamento": "CONECTADO" if worker and worker.conectado else "DESCONECTADO",
    }
