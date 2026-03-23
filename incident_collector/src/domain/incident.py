from datetime import datetime
from typing import Optional, Dict, Any

from pydantic import BaseModel

class RawIncident(BaseModel):
    source: str            # 'telegram' / 'news_site'
    source_id: str         # message_id, ссылка, uuid
    title: Optional[str]
    text: str
    url: Optional[str]
    published_at: Optional[datetime]
    collected_at: datetime
    data: Dict[str, Any] = {}
