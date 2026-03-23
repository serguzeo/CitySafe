# src/collect/tg/client.py
import os
from pathlib import Path
from telethon import TelegramClient

_client: TelegramClient | None = None


def get_telegram_client() -> TelegramClient:
    global _client
    if _client is not None:
        return _client

    api_id = int(os.environ["TG_API_ID"])
    api_hash = os.environ["TG_API_HASH"]

    base_dir = Path(__file__).resolve().parents[3]
    data_dir = base_dir / "data"
    data_dir.mkdir(parents=True, exist_ok=True)

    session_file = data_dir / "telegram.session"
    _client = TelegramClient(str(session_file), api_id, api_hash)
    return _client
