from __future__ import annotations

from dataclasses import dataclass
from typing import Callable, List

import sqlite3


@dataclass(frozen=True)
class Migration:
    id: int
    name: str
    apply: Callable[[sqlite3.Connection], None]


def _migration_001_init_schema(conn: sqlite3.Connection) -> None:
    """
    Инициализация схемы:
    - таблица processed_links для хранения обработанных ссылок.
    """
    conn.execute(
        """
        CREATE TABLE IF NOT EXISTS processed_links (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            source_type TEXT NOT NULL,
            source_name TEXT NOT NULL,
            url TEXT NOT NULL,
            processed_at INTEGER NOT NULL,
            UNIQUE (source_type, source_name, url)
        )
        """
    )


MIGRATIONS: List[Migration] = [
    Migration(
        id=1,
        name="init_schema",
        apply=_migration_001_init_schema,
    ),
]
