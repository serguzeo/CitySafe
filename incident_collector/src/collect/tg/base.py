from __future__ import annotations

import time
from abc import ABC, abstractmethod
from typing import Iterable, List

from telethon.tl.custom.message import Message

from src.db.dao import DbDao
from src.domain.incident import RawIncident


class BaseTgParser(ABC):
    """
    Базовый контракт для Telegram-сборщиков.

    Наследники определяют:
    - как получить новые сообщения из канала (get_new_messages);
    - как извлечь RawIncident из конкретного сообщения (parse_message).

    Общая часть:
    - source_type всегда 'telegram';
    - фильтрация уже обработанных сообщений по message_id;
    - батчевая пометка обработанных сообщений в processed_links.
    """

    def __init__(self, source_name: str) -> None:
        self._source_type = "telegram"
        self._source_name = source_name
        self._dao = DbDao()

    @property
    def source_type(self) -> str:
        return self._source_type

    @property
    def source_name(self) -> str:
        return self._source_name

    @abstractmethod
    async def get_new_messages(self) -> List[Message]:
        """
        Вернуть список сообщений, которые нужно обработать на данном шаге.
        Внутри наследник может вызывать фильтрацию через filter_unprocessed_ids.
        """
        raise NotImplementedError

    @abstractmethod
    async def parse_message(self, message: Message) -> RawIncident:
        """
        Превратить одно сообщение Telegram в RawIncident.

        Наследник отвечает за заполнение всех полей RawIncident,
        кроме:
        - source: должен быть 'telegram';
        - source_id: по умолчанию может быть получен через make_source_id(message),
          но при необходимости логика может быть переопределена в наследнике.
        """
        raise NotImplementedError

    # ==== общая логика работы с processed_links через message_id ====

    def make_source_id(self, message: Message) -> str:
        """
        Базовая реализация идентификатора источника для Telegram.

        По умолчанию используется строка '<source_name>:<message_id>',
        чтобы не конфликтовать между разными каналами.
        """
        return f"{self._source_name}:{message.id}"

    def _ids_to_keys(self, ids: list[int]) -> list[str]:
        return [f"{self._source_name}:{mid}" for mid in ids]

    def filter_unprocessed_ids(self, ids: list[int]) -> list[int]:
        """
        Вернуть только те message_id, которые ещё не обрабатывались.
        """
        if not ids:
            return []
        keys = self._ids_to_keys(ids)
        processed = self._dao.get_processed_links(self._source_type, self._source_name, keys)
        processed_set = set(processed)
        return [mid for mid, key in zip(ids, keys) if key not in processed_set]

    def mark_processed_batch(self, ids: Iterable[int]) -> None:
        """
        Батчево помечает сообщения как обработанные, используя их message_id.
        """
        ids_list = list(ids)
        if not ids_list:
            return
        keys = self._ids_to_keys(ids_list)
        ts = int(time.time())
        self._dao.mark_links_processed(
            self._source_type,
            self._source_name,
            keys,
            ts,
        )
