from __future__ import annotations

import json
from typing import Iterable, Optional

import aio_pika
from aio_pika import ExchangeType, Message

from src.domain.incident import RawIncident
from src.rabbit.config import RabbitConfig


class IncidentPublisher:
    """
    Публикация списка RawIncident в RabbitMQ через topic‑exchange.

    Использует publisher confirms для гарантии доставки.
    """

    def __init__(self, config: RabbitConfig) -> None:
        self._config = config
        self._connection: Optional[aio_pika.RobustConnection] = None
        self._channel: Optional[aio_pika.RobustChannel] = None
        self._exchange: Optional[aio_pika.Exchange] = None

    async def connect(self) -> None:
        """
        Устанавливает подключение, канал и topic‑exchange.

        Если exchange ещё не существует, он будет создан автоматически.
        """
        if self._connection is not None:
            return

        self._connection = await aio_pika.connect_robust(self._config.url)
        # publisher_confirms=True — ждём подтверждения, что брокер принял сообщение
        self._channel = await self._connection.channel(publisher_confirms=True)

        # Topic‑exchange под твой формат инцидентов
        self._exchange = await self._channel.declare_exchange(
            self._config.exchange_name,
            ExchangeType.TOPIC,
            durable=True,
        )

    async def close(self) -> None:
        """
        Корректно закрывает соединение.
        """
        if self._channel is not None:
            await self._channel.close()
            self._channel = None

        if self._connection is not None:
            await self._connection.close()
            self._connection = None

        self._exchange = None

    async def publish_batch(self, incidents: Iterable[RawIncident]) -> None:
        """
        Публикует список инцидентов.

        Сериализация: JSON, схема — RawIncident.model_dump().
        Routing key — один, из конфигурации (например, incidents.raw).
        """
        # ленивое подключение
        if self._exchange is None:
            await self.connect()

        assert self._exchange is not None

        for incident in incidents:
            payload = incident.model_dump(mode="json")
            body = json.dumps(payload, ensure_ascii=False).encode("utf-8")

            msg = Message(
                body=body,
                content_type="application/json",
                delivery_mode=aio_pika.DeliveryMode.PERSISTENT,
            )

            await self._exchange.publish(
                msg,
                routing_key=self._config.routing_key,
                mandatory=True,
            )
