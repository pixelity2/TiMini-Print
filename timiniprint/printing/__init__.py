"""Printing package."""
from typing import TYPE_CHECKING

from .errors import PrinterNotReadyError

if TYPE_CHECKING:
    from .server import DirectoryWatcher, PrintServer, install_system_printer_helper


def __getattr__(name: str):
    if name in ("DirectoryWatcher", "PrintServer", "install_system_printer_helper"):
        from . import server
        return getattr(server, name)
    raise AttributeError(f"module {__name__!r} has no attribute {name!r}")


__all__ = ["PrinterNotReadyError", "DirectoryWatcher", "PrintServer", "install_system_printer_helper"]

