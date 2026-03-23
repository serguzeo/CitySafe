from __future__ import annotations

import asyncio
import os
from pathlib import Path

from dotenv import load_dotenv
from telethon import TelegramClient


def get_session_path() -> Path:
    # корень проекта = два уровня вверх от tools/
    base_dir = Path(__file__).resolve().parents[2]
    data_dir = base_dir / "data"
    data_dir.mkdir(parents=True, exist_ok=True)
    return data_dir / "telegram.session"


async def main() -> None:
    # грузим .env из корня проекта
    base_dir = Path(__file__).resolve().parents[2]
    load_dotenv(base_dir / ".env")

    api_id = int(os.environ["TG_API_ID"])
    api_hash = os.environ["TG_API_HASH"]
    phone = os.environ["TG_PHONE"]

    session_path = get_session_path()
    print(f"Использую session-файл: {session_path}")

    client = TelegramClient(
        str(session_path),
        api_id,
        api_hash,
        lang_code="ru",
        system_lang_code="ru-RU"
    )
    await client.connect()

    if await client.is_user_authorized():
        me = await client.get_me()
        print(f"Уже авторизован как @{me.username or me.id}")
        client.disconnect()
        return

    # не авторизован — запускаем процедуру логина
    sent = await client.send_code_request(phone)
    print(f"Код отправлен методом: {sent.type}, длина: {sent.type.length}")

    code = input("Введите код из Telegram: ").strip()
    await client.sign_in(phone=phone, code=code)

    me = await client.get_me()
    print(f"Успешная авторизация, вошли как @{me.username or me.id}")

    client.disconnect()


if __name__ == "__main__":
    asyncio.run(main())
