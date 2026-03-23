from __future__ import annotations

import os
import sqlite3
from contextlib import contextmanager
from pathlib import Path
from typing import Iterator

from src.db.migrations import MIGRATIONS

DEFAULT_DB_PATH = "sqlite3"
MIGRATIONS_TABLE = "_migrations"


def get_db_path() -> str:
    """
    Возвращает путь к файлу БД.

    При желании можно будет читать путь из env-переменной,
    конфиг-файла и т.п.
    """
    env_path = os.getenv("INCIDENT_COLLECTOR_DB_PATH")
    return env_path or DEFAULT_DB_PATH


def create_connection() -> sqlite3.Connection:
    """
    Создаёт подключение к SQLite с разумными настройками.
    """
    db_path = get_db_path()
    Path(db_path).parent.mkdir(parents=True, exist_ok=True)

    conn = sqlite3.connect(db_path)
    conn.row_factory = sqlite3.Row
    # включаем внешние ключи на всякий случай
    conn.execute("PRAGMA foreign_keys = ON;")
    return conn


@contextmanager
def get_connection() -> Iterator[sqlite3.Connection]:
    """
    Контекстный менеджер для подключения.

    Коммитит транзакцию при успехе, откатывает при ошибке,
    гарантированно закрывает соединение.
    """
    conn = create_connection()
    try:
        yield conn
        conn.commit()
    except Exception:
        conn.rollback()
        raise
    finally:
        conn.close()


def _ensure_migrations_table(conn: sqlite3.Connection) -> None:
    conn.execute(
        f"""
        CREATE TABLE IF NOT EXISTS {MIGRATIONS_TABLE} (
            id INTEGER PRIMARY KEY,
            name TEXT NOT NULL,
            applied_at TEXT NOT NULL DEFAULT (datetime('now'))
        )
        """
    )


def _get_applied_migration_ids(conn: sqlite3.Connection) -> set[int]:
    rows = conn.execute(f"SELECT id FROM {MIGRATIONS_TABLE}").fetchall()
    return {row["id"] for row in rows}


def apply_migrations() -> None:
    """
    Открывает соединение, создаёт служебную таблицу миграций
    и последовательно применяет все миграции из MIGRATIONS,
    которых ещё нет в БД.
    """
    with get_connection() as conn:
        _ensure_migrations_table(conn)
        applied_ids = _get_applied_migration_ids(conn)

        for migration in sorted(MIGRATIONS, key=lambda m: m.id):
            if migration.id in applied_ids:
                continue

            migration.apply(conn)
            conn.execute(
                f"INSERT INTO {MIGRATIONS_TABLE} (id, name) VALUES (?, ?)",
                (migration.id, migration.name),
            )
