from __future__ import annotations

import asyncio
import inspect
import os
import platform
import subprocess
import sys
import tempfile
from pathlib import Path
from typing import TYPE_CHECKING, Awaitable, Callable, Optional, Union

from .. import reporting
from .settings import PrintSettings

if TYPE_CHECKING:
    from .connected import ConnectedPrinter


def detect_payload_file_extension(data: bytes) -> str:
    """Detect document/image file extension from raw payload bytes."""
    stripped = data.lstrip(b"\r\n\t \x00")
    if stripped.startswith(b"%PDF"):
        return ".pdf"
    if stripped.startswith(b"\x89PNG"):
        return ".png"
    if stripped.startswith(b"\xff\xd8\xff"):
        return ".jpg"
    if stripped.startswith(b"BM"):
        return ".bmp"
    if stripped.startswith(b"GIF8"):
        return ".gif"
    if b"\x1d\x76\x30" in data or b"\x1dv0" in data:
        return ".escpos"
    return ".txt"


def parse_escpos_raster(data: bytes) -> Optional[str]:
    """Extract GS v 0 (1D 76 30) ESC/POS raster chunks and convert to a temporary PNG file path."""
    slices = []
    pos = 0
    width_px = 0

    while pos < len(data):
        idx = data.find(b"\x1d\x76\x30", pos)
        if idx == -1:
            idx = data.find(b"\x1dv0", pos)
        if idx == -1:
            break
        if idx + 8 > len(data):
            break

        m = data[idx + 3]
        xL = data[idx + 4]
        xH = data[idx + 5]
        yL = data[idx + 6]
        yH = data[idx + 7]

        bytes_per_line = xL + (xH << 8)
        lines = yL + (yH << 8)
        data_len = bytes_per_line * lines

        start_data = idx + 8
        end_data = start_data + data_len
        if end_data > len(data):
            break

        chunk_data = data[start_data:end_data]
        if bytes_per_line > 0 and lines > 0:
            width_px = max(width_px, bytes_per_line * 8)
            slices.append((bytes_per_line, lines, chunk_data))
        pos = end_data

    if not slices or width_px == 0:
        return None

    total_height = sum(s[1] for s in slices)
    target_bytes_per_line = width_px // 8
    full_bytes = bytearray()

    for bytes_per_line, lines, chunk in slices:
        for line_idx in range(lines):
            line_data = chunk[line_idx * bytes_per_line : (line_idx + 1) * bytes_per_line]
            if len(line_data) < target_bytes_per_line:
                line_data = line_data + b"\x00" * (target_bytes_per_line - len(line_data))
            # Invert bits: ESC/POS 1 (black) -> PIL 0 (black)
            inverted = bytes(~b & 0xFF for b in line_data)
            full_bytes.extend(inverted)

    try:
        from PIL import Image
        img = Image.frombytes("1", (width_px, total_height), bytes(full_bytes))
        temp_png = tempfile.NamedTemporaryFile(suffix=".png", delete=False)
        img.save(temp_png.name, format="PNG")
        temp_png.close()
        return temp_png.name
    except Exception:
        return None


def default_server_print_settings() -> PrintSettings:
    """Return default high-quality print settings for print server and directory watcher."""
    return PrintSettings(
        blackening=5,
        trim_side_margins=True,
        trim_top_bottom_margins=True,
    )


