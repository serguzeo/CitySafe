from __future__ import annotations

from typing import List

from loguru import logger
from telethon.tl.custom.message import Message

from src.collect.tg.base import BaseTgParser
from src.domain.incident import RawIncident


async def collect_from_tg_parser(parser: BaseTgParser) -> List[RawIncident]:
    """
    Один проход по одному Telegram-парсеру:
    - берём новые сообщения;
    - парсим их в RawIncident;
    - помечаем успешно обработанные.
    """
    messages: List[Message] = await parser.get_new_messages()
    if not messages:
        return []

    incidents: List[RawIncident] = []
    processed_ids: List[int] = []

    async def handle_message(msg: Message) -> None:
        nonlocal incidents, processed_ids
        try:
            incident = await parser.parse_message(msg)
            processed_ids.append(msg.id)
            if incident:
                incidents.append(incident)
        except Exception as e:
            logger.exception(
                "Error while parsing message %s for %s: %s",
                msg.id,
                parser.source_name,
                e,
            )

    for msg in messages:
        await handle_message(msg)

    if processed_ids:
        parser.mark_processed_batch(processed_ids)

    return incidents


async def run_tg_collect_cycle(parsers: List[BaseTgParser]) -> List[RawIncident]:
    """
    Один полный цикл:
    - для каждого Telegram-парсера собираем инциденты;
    - агрегируем в один список.
    """
    all_incidents: List[RawIncident] = []

    for parser in parsers:
        parser_incidents = await collect_from_tg_parser(parser)
        all_incidents.extend(parser_incidents)

    return all_incidents
