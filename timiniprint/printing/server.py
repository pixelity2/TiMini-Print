from __future__ import annotations

import asyncio
import inspect
import os
import platform
import re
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


def clean_escpos_payload_to_text(data: bytes) -> str:
    """Decode and sanitize raw ESC/POS or text payload by removing hardware control codes."""
    if not data:
        return ""
    # Strip common ESC/POS sequences:
    cleaned = re.sub(rb"\x1b@|\x1b2", b"", data)
    cleaned = re.sub(rb"\x1b[!aEd\-3][\x00-\xff]", b"", cleaned)
    cleaned = re.sub(rb"\x1d[!B][\x00-\xff]", b"", cleaned)
    cleaned = re.sub(rb"\x1dV[\x00\x01]|\x1d[VA][\x00-\xff]", b"", cleaned)
    cleaned = re.sub(rb"\x1bp[\x00-\xff]{3}", b"", cleaned)
    cleaned = re.sub(rb"\x1c[p\x70][\x00-\xff]{2}", b"", cleaned)

    # Try decoding as UTF-8, then CP1252 / Latin-1 for European receipt text
    try:
        text = cleaned.decode("utf-8")
    except UnicodeDecodeError:
        try:
            text = cleaned.decode("cp1252", errors="replace")
        except Exception:
            text = cleaned.decode("latin-1", errors="replace")

    # Filter remaining non-printable control chars except \n, \r, \t
    filtered = "".join(ch for ch in text if ch in ("\n", "\r", "\t") or (ord(ch) >= 32 and ord(ch) != 127))
    return filtered.replace("\r\n", "\n").replace("\r", "\n").strip()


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
        self.on_print_rejected: Optional[Callable] = None
        self.on_job_printed: Optional[Callable] = None
        self._server: Optional[asyncio.AbstractServer] = None
        self._lock = asyncio.Lock()
        self._active_jobs = 0

    def _resolve_settings(self) -> PrintSettings:
        if callable(self.settings):
            return self.settings()
        return self.settings

    async def _get_connected_printer(self) -> Optional[ConnectedPrinter]:
        try:
            from .connected import ConnectedPrinter
            if isinstance(self.printer_provider, ConnectedPrinter) or hasattr(self.printer_provider, "print_file"):
                return self.printer_provider
            res = self.printer_provider()
            if inspect.isawaitable(res):
                return await res
            return res
        except Exception:
            return None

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
                if printer is None:
                    self.reporter.warning("PrintServer", detail="Print job REJECTED: Bluetooth printer is not connected!")
                    if hasattr(self, "on_print_rejected") and callable(self.on_print_rejected):
                        try:
                            self.on_print_rejected(client_addr)
                        except Exception:
                            pass
                    return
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
                        text_str = clean_escpos_payload_to_text(bytes(payload))
                        if text_str:
                            await printer.print_text(text_str, settings=current_settings)
                elif ext == ".txt":
                    try:
                        text_str = bytes(payload).decode("utf-8")
                    except UnicodeDecodeError:
                        text_str = bytes(payload).decode("cp1252", errors="replace")
                    await printer.print_text(text_str, settings=current_settings)
                else:
                    await printer.print_file(temp_path, settings=current_settings)
                if hasattr(self, "on_job_printed") and callable(self.on_job_printed):
                    try:
                        self.on_job_printed(0.12)
                    except Exception:
                        pass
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
                        try:
                            text_str = filepath.read_text(encoding="utf-8")
                        except UnicodeDecodeError:
                            text_str = filepath.read_text(encoding="cp1252", errors="replace")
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
    method: str = "graphical",
) -> tuple[bool, str]:
    """Register virtual printer port and device in Windows, Linux, or macOS according to chosen method."""
    os_name = sys.platform

    if os_name == "win32":
        install_gfx = method in ("graphical", "both")
        install_ascii = method in ("ascii", "both")

        gfx_name = printer_name if method == "graphical" else f"{printer_name} (Graphics)"
        ascii_name = printer_name if method == "ascii" else f"{printer_name} (ASCII Text)"

        gfx_script = f"""
$gfxName = '{gfx_name}'
if (Get-Printer -Name $gfxName -ErrorAction SilentlyContinue) {{
    Set-Printer -Name $gfxName -DriverName $gfxDriver -PortName $portName
}} else {{
    Add-Printer -Name $gfxName -DriverName $gfxDriver -PortName $portName
}}
""" if install_gfx else ""

        ascii_script = f"""
$asciiName = '{ascii_name}'
if (Get-Printer -Name $asciiName -ErrorAction SilentlyContinue) {{
    Set-Printer -Name $asciiName -DriverName 'Generic / Text Only' -PortName $portName
}} else {{
    Add-Printer -Name $asciiName -DriverName 'Generic / Text Only' -PortName $portName
}}
""" if install_ascii else ""

        ps_script = f"""
$ErrorActionPreference = 'Stop'
$portName = '{port_name}'
$ip = '{host}'
$portNum = {port}

if (-not (Get-PrinterPort -Name $portName -ErrorAction SilentlyContinue)) {{
    Add-PrinterPort -Name $portName -PrinterHostAddress $ip -PortNumber $portNum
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

{gfx_script}
{ascii_script}
"""
        try:
            res = subprocess.run(
                ["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", ps_script],
                capture_output=True,
                text=True,
                check=True,
            )
            installed_types = []
            if install_gfx:
                installed_types.append("Graphics")
            if install_ascii:
                installed_types.append("ASCII Text")
            desc = " and ".join(installed_types) or "Printer"
            return True, f"Successfully installed '{printer_name}' ({desc}) on Windows (Port {port})."
        except subprocess.CalledProcessError as err:
            err_msg = err.stderr.strip() or err.stdout.strip() or str(err)
            return False, f"Failed to install printer on Windows: {err_msg}"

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