class PrintServer:
    """Async RAW TCP socket print server (AppSocket/JetDirect port 9100)."""

    def __init__(
        self,
        printer_provider: Union[ConnectedPrinter, Callable[[], Awaitable[ConnectedPrinter]]],
        *,
        host: str = "127.0.0.1",
        port: int = 9100,
        settings: Optional[Union[PrintSettings, Callable[[], PrintSettings]]] = None,
        reporter: reporting.Reporter = reporting.DUMMY_REPORTER,
    ) -> None:
        self.printer_provider = printer_provider
        self.host = host
        self.port = port
        self.settings = default_server_print_settings() if settings is None else settings
        self.reporter = reporter
        self._server: Optional[asyncio.AbstractServer] = None
        self._lock = asyncio.Lock()
        self._active_jobs = 0

    def _resolve_settings(self) -> PrintSettings:
        if callable(self.settings):
            return self.settings()
        return self.settings

    async def _get_connected_printer(self) -> ConnectedPrinter:
        from .connected import ConnectedPrinter
        if isinstance(self.printer_provider, ConnectedPrinter) or hasattr(self.printer_provider, "print_file"):
            return self.printer_provider
        res = self.printer_provider()
        if inspect.isawaitable(res):
            return await res
        return res

    async def handle_client(self, reader: asyncio.StreamReader, writer: asyncio.StreamWriter) -> None:
        client_addr = writer.get_extra_info("peername")
        self.reporter.debug("PrintServer", detail=f"Accepted TCP connection from {client_addr}")
        payload = bytearray()
        try:
            while True:
                chunk = await reader.read(65536)
                if not chunk:
                    break
                payload.extend(chunk)
        except Exception as exc:
            self.reporter.warning("PrintServer", detail=f"Read error from {client_addr}: {exc}")
        finally:
            try:
                writer.close()
                await writer.wait_closed()
            except Exception:
                pass

        if not payload:
            self.reporter.debug("PrintServer", detail="Received empty TCP print payload, ignoring")
            return

        ext = detect_payload_file_extension(bytes(payload))
        self.reporter.debug("PrintServer", detail=f"Received {len(payload)} bytes from {client_addr} (detected: {ext})")

        temp_file = tempfile.NamedTemporaryFile(suffix=ext, delete=False)
        temp_path = temp_file.name
        try:
            temp_file.write(payload)
            temp_file.close()

            current_settings = self._resolve_settings()

            async with self._lock:
                printer = await self._get_connected_printer()
                if ext == ".escpos":
                    png_path = parse_escpos_raster(bytes(payload))
                    if png_path and os.path.exists(png_path):
                        try:
                            await printer.print_file(png_path, settings=current_settings)
                        finally:
                            try:
                                os.remove(png_path)
                            except OSError:
                                pass
                    else:
                        text_str = payload.decode("utf-8", errors="replace")
                        await printer.print_text(text_str, settings=current_settings)
                elif ext == ".txt":
                    text_str = payload.decode("utf-8", errors="replace")
                    await printer.print_text(text_str, settings=current_settings)
                else:
                    await printer.print_file(temp_path, settings=current_settings)
                self.reporter.debug("PrintServer", detail=f"Successfully printed job from {client_addr}")
        except Exception as exc:
            self.reporter.error("PrintServer", detail=f"Failed to print job from {client_addr}: {exc}", exc=exc)
        finally:
            if os.path.exists(temp_path):
                try:
                    os.remove(temp_path)
                except OSError:
                    pass

    async def start(self) -> asyncio.AbstractServer:
        if self._server is not None:
            return self._server
        self._server = await asyncio.start_server(self.handle_client, host=self.host, port=self.port)
        self.reporter.debug("PrintServer", detail=f"Print server listening on {self.host}:{self.port}")
        return self._server

    async def stop(self) -> None:
        if self._server is None:
            return
        self._server.close()
        await self._server.wait_closed()
        self._server = None
        self.reporter.debug("PrintServer", detail="Print server stopped")

    async def run_forever(self) -> None:
        server = await self.start()
        async with server:
            await server.serve_forever()


class DirectoryWatcher:
    """Monitors a directory for dropped printable files and prints them sequentially."""

    SUPPORTED_EXTENSIONS = {".pdf", ".png", ".jpg", ".jpeg", ".bmp", ".gif", ".txt"}

    def __init__(
        self,
        watch_dir: Union[str, Path],
        printer_provider: Union[ConnectedPrinter, Callable[[], Awaitable[ConnectedPrinter]]],
        *,
        poll_interval: float = 1.0,
        settings: Optional[Union[PrintSettings, Callable[[], PrintSettings]]] = None,
        reporter: reporting.Reporter = reporting.DUMMY_REPORTER,
    ) -> None:
        self.watch_dir = Path(watch_dir)
        self.printer_provider = printer_provider
        self.poll_interval = poll_interval
        self.settings = default_server_print_settings() if settings is None else settings
        self.reporter = reporter
        self._running = False
        self._lock = asyncio.Lock()

    def _resolve_settings(self) -> PrintSettings:
        if callable(self.settings):
            return self.settings()
        return self.settings

    async def _get_connected_printer(self) -> ConnectedPrinter:
        from .connected import ConnectedPrinter
        if isinstance(self.printer_provider, ConnectedPrinter) or hasattr(self.printer_provider, "print_file"):
            return self.printer_provider
        res = self.printer_provider()
        if inspect.isawaitable(res):
            return await res
        return res

    async def poll_once(self) -> None:
        if not self.watch_dir.exists():
            self.watch_dir.mkdir(parents=True, exist_ok=True)

        candidates = sorted(
            [
                p for p in self.watch_dir.iterdir()
                if p.is_file() and p.suffix.lower() in self.SUPPORTED_EXTENSIONS
            ],
            key=lambda p: p.stat().st_mtime,
        )

        for filepath in candidates:
            self.reporter.debug("DirectoryWatcher", detail=f"Found file to print: {filepath.name}")
            current_settings = self._resolve_settings()
            async with self._lock:
                try:
                    printer = await self._get_connected_printer()
                    if filepath.suffix.lower() == ".txt":
                        text_str = filepath.read_text(encoding="utf-8", errors="replace")
                        await printer.print_text(text_str, settings=current_settings)
                    else:
                        await printer.print_file(str(filepath), settings=current_settings)
                    self.reporter.debug("DirectoryWatcher", detail=f"Printed file: {filepath.name}")
                    filepath.unlink(missing_ok=True)
                except Exception as exc:
                    self.reporter.error("DirectoryWatcher", detail=f"Error printing {filepath.name}: {exc}", exc=exc)

    async def run_forever(self) -> None:
        self._running = True
        self.reporter.debug("DirectoryWatcher", detail=f"Watching directory: {self.watch_dir.resolve()}")
        while self._running:
            try:
                await self.poll_once()
            except Exception as exc:
                self.reporter.warning("DirectoryWatcher", detail=f"Directory watcher poll error: {exc}")
            await asyncio.sleep(self.poll_interval)

    def stop(self) -> None:
        self._running = False


