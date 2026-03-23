from __future__ import annotations

import asyncio
from typing import List

from loguru import logger

from src.collect.web.base import BaseWebParser
from src.domain.incident import RawIncident


async def collect_from_web_parser(parser: BaseWebParser) -> List[RawIncident]:
    urls = await parser.get_poll_urls()

    incidents: List[RawIncident] = []
    success_urls: List[str] = []

    async def handle_url(u: str) -> None:
        try:
            incident = await parser.parse_page(u)
            if incident:
                incidents.append(incident)
                success_urls.append(u)
        except Exception as e:
            logger.exception("Error while parsing %s for %s: %s", u, parser.source_name, e)

    # Параллельно обрабатываем ссылки
    await asyncio.gather(*(handle_url(u) for u in urls))

    # Батчево помечаем только успешно обработанные
    parser.mark_processed_batch(success_urls)

    return incidents

async def run_web_collect_cycle(parsers: List[BaseWebParser]) -> List[RawIncident]:
    """
    Один полный цикл:
    - для каждого парсера собираем инциденты;
    - агрегируем их в один список.
    """
    all_incidents: List[RawIncident] = []

    for parser in parsers:
        parser_incidents = await collect_from_web_parser(parser)
        all_incidents.extend(parser_incidents)

    return all_incidents
