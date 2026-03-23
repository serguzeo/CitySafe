from __future__ import annotations

import json
import ssl
from datetime import datetime, timezone
from typing import List, Optional

import aiohttp
from bs4 import BeautifulSoup

from src.collect.web.base import BaseWebParser
from src.domain.incident import RawIncident

ssl_context = ssl.create_default_context()
ssl_context.check_hostname = False
ssl_context.verify_mode = ssl.CERT_NONE

M24_ACCIDENTS_URL = "https://www.m24.ru/rubrics/accidents/"
EXCLUDED_TAGS = {"за рубежом", "регионы"}


class Moscow24Parser(BaseWebParser):
    def __init__(self) -> None:
        super().__init__(base_url=M24_ACCIDENTS_URL, source_name="moscow24")

    async def get_poll_urls(self) -> List[str]:
        """
        Загружает страницу рубрики 'Происшествия' и возвращает
        список URL отдельных новостей из блока ul:nth-child(2).
        """
        ssl_context = ssl.create_default_context()
        ssl_context.check_hostname = False
        ssl_context.verify_mode = ssl.CERT_NONE

        async with aiohttp.ClientSession() as session:
            async with session.get(self.base_url, timeout=10, ssl=ssl_context) as resp:
                resp.raise_for_status()
                html = await resp.text()

        soup = BeautifulSoup(html, "html.parser")

        urls: List[str] = []
        for li in soup.select("li"):
            title_link = li.select_one("p.b-materials-list__title > a[href]")
            if title_link is None:
                continue

            # теги этого li
            tags = [
                (a.get_text() or "").strip().lower()
                for a in li.select("p.b-list__tags > a")
            ]
            if any(tag in {"за рубежом", "регионы"} for tag in tags):
                continue

            href = title_link.get("href")
            if not href:
                continue
            if href.startswith("/"):
                href = f"https://www.m24.ru{href}"

            urls.append(href)

        return self.filter_unprocessed(urls)

    async def parse_page(self, url: str) -> RawIncident:
        async with aiohttp.ClientSession() as session:
            async with session.get(url, timeout=10, ssl=ssl_context) as resp:
                resp.raise_for_status()
                html = await resp.text()

        soup = BeautifulSoup(html, "html.parser")

        # Заголовок
        title_el = soup.select_one("div.b-material-before-body > h1")
        title = title_el.get_text(strip=True) if title_el else None  # [file:106]

        # Время (HH:MM) из блока перед телом
        time_el = soup.select_one("div.b-material__rubrics > p.b-material__date")
        time_str = time_el.get_text(strip=True) if time_el else None  # [file:106]

        # Дата публикации из JSON-LD (datePublished: YYYY-MM-DD)
        published_at: Optional[datetime] = None
        for script in soup.select('script[type="application/ld+json"]'):
            try:
                data = json.loads(script.string or "")
            except (TypeError, json.JSONDecodeError):
                continue
            if not isinstance(data, dict):
                continue
            if data.get("@type") != "NewsArticle":
                continue
            date_str = data.get("datePublished")
            if not date_str:
                continue
            # комбинируем дату и время
            if time_str:
                dt_str = f"{date_str} {time_str}"
                fmt = "%Y-%m-%d %H:%M"
            else:
                dt_str = date_str
                fmt = "%Y-%m-%d"
            try:
                published_at = datetime.strptime(dt_str, fmt).replace(tzinfo=timezone.utc)
            except ValueError:
                published_at = None
            break  # нашли нужный блок

        text_parts: list[str] = []

        body = soup.select_one("div.b-material-body")
        if body is not None:
            # либо все <p> внутри body:
            for p in body.select("p"):
                # отфильтруем служебные абзацы по классам, если нужно
                cls = p.get("class") or []
                if len(cls) > 0:
                    continue
                txt = p.get_text(" ", strip=True)
                if txt:
                    text_parts.append(txt)

        text = "\n\n".join(text_parts)

        incident = RawIncident(
            source="web",
            source_id=self.make_source_id(url),
            title=title,
            text=text,
            url=url,
            published_at=published_at,
            collected_at=datetime.now(timezone.utc),
            data={},
        )
        return incident
