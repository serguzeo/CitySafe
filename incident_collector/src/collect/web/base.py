from __future__ import annotations

import time
from abc import ABC, abstractmethod
from typing import Iterable
from urllib.parse import urlparse

from src.db.dao import DbDao
from src.domain.incident import RawIncident


class BaseWebParser(ABC):
    """
    Базовый контракт для веб-сборщиков.

    Наследники определяют:
    - какие URL опрашивать (get_poll_urls);
    - как извлекать RawIncident с конкретной страницы (parse_page).
    """

    def __init__(self, base_url: str, source_name: str) -> None:
        self._base_url = base_url.rstrip("/")
        self._source_type = "web"
        self._source_name = source_name
        self._dao = DbDao()

    @property
    def base_url(self) -> str:
        return self._base_url

    @property
    def source_type(self) -> str:
        return self._source_type

    @property
    def source_name(self) -> str:
        return self._source_name

    @abstractmethod
    async def get_poll_urls(self) -> list[str]:
        """
        Вернуть список URL, которые нужно опросить на данном шаге.
        """
        raise NotImplementedError

    @abstractmethod
    async def parse_page(self, url: str) -> RawIncident:
        """
        Загрузить и разобрать страницу по указанному URL,
        вернув один или несколько RawIncident.

        Наследник отвечает за заполнение всех полей RawIncident,
        кроме:
        - source: должен быть 'web';
        - source_id: по умолчанию может быть получен через make_source_id(url),
          но при необходимости логика может быть переопределена в наследнике.
        """
        raise NotImplementedError

    def make_source_id(self, url: str) -> str:
        """
        Базовая реализация получения идентификатора источника из URL.
        По умолчанию используется сам URL, но наследник может переопределить
        этот метод (например, выделить часть пути или хэшировать ссылку).
        """
        parsed = urlparse(url)
        # нормализованный абсолютный URL без фрагмента
        normalized = parsed._replace(fragment="").geturl()
        return normalized

    def filter_unprocessed(self, urls: list[str]) -> list[str]:
        if not urls:
            return []
        processed = self._dao.get_processed_links(self._source_type, self._source_name, urls)
        return [u for u in urls if u not in processed]

    def mark_processed_batch(self, urls: Iterable[str]) -> None:
        ts = int(time.time())
        self._dao.mark_links_processed(
            self._source_type,
            self._source_name,
            list(urls),
            ts,
        )
