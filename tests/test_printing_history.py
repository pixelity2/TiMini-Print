from __future__ import annotations

import tempfile
import time
import unittest
from pathlib import Path
from PIL import Image

from timiniprint.printing.history import PrintHistory


class PrintHistoryTests(unittest.TestCase):
    def setUp(self) -> None:
        self.temp_dir = tempfile.TemporaryDirectory()
        self.history_dir = Path(self.temp_dir.name)
        self.history = PrintHistory(storage_dir=self.history_dir)

    def tearDown(self) -> None:
        self.temp_dir.cleanup()

    def test_record_and_load_job(self) -> None:
        test_file = self.history_dir / "sample.txt"
        test_file.write_text("Hello rudietaPrint", encoding="utf-8")

        record = self.history.record_job(
            title="Sample Note",
            printer_name="TestThermalPrinter",
            file_path=str(test_file),
            status="SUCCESS",
        )

        self.assertEqual(record.title, "Sample Note")
        self.assertEqual(record.printer_name, "TestThermalPrinter")
        self.assertFalse(record.is_copy)
        self.assertEqual(record.copy_number, 0)
        self.assertIsNotNone(record.cached_file)
        self.assertTrue(Path(record.cached_file).exists())

        # Reload from disk
        reloaded = PrintHistory(storage_dir=self.history_dir)
        entries = reloaded.get_entries()
        self.assertEqual(len(entries), 1)
        self.assertEqual(entries[0].title, "Sample Note")

    def test_prune_expired(self) -> None:
        test_file = self.history_dir / "note.txt"
        test_file.write_text("Old print", encoding="utf-8")

        record = self.history.record_job(
            title="Old Job",
            printer_name="TestPrinter",
            file_path=str(test_file),
            retention_hours=0,
        )

        # Artificially set timestamp to 48 hours ago
        record.timestamp = time.time() - (48 * 3600)
        self.history._save()

        # Prune with 24 hours retention
        removed = self.history.prune_expired(retention_hours=24)
        self.assertEqual(removed, 1)
        self.assertEqual(len(self.history.get_entries()), 0)

    def test_create_kopje_watermark_text(self) -> None:
        test_file = self.history_dir / "ticket.txt"
        test_file.write_text("Receipt #1234\nTotal: 15.00 EUR", encoding="utf-8")

        record = self.history.record_job(
            title="Receipt",
            printer_name="TestPrinter",
            file_path=str(test_file),
        )

        copy_file = self.history.create_copy_file(record)
        self.assertIsNotNone(copy_file)
        self.assertTrue(copy_file.exists())

        content = copy_file.read_text(encoding="utf-8")
        self.assertIn("KOPJE", content)
        self.assertIn("COPY", content)
        self.assertIn("KOPIJA", content)
        self.assertIn("Receipt #1234", content)

    def test_create_kopje_watermark_image(self) -> None:
        img_path = self.history_dir / "photo.png"
        img = Image.new("RGB", (384, 200), color=(255, 255, 255))
        img.save(img_path)

        record = self.history.record_job(
            title="Photo",
            printer_name="TestPrinter",
            file_path=str(img_path),
        )

        copy_file = self.history.create_copy_file(record)
        self.assertIsNotNone(copy_file)
        self.assertTrue(copy_file.exists())

        with Image.open(copy_file) as copy_img:
            # Banner height was added to height
            self.assertEqual(copy_img.width, 384)
            self.assertGreater(copy_img.height, 200)

    def test_clear_all(self) -> None:
        test_file = self.history_dir / "test.txt"
        test_file.write_text("data", encoding="utf-8")
        self.history.record_job(title="Job 1", printer_name="P1", file_path=str(test_file))
        self.history.record_job(title="Job 2", printer_name="P2", file_path=str(test_file))

        self.assertEqual(len(self.history.get_entries()), 2)
        self.history.clear_all()
        self.assertEqual(len(self.history.get_entries()), 0)


if __name__ == "__main__":
    unittest.main()
