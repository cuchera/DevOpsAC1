"""Adapter de entrada assíncrono: consumidor RabbitMQ de solicitações de treinamento.

Autoria: Ariane — RF05 (acompanhar andamento) e RNF02 (aceitar solicitações com o ML fora).

Fluxo:
  ai-orchestrator --(treinamento.solicitado)--> [ml.treinamento.solicitacoes] --> este worker
  este worker --(treinamento.status)--> [ia.treinamento.status] --> ai-orchestrator

Se o ml-service estiver parado, as mensagens ficam retidas na fila durável e são
processadas quando ele voltar (RNF02). Mensagens inválidas vão para a DLQ.
"""
import asyncio
import json
import logging
import time
from datetime import datetime, timezone

import aio_pika
from aio_pika.abc import AbstractIncomingMessage

from app.adapters.model_registry import ModelRegistry
from app.application.treinador import treinar
from app.config import (
    EXCHANGE_DLX,
    EXCHANGE_TREINAMENTO,
    FILA_DLQ,
    FILA_SOLICITACOES,
    FILA_STATUS,
    ROUTING_DLQ,
    ROUTING_SOLICITADO,
    ROUTING_STATUS,
)

log = logging.getLogger("ml-service.worker")


class TreinamentoWorker:
    def __init__(self, registry: ModelRegistry, rabbitmq_url: str, atraso_etapa: float = 2.0):
        self.registry = registry
        self.url = rabbitmq_url
        self.atraso_etapa = atraso_etapa
        self._conexao = None
        self._exchange = None
        self._tarefa: asyncio.Task | None = None
        self.conectado = False

    async def iniciar(self) -> None:
        self._tarefa = asyncio.create_task(self._conectar_com_retentativa())

    async def parar(self) -> None:
        if self._tarefa:
            self._tarefa.cancel()
        if self._conexao:
            await self._conexao.close()

    async def _conectar_com_retentativa(self) -> None:
        while True:
            try:
                await self._conectar()
                return
            except asyncio.CancelledError:
                raise
            except Exception as erro:  # broker ainda subindo
                log.warning("RabbitMQ indisponível (%s). Nova tentativa em 5s.", erro)
                await asyncio.sleep(5)

    async def _conectar(self) -> None:
        self._conexao = await aio_pika.connect_robust(self.url)
        canal = await self._conexao.channel()
        await canal.set_qos(prefetch_count=1)  # um treinamento por vez por consumidor

        self._exchange = await canal.declare_exchange(
            EXCHANGE_TREINAMENTO, aio_pika.ExchangeType.TOPIC, durable=True
        )
        dlx = await canal.declare_exchange(EXCHANGE_DLX, aio_pika.ExchangeType.DIRECT, durable=True)
        dlq = await canal.declare_queue(FILA_DLQ, durable=True)
        await dlq.bind(dlx, ROUTING_DLQ)

        fila = await canal.declare_queue(
            FILA_SOLICITACOES,
            durable=True,
            arguments={
                "x-dead-letter-exchange": EXCHANGE_DLX,
                "x-dead-letter-routing-key": ROUTING_DLQ,
            },
        )
        await fila.bind(self._exchange, ROUTING_SOLICITADO)

        fila_status = await canal.declare_queue(FILA_STATUS, durable=True)
        await fila_status.bind(self._exchange, ROUTING_STATUS)

        await fila.consume(self._processar)
        self.conectado = True
        log.info("Consumidor de treinamento conectado à fila %s", FILA_SOLICITACOES)

    async def _publicar_status(self, solicitacao_id, status: str, progresso: int, mensagem: str, metricas=None):
        corpo = {
            "solicitacaoId": solicitacao_id,
            "status": status,
            "progresso": progresso,
            "mensagem": mensagem,
            "metricas": metricas,
            "ocorridoEm": datetime.now(timezone.utc).isoformat(),
        }
        await self._exchange.publish(
            aio_pika.Message(
                body=json.dumps(corpo).encode("utf-8"),
                content_type="application/json",
                delivery_mode=aio_pika.DeliveryMode.PERSISTENT,
            ),
            routing_key=ROUTING_STATUS,
        )

    async def _processar(self, mensagem: AbstractIncomingMessage) -> None:
        try:
            payload = json.loads(mensagem.body)
            solicitacao_id = payload["solicitacaoId"]
        except (ValueError, KeyError, TypeError):
            log.error("Mensagem inválida enviada para a DLQ: %r", mensagem.body[:200])
            await mensagem.reject(requeue=False)
            return

        algoritmo = payload.get("algoritmo", "random_forest")
        amostras = int(payload.get("quantidadeAmostras", 5000))
        ativar = bool(payload.get("ativarModelo", True))
        loop = asyncio.get_running_loop()

        def progresso(percentual: int, texto: str) -> None:
            # chamado na thread de treinamento: agenda a publicação no event loop
            futuro = asyncio.run_coroutine_threadsafe(
                self._publicar_status(solicitacao_id, "EM_PROCESSAMENTO", percentual, texto), loop
            )
            futuro.result(timeout=10)
            time.sleep(self.atraso_etapa)

        try:
            await self._publicar_status(solicitacao_id, "EM_PROCESSAMENTO", 10, "Solicitação recebida pelo ml-service")
            resultado = await asyncio.to_thread(treinar, self.registry, algoritmo, amostras, ativar, progresso)
            await self._publicar_status(
                solicitacao_id, "CONCLUIDA", 100,
                f"Modelo v{resultado['versaoModelo']} treinado com acurácia de {resultado['acuracia']:.2%}",
                resultado,
            )
        except ValueError as erro:
            await self._publicar_status(solicitacao_id, "FALHOU", 100, f"Parâmetros inválidos: {erro}")
        except Exception as erro:  # noqa: BLE001 — falha registrada e informada ao usuário
            log.exception("Falha no treinamento %s", solicitacao_id)
            await self._publicar_status(solicitacao_id, "FALHOU", 100, f"Erro interno no treinamento: {erro}")
        await mensagem.ack()