PRECONFIGURED_PRINT_SERVICES: list[dict] = [
    {
        "id": "receipt_fast",
        "name": "rudietaPRINT - Fatura e Shpejtë (Receipt FAST)",
        "port": 9100,
        "method": "graphical",
        "image_mode": "threshold",
        "blackening": 3,
        "contrast": "default",
        "description": "Fast receipt printing with high-speed threshold raster",
    },
    {
        "id": "receipt_quality",
        "name": "rudietaPRINT - Fatura me Kualitet (Receipt QUALITY)",
        "port": 9101,
        "method": "graphical",
        "image_mode": "atkinson",
        "blackening": 5,
        "contrast": "high",
        "description": "High contrast deep black receipt with sharp barcodes",
    },
    {
        "id": "receipt_fast_quality",
        "name": "rudietaPRINT - Fatura Shpejtë + Kualitet (FAST+QUALITY)",
        "port": 9102,
        "method": "graphical",
        "image_mode": "bayer_8",
        "blackening": 4,
        "contrast": "high",
        "description": "Balanced high-speed & high-quality receipt printing",
    },
    {
        "id": "photo",
        "name": "rudietaPRINT - Foto (Photo)",
        "port": 9103,
        "method": "graphical",
        "image_mode": "floyd_steinberg",
        "blackening": 4,
        "contrast": "default",
        "description": "Smooth photo dithering with natural tonal gradients",
    },
    {
        "id": "doc_graphical",
        "name": "rudietaPRINT - Dokument Grafik (PDF / Logo)",
        "port": 9104,
        "method": "graphical",
        "image_mode": "atkinson",
        "blackening": 5,
        "contrast": "high",
        "description": "High-resolution document and logo printing",
    },
    {
        "id": "doc_ascii",
        "name": "rudietaPRINT - Dokument ASCII (Vetëm Tekst)",
        "port": 9105,
        "method": "ascii",
        "image_mode": None,
        "blackening": 3,
        "contrast": "default",
        "description": "Direct hardware ASCII text stream",
    },
]


