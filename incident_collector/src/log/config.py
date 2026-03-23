from __future__ import annotations

from pathlib import Path

from loguru import logger


def configure_logging(base_dir: Path) -> None:
    """
    Настраивает loguru так, чтобы логи писались:
    - в stdout;
    - в файл base_dir / "data" / "log.txt".
    """
    # очищаем стандартный sink (stdout по умолчанию)
    logger.remove()

    log_dir = base_dir / "data"
    log_dir.mkdir(parents=True, exist_ok=True)

    log_file = log_dir / "log.txt"

    # консоль
    logger.add(
        sink=lambda msg: print(msg, end=""),
        level="INFO",
        backtrace=True,
        diagnose=False,
    )

    # файл
    logger.add(
        str(log_file),
        level="INFO",
        encoding="utf-8",
        enqueue=True,            # безопасно для многопоточности
        rotation="10 MB",        # чтобы файл не разрастался бесконечно
        retention="14 days",     # храним логи 14 дней
    )
