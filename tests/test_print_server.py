from __future__ import annotations

import asyncio
from pathlib import Path
import tempfile
import unittest
from unittest.mock import AsyncMock, MagicMock

from timiniprint.printing.server import (
    DirectoryWatcher,
    PrintServer,
    clean_escpos_payload_to_text,
    detect_payload_file_extension,
    install_system_printer_helper,
    parse_escpos_raster,
)


class TestPrintServer(unittest.IsolatedAsyncioTestCase):
    def test_detect_payload_file_extension(self):
        self.assertEqual(detect_payload_file_extension(b"%PDF-1.4 ..."), ".pdf")
        self.assertEqual(detect_payload_file_extension(b"\x89PNG\r\n\x1a\n..."), ".png")
        self.assertEqual(detect_payload_file_extension(b"\xff\xd8\xff\xe0..."), ".jpg")
        self.assertEqual(detect_payload_file_extension(b"BM\x36\x00..."), ".bmp")
        self.assertEqual(detect_payload_file_extension(b"GIF89a..."), ".gif")
        self.assertEqual(detect_payload_file_extension(b"\x1d\x76\x30\x00\x02\x00\x02\x00\xff\x00\x00\xff"), ".escpos")
        self.assertEqual(detect_payload_file_extension(b"Hello World"), ".txt")

    def test_parse_escpos_raster(self):
        # GS v 0 m=0 xL=2 xH=0 yL=2 yH=0 data: 4 bytes
        escpos_data = b"\x1d\x76\x30\x00\x02\x00\x02\x00\xff\x00\x00\xff"
        png_path = parse_escpos_raster(escpos_data)
        self.assertIsNotNone(png_path)
        if png_path:
            self.assertTrue(Path(png_path).exists())
            import os
            os.remove(png_path)

    async def test_print_server_tcp_receipt(self):
        mock_printer = MagicMock()
        mock_printer.print_text = AsyncMock()
        mock_printer.print_file = AsyncMock()

        server = PrintServer(printer_provider=mock_printer, host="127.0.0.1", port=0)
        actual_server = await server.start()
        sockets = actual_server.sockets
        self.assertIsNotNone(sockets)
        self.assertGreater(len(sockets), 0)
        assigned_port = sockets[0].getsockname()[1]

        try:
            reader, writer = await asyncio.open_connection("127.0.0.1", assigned_port)
            writer.write(b"Test text line 1\nTest text line 2")
            await writer.drain()
            writer.close()
            await writer.wait_closed()

            await asyncio.sleep(0.1)

            mock_printer.print_text.assert_called_once()
            args, kwargs = mock_printer.print_text.call_args
            self.assertIn("Test text line 1", args[0])
            self.assertEqual(kwargs["settings"].blackening, 5)
            self.assertTrue(kwargs["settings"].trim_side_margins)
            self.assertTrue(kwargs["settings"].trim_top_bottom_margins)
        finally:
            await server.stop()

    async def test_print_server_dynamic_settings(self):
        from timiniprint.printing.settings import PrintSettings

        mock_printer = MagicMock()
        mock_printer.print_text = AsyncMock()

        custom_blackening = 4
        server = PrintServer(
            printer_provider=mock_printer,
            host="127.0.0.1",
            port=0,
            settings=lambda: PrintSettings(blackening=custom_blackening, trim_side_margins=True),
        )
        actual_server = await server.start()
        assigned_port = actual_server.sockets[0].getsockname()[1]

        try:
            reader, writer = await asyncio.open_connection("127.0.0.1", assigned_port)
            writer.write(b"Dynamic settings test")
            await writer.drain()
            writer.close()
            await writer.wait_closed()

            await asyncio.sleep(0.1)

            mock_printer.print_text.assert_called_once()
            _, kwargs = mock_printer.print_text.call_args
            self.assertEqual(kwargs["settings"].blackening, 4)
        finally:
            await server.stop()

    async def test_directory_watcher_poll(self):
        with tempfile.TemporaryDirectory() as tmp_dir:
            tmp_path = Path(tmp_dir)
            mock_printer = MagicMock()
            mock_printer.print_file = AsyncMock()
            mock_printer.print_text = AsyncMock()

            watcher = DirectoryWatcher(watch_dir=tmp_path, printer_provider=mock_printer)

            test_file = tmp_path / "receipt.txt"
            test_file.write_text("Hello from spool folder", encoding="utf-8")

            await watcher.poll_once()

            mock_printer.print_text.assert_called_once_with("Hello from spool folder", settings=watcher.settings)
            self.assertFalse(test_file.exists())

    def test_install_system_printer_helper_signature(self):
        ok, msg = install_system_printer_helper(printer_name="Test_Virtual_Printer", method="graphical")
        self.assertIsInstance(ok, bool)
        self.assertIsInstance(msg, str)

        ok2, msg2 = install_system_printer_helper(printer_name="Test_Virtual_Printer", method="ascii")
        self.assertIsInstance(ok2, bool)
        self.assertIsInstance(msg2, str)

    def test_clean_escpos_payload_to_text(self):
        raw = b"\x1b@\x1ba\x01\x1bE\x01RECEIPT #101\n\x1ba\x00Total: 25.50 EUR\n\x1dV\x00"
        cleaned = clean_escpos_payload_to_text(raw)
        self.assertIn("RECEIPT #101", cleaned)
        self.assertIn("Total: 25.50 EUR", cleaned)
        self.assertNotIn("\x1b", cleaned)
        self.assertNotIn("\x1d", cleaned)

    async def test_print_server_rejection_when_disconnected(self):
        rejected_calls = []

        def on_rejected(client_addr):
            rejected_calls.append(client_addr)

        # Provider that returns None (disconnected)
        server = PrintServer(
            printer_provider=lambda: None,
            host="127.0.0.1",
            port=0,
        )
        server.on_print_rejected = on_rejected
        actual_server = await server.start()
        assigned_port = actual_server.sockets[0].getsockname()[1]

        try:
            reader, writer = await asyncio.open_connection("127.0.0.1", assigned_port)
            writer.write(b"Rejected print payload")
            await writer.drain()
            writer.close()
            await writer.wait_closed()

            await asyncio.sleep(0.1)

            self.assertEqual(len(rejected_calls), 1)
        finally:
            await server.stop()


if __name__ == "__main__":
    unittest.main()
