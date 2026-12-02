"""Configuração do ml-service lida de variáveis de ambiente (12-factor)."""
import os
from dataclasses import dataclass


@dataclass(frozen=True)
class Settings:
    models_dir: str = os.getenv("MODELS_DIR", "/models")
    rabbitmq_url: str = os.getenv("RABBITMQ_URL", "amqp://guest:guest@rabbitmq:5672/")
    worker_habilitado: bool = os.getenv("TRAINING_WORKER_ENABLED", "true").lower() == "true"
    # Tempo artificial entre etapas do treinamento, para o progresso ser visível no front (RF05)
    atraso_etapa_segundos: float = float(os.getenv("TRAINING_STEP_DELAY_SECONDS", "2"))
    cache_tamanho: int = int(os.getenv("CLASSIFICATION_CACHE_SIZE", "4096"))


settings = Settings()

# Topologia RabbitMQ — deve ser IDÊNTICA à declarada no ai-orchestrator (RabbitTreinamentoConfig.java)
EXCHANGE_TREINAMENTO = "treinamento.exchange"
FILA_SOLICITACOES = "ml.treinamento.solicitacoes"
ROUTING_SOLICITADO = "treinamento.solicitado"
FILA_STATUS = "ia.treinamento.status"
ROUTING_STATUS = "treinamento.status"
EXCHANGE_DLX = "treinamento.dlx"
FILA_DLQ = "ml.treinamento.solicitacoes.dlq"
ROUTING_DLQ = "treinamento.solicitacoes.dlq"