def install_system_printer_helper(
    printer_name: str = "rudietaPRINT 58mm Printer",
    port_name: str = "rudietaPRINT_TCP_Port",
    host: str = "127.0.0.1",
    port: int = 9100,
) -> tuple[bool, str]:
    """Register virtual printer port and device in Windows, Linux, or macOS."""
    os_name = sys.platform

    if os_name == "win32":
        ps_script = f"""
$ErrorActionPreference = 'Stop'
$portName = '{port_name}'
$ip = '{host}'
$portNum = {port}

if (-not (Get-PrinterPort -Name $portName -ErrorAction SilentlyContinue)) {{
    Add-PrinterPort -Name $portName -PrinterHostAddress $ip -PortNumber $portNum -SNMP 0
}}

if (-not (Get-PrinterDriver -Name 'Generic / Text Only' -ErrorAction SilentlyContinue)) {{
    try {{
        Add-PrinterDriver -Name 'Generic / Text Only' -ErrorAction SilentlyContinue
    }} catch {{}}
}}

$gfxDriver = 'Generic / Text Only'
$preferredDrivers = @('XP-58C', 'POS-58', 'POS-58 Series', 'Generic 58mm Printer')
foreach ($d in $preferredDrivers) {{
    if (Get-PrinterDriver -Name $d -ErrorAction SilentlyContinue) {{
        $gfxDriver = $d
        break
    }}
}}

# 1. Install Graphical printer (supports QR codes, images, logos)
$gfxName = "{printer_name} (Graphics)"
if (Get-Printer -Name $gfxName -ErrorAction SilentlyContinue) {{
    Set-Printer -Name $gfxName -DriverName $gfxDriver -PortName $portName
}} else {{
    Add-Printer -Name $gfxName -DriverName $gfxDriver -PortName $portName
}}

# 2. Install ASCII Text printer (fast text mode)
$asciiName = "{printer_name} (ASCII Text)"
if (Get-Printer -Name $asciiName -ErrorAction SilentlyContinue) {{
    Set-Printer -Name $asciiName -DriverName 'Generic / Text Only' -PortName $portName
}} else {{
    Add-Printer -Name $asciiName -DriverName 'Generic / Text Only' -PortName $portName
}}

# 3. Remove Legacy printer if exists
if (Get-Printer -Name '{printer_name}' -ErrorAction SilentlyContinue) {{
    Remove-Printer -Name '{printer_name}' -ErrorAction SilentlyContinue
}}
"""
        try:
            res = subprocess.run(
                ["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", ps_script],
                capture_output=True,
                text=True,
                check=True,
            )
            return True, f"Successfully installed '{printer_name} (Graphics)' and '{printer_name} (ASCII Text)' on Windows (Port {port})."
        except subprocess.CalledProcessError as err:
            err_msg = err.stderr.strip() or err.stdout.strip() or str(err)
            return False, f"Failed to install printers on Windows: {err_msg}"

    elif os_name in ("linux", "darwin"):
        uri = f"socket://{host}:{port}"
        gfx_name = f"{printer_name}_Graphics".replace(" ", "_")
        ascii_name = f"{printer_name}_ASCII".replace(" ", "_")
        cups_cmd1 = ["lpadmin", "-p", gfx_name, "-v", uri, "-E"]
        cups_cmd2 = ["lpadmin", "-p", ascii_name, "-v", uri, "-E"]
        try:
            subprocess.run(cups_cmd1, capture_output=True, text=True, check=True)
            subprocess.run(cups_cmd2, capture_output=True, text=True, check=True)
            return True, f"Successfully registered '{gfx_name}' and '{ascii_name}' in CUPS ({uri})."
        except FileNotFoundError:
            return False, "lpadmin command not found. Please ensure CUPS is installed."
        except subprocess.CalledProcessError as err:
            return False, f"CUPS lpadmin error: {err.stderr.strip()}"

    return False, f"Unsupported operating system for automated registration: {os_name}"
