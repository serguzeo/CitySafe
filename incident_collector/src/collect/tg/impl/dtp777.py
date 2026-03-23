from __future__ import annotations

from typing import List

from telethon.tl.custom.message import Message

from src.collect.tg.base import BaseTgParser
from src.collect.tg.client import get_telegram_client
from src.domain.incident import RawIncident


class Dtp777TgParser(BaseTgParser):
    """
    Парсер публичного канала https://t.me/dtp777.
    """

    def __init__(self) -> None:
        super().__init__(source_name="dtp777")
        self._client = get_telegram_client()
        self._channel_link = "https://t.me/dtp777"

    async def get_new_messages(self) -> List[Message]:
        """
        Берём последние N сообщений и отбрасываем уже обработанные
        по message_id через filter_unprocessed_ids базового класса.
        """
        N = 100

        messages: List[Message] = await self._client.get_messages(
            self._channel_link,
            limit=N,
        )
        messages = [m for m in messages if m.message]

        if not messages:
            return []

        ids = [m.id for m in messages]
        unprocessed_ids = set(self.filter_unprocessed_ids(ids))

        new_messages = [m for m in messages if m.id in unprocessed_ids]
        return new_messages

    async def parse_message(self, message: Message) -> RawIncident:
        """
        Минимальное отображение сообщения в RawIncident.
        Логику извлечения структуры из текста допишем позже.
        """
        text = (message.message or "").strip()

        incident = RawIncident(
            source="telegram",
            source_id=self.make_source_id(message),
            title=None,
            text=text,
            url=None,
            published_at=message.date,
            collected_at=datetime.now(timezone.utc),
            data={
                "chat_id": message.chat_id,
            },
        )

        return incident
