from __future__ import annotations

import json
import os
import shutil
import time
import uuid
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Optional
from PIL import Image, ImageDraw, ImageFont

from ..app_settings import APP_NAME, default_app_settings_path


@dataclass
class HistoryRecord:
    id: str
    timestamp: float
    date_str: str
    title: str
    printer_name: str
    page_count: int = 1
    status: str = "SUCCESS"
    is_copy: bool = False
    copy_number: int = 0
    cached_file: Optional[str] = None


class PrintHistory:
    """Manages persistent print history, automatic retention pruning, and duplicate (KOPJE) reprints."""

    def __init__(self, storage_dir: Optional[Path] = None) -> None:
        if storage_dir is None:
            settings_path = default_app_settings_path()
            self.storage_dir = settings_path.parent / "history"
        else:
            self.storage_dir = storage_dir
        self.storage_dir.mkdir(parents=True, exist_ok=True)
        self.index_file = self.storage_dir / "history_index.json"
        self._entries: list[HistoryRecord] = self._load()

    def _load(self) -> list[HistoryRecord]:
        if not self.index_file.exists():
            return []
        try:
            with self.index_file.open("r", encoding="utf-8") as f:
                raw = json.load(f)
            return [HistoryRecord(**item) for item in raw]
        except Exception:
            return []

    def _save(self) -> None:
        try:
            with self.index_file.open("w", encoding="utf-8") as f:
                json.dump([asdict(entry) for entry in self._entries], f, indent=2)
        except Exception:
            pass

    def get_entries(self) -> list[HistoryRecord]:
        return sorted(self._entries, key=lambda e: e.timestamp, reverse=True)

    def record_job(
        self,
        title: str,
        printer_name: str,
        file_path: Optional[str] = None,
        page_count: int = 1,
        status: str = "SUCCESS",
        is_copy: bool = False,
        copy_number: int = 0,
        retention_hours: int = 168,
    ) -> HistoryRecord:
        entry_id = str(uuid.uuid4())
        now = time.time()
        date_str = time.strftime("%Y-%m-%d %H:%M:%S", time.localtime(now))
        cached_file_path = None

        if file_path and os.path.exists(file_path):
            try:
                job_dir = self.storage_dir / f"job_{entry_id}"
                job_dir.mkdir(parents=True, exist_ok=True)
                ext = Path(file_path).suffix
                dest = job_dir / f"source{ext}"
                shutil.copy2(file_path, dest)
                cached_file_path = str(dest)
            except Exception:
                pass

        record = HistoryRecord(
            id=entry_id,
            timestamp=now,
            date_str=date_str,
            title=title,
            printer_name=printer_name,
            page_count=page_count,
            status=status,
            is_copy=is_copy,
            copy_number=copy_number,
            cached_file=cached_file_path,
        )
        self._entries.append(record)
        self._save()

        if retention_hours > 0:
            self.prune_expired(retention_hours)

        return record

    def prune_expired(self, retention_hours: int) -> int:
        """Removes entries older than retention_hours. If retention_hours <= 0, no pruning occurs."""
        if retention_hours <= 0:
            return 0
        cutoff = time.time() - (retention_hours * 3600)
        kept: list[HistoryRecord] = []
        removed_count = 0
        for entry in self._entries:
            if entry.timestamp < cutoff:
                removed_count += 1
                if entry.cached_file:
                    job_dir = Path(entry.cached_file).parent
                    if job_dir.exists() and job_dir != self.storage_dir:
                        try:
                            shutil.rmtree(job_dir, ignore_errors=True)
                        except Exception:
                            pass
            else:
                kept.append(entry)
        if removed_count > 0:
            self._entries = kept
            self._save()
        return removed_count

    def clear_all(self) -> None:
        """Purges all history entries and cached files."""
        self._entries = []
        self._save()
        for item in self.storage_dir.iterdir():
            if item.is_dir() and item.name.startswith("job_"):
                try:
                    shutil.rmtree(item, ignore_errors=True)
                except Exception:
                    pass

    def create_copy_file(self, entry: HistoryRecord) -> Optional[Path]:
        """Creates a temporary file stamped with '*** KOPJE / COPY / KOPIJA ***' at top and bottom for reprinting."""
        if not entry.cached_file or not os.path.exists(entry.cached_file):
            return None

        copy_num = entry.copy_number + 1
        suffix = f" (#{copy_num})" if copy_num > 1 else ""
        label = f"*** KOPJE / COPY / KOPIJA{suffix} ***"

        cached_path = Path(entry.cached_file)
        ext = cached_path.suffix.lower()

        # Handle images
        if ext in (".png", ".jpg", ".jpeg", ".bmp", ".webp"):
            try:
                with Image.open(cached_path) as img:
                    img = img.convert("RGB")
                    banner_h = max(44, int(img.width * 0.11))
                    total_h = img.height + (banner_h * 2)
                    watermarked = Image.new("RGB", (img.width, total_h), (255, 255, 255))
                    draw = ImageDraw.Draw(watermarked)
                    try:
                        font = ImageFont.truetype("arial.ttf", size=max(14, int(banner_h * 0.38)))
                    except Exception:
                        font = ImageFont.load_default()
                    bbox = draw.textbbox((0, 0), label, font=font)
                    tw = bbox[2] - bbox[0]
                    th = bbox[3] - bbox[1]

                    # Top banner
                    draw.text(((img.width - tw) // 2, (banner_h - th) // 2), label, fill=(0, 0, 0), font=font)
                    draw.line([(0, banner_h - 2), (img.width, banner_h - 2)], fill=(0, 0, 0), width=2)

                    # Original Image content
                    watermarked.paste(img, (0, banner_h))

                    # Bottom banner
                    bottom_y = banner_h + img.height
                    draw.line([(0, bottom_y + 2), (img.width, bottom_y + 2)], fill=(0, 0, 0), width=2)
                    draw.text(((img.width - tw) // 2, bottom_y + (banner_h - th) // 2), label, fill=(0, 0, 0), font=font)

                    tmp_file = self.storage_dir / f"copy_{entry.id}_{int(time.time())}.png"
                    watermarked.save(tmp_file, format="PNG")
                    return tmp_file
            except Exception:
                return None

        # Handle text files
        if ext in (".txt", ".md", ".log"):
            try:
                content = cached_path.read_text(encoding="utf-8")
                border = "=" * 36
                top_banner = f"{border}\n    {label}\n{border}\n\n"
                bottom_banner = f"\n\n{border}\n    {label}\n{border}"
                watermarked_content = f"{top_banner}{content}{bottom_banner}"
                tmp_file = self.storage_dir / f"copy_{entry.id}_{int(time.time())}.txt"
                tmp_file.write_text(watermarked_content, encoding="utf-8")
                return tmp_file
            except Exception:
                return None

        return cached_path
