from __future__ import annotations

import sqlite3
from typing import Optional

from src.db.db import get_connection


class DbDao:
    """
    Простой DAO-слой поверх sqlite.

    Сейчас реализованы только базовые операции-заглушки.
    Конкретные методы для хранения прогресса обхода сайтов
    добавим, когда зафиксируем структуру таблиц.
    """

    def __init__(self) -> None:
        # В данном варианте соединения создаются на каждый вызов через get_connection().
        # Если понадобится, можно будет сделать пул или долго живущее соединение.
        pass

    def execute(self, sql: str, params: tuple = ()) -> None:
        """
        Универсальный helper для команд без возврата данных.
        """
        with get_connection() as conn:
            conn.execute(sql, params)

    def fetch_one(self, sql: str, params: tuple = ()) -> Optional[sqlite3.Row]:
        """
        Универсальный helper для получения одной строки.
        """
        with get_connection() as conn:
            cur = conn.execute(sql, params)
            row = cur.fetchone()
        return row

    def fetch_all(self, sql: str, params: tuple = ()) -> list[sqlite3.Row]:
        """
        Универсальный helper для получения нескольких строк.
        """
        with get_connection() as conn:
            cur = conn.execute(sql, params)
            rows = cur.fetchall()
        return list(rows)

    def get_processed_links(
            self,
            source_type: str,
            source_name: str,
            urls: list[str],
    ) -> set[str]:
        if not urls:
            return set()
        placeholders = ",".join("?" for _ in urls)
        sql = f"""
            SELECT url
            FROM processed_links
            WHERE source_type = ?
              AND source_name = ?
              AND url IN ({placeholders})
        """
        params = (source_type, source_name, *urls)
        rows = self.fetch_all(sql, params)
        return {row["url"] for row in rows}

    def mark_links_processed(
            self,
            source_type: str,
            source_name: str,
            urls: list[str],
            processed_at: int,
    ) -> None:
        if not urls:
            return
        with get_connection() as conn:
            conn.executemany(
                """
                INSERT OR IGNORE INTO processed_links
                    (source_type, source_name, url, processed_at)
                VALUES (?, ?, ?, ?)
                """,
                [
                    (source_type, source_name, url, processed_at)
                    for url in urls
                ],
            )