def get_installed_windows_printers() -> list[str]:
    """Return list of printer names currently installed in Windows."""
    if sys.platform != "win32":
        return []
    try:
        ps_cmd = 'Get-Printer | Select-Object -ExpandProperty Name'
        res = subprocess.run(
            ["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", ps_cmd],
            capture_output=True,
            text=True,
            timeout=5.0,
            check=True,
        )
        return [line.strip() for line in res.stdout.splitlines() if line.strip()]
    except Exception:
        return []


def install_service_printer(service: dict, host: str = "127.0.0.1") -> tuple[bool, str]:
    """Install a specific preconfigured print service as a Windows printer."""
    name = service["name"]
    port = service["port"]
    method = service.get("method", "graphical")
    port_name = f"rudieta_port_{port}"
    return install_system_printer_helper(
        printer_name=name,
        port_name=port_name,
        host=host,
        port=port,
        method=method,
    )


def uninstall_service_printer(service: dict) -> tuple[bool, str]:
    """Remove a specific print service printer and its port from Windows."""
    if sys.platform != "win32":
        return False, "Windows only"
    name = service["name"]
    port = service["port"]
    port_name = f"rudieta_port_{port}"
    ps_script = f"""
$ErrorActionPreference = 'SilentlyContinue'
Remove-Printer -Name '{name}'
Remove-PrinterPort -Name '{port_name}'
"""
    try:
        subprocess.run(
            ["powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", ps_script],
            capture_output=True,
            text=True,
            timeout=8.0,
            check=True,
        )
        return True, f"Removed '{name}' from Windows."
    except Exception as exc:
        return False, f"Failed to remove '{name}': {exc}"


class MultiServicePrintServer:
    """Manages multiple PrintServer instances for different service profiles simultaneously."""

    def __init__(
        self,
        printer_provider: Union[ConnectedPrinter, Callable[[], Awaitable[ConnectedPrinter]]],
        services: Optional[list[dict]] = None,
        host: str = "127.0.0.1",
        reporter: reporting.Reporter = reporting.DUMMY_REPORTER,
        on_print_rejected: Optional[Callable] = None,
        on_job_printed: Optional[Callable] = None,
    ) -> None:
        self.printer_provider = printer_provider
        self.services = list(services or PRECONFIGURED_PRINT_SERVICES)
        self.host = host
        self.reporter = reporter
        self.on_print_rejected = on_print_rejected
        self.on_job_printed = on_job_printed
        self._servers: list[PrintServer] = []
        self._running = False

    async def start(self) -> None:
        if self._running:
            return
        self._running = True
        self._servers.clear()

        from .settings import ImageMode

        mode_map = {
            "threshold": ImageMode.THRESHOLD,
            "atkinson": ImageMode.ATKINSON,
            "floyd_steinberg": ImageMode.FLOYD_STEINBERG,
            "bayer_4": ImageMode.BAYER_4,
            "bayer_8": ImageMode.BAYER_8,
        }

        for svc in self.services:
            port = svc["port"]
            method = svc.get("method", "graphical")
            dither_key = svc.get("image_mode")
            img_mode = mode_map.get(dither_key) if dither_key else None
            is_ascii = (method == "ascii")

            settings = PrintSettings(
                text_mode=is_ascii,
                image_mode=img_mode,
                blackening=svc.get("blackening", 5),
                contrast=svc.get("contrast", "default"),
                trim_side_margins=True,
                trim_top_bottom_margins=True,
            )

            server = PrintServer(
                self.printer_provider,
                host=self.host,
                port=port,
                settings=settings,
                reporter=self.reporter,
            )
            server.on_print_rejected = self.on_print_rejected
            server.on_job_printed = self.on_job_printed
            try:
                await server.start()
                self._servers.append(server)
            except Exception as exc:
                self.reporter.warning("MultiServicePrintServer", detail=f"Failed to start server on port {port}: {exc}")

    async def stop(self) -> None:
        self._running = False
        for s in self._servers:
            try:
                await s.stop()
            except Exception:
                pass
        self._servers.clear()

