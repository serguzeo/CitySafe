from __future__ import annotations

import asyncio
from pathlib import Path

from dotenv import load_dotenv
from loguru import logger

from src.collect.tg.client import get_telegram_client
from src.collect.tg.collector import run_tg_collect_cycle
from src.collect.tg.impl.dtp777 import Dtp777TgParser
from src.collect.web.collector import run_web_collect_cycle
from src.collect.web.impl.moscow24 import Moscow24Parser
from src.db.db import apply_migrations
from src.log.config import configure_logging
from src.rabbit.config import RabbitConfig
from src.rabbit.publisher import IncidentPublisher

load_dotenv("../.env")


POLL_INTERVAL_SECONDS = 1 * 60  # 1 минут


async def parse_web_loop(publisher: IncidentPublisher) -> None:
    web_parsers = [
        Moscow24Parser(),
    ]
    while True:
        logger.info("Starting web collect cycle")
        incidents = await run_web_collect_cycle(web_parsers)
        logger.info("Collected {} incidents from web", len(incidents))

        if incidents:
            logger.info("Web urls: {}", [i.url for i in incidents])
            await publisher.publish_batch(incidents)

        await asyncio.sleep(POLL_INTERVAL_SECONDS)

async def parse_telegram_loop(publisher: IncidentPublisher) -> None:
    client = get_telegram_client()
    await client.connect()
    if not await client.is_user_authorized():
        raise RuntimeError("Telegram session is not authorized. Сначала запусти: python -m src.tools.tg_auth")

    tg_parsers = [
        Dtp777TgParser(),
    ]
    while True:
        logger.info("Starting telegram collect cycle")
        incidents = await run_tg_collect_cycle(tg_parsers)
        logger.info("Collected {} incidents from telegram", len(incidents))

        if incidents:
            logger.info("Tg messages:")
            await publisher.publish_batch(incidents)

        await asyncio.sleep(POLL_INTERVAL_SECONDS)

async def app() -> None:
    base_dir = Path(__file__).resolve().parent.parent
    configure_logging(base_dir)
    apply_migrations()

    config = RabbitConfig.from_env()
    publisher = IncidentPublisher(config)
    await publisher.connect()


    try:
        await asyncio.gather(
            parse_web_loop(publisher),
            parse_telegram_loop(publisher),
        )
    finally:
        await publisher.close()


def main() -> None:
    asyncio.run(app())


if __name__ == "__main__":
    main()
