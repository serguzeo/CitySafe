from __future__ import annotations

import os
from dataclasses import dataclass


@dataclass(frozen=True)
class RabbitConfig:
    url: str
    exchange_name: str
    routing_key: str

    @classmethod
    def from_env(cls) -> "RabbitConfig":
        """
        Читает настройки из переменных окружения.
        """
        url = os.getenv("RABBITMQ_URL", "amqp://guest:guest@localhost:5672/")
        exchange_name = os.getenv("RABBITMQ_EXCHANGE", "citysafe.raw.incidents")
        routing_key = os.getenv("RABBITMQ_ROUTING_KEY", "incidents.raw")

        return cls(
            url=url,
            exchange_name=exchange_name,
            routing_key=routing_key,
        )
