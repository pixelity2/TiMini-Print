from __future__ import annotations

import configparser
from dataclasses import dataclass
from pathlib import Path

APP_NAME = "rudietaPRINT"
SETTINGS_FILENAME = "settings.ini"


@dataclass(frozen=True)
class AppSettings:
    path: Path

    @classmethod
    def default(cls) -> "AppSettings":
        return cls(default_app_settings_path())

    def load(self) -> configparser.ConfigParser:
        parser = configparser.ConfigParser()
        parser.read(self.path, encoding="utf-8")
        return parser

    def save(self, parser: configparser.ConfigParser) -> None:
        self.path.parent.mkdir(parents=True, exist_ok=True)
        with self.path.open("w", encoding="utf-8") as handle:
            parser.write(handle)

    @staticmethod
    def read_bool(parser: configparser.ConfigParser, section: str, option: str, fallback: bool = False) -> bool:
        if not parser.has_section(section) or not parser.has_option(section, option):
            return fallback
        return parser.getboolean(section, option, fallback=fallback)

    @staticmethod
    def write_bool(parser: configparser.ConfigParser, section: str, option: str, value: bool) -> None:
        if not parser.has_section(section):
            parser.add_section(section)
        parser.set(section, option, "1" if value else "0")

    @staticmethod
    def read_int(parser: configparser.ConfigParser, section: str, option: str, fallback: int = 0) -> int:
        if not parser.has_section(section) or not parser.has_option(section, option):
            return fallback
        try:
            return parser.getint(section, option, fallback=fallback)
        except Exception:
            return fallback

    @staticmethod
    def write_int(parser: configparser.ConfigParser, section: str, option: str, value: int) -> None:
        if not parser.has_section(section):
            parser.add_section(section)
        parser.set(section, option, str(value))

    @staticmethod
    def read_str(parser: configparser.ConfigParser, section: str, option: str, fallback: str = "") -> str:
        if not parser.has_section(section) or not parser.has_option(section, option):
            return fallback
        return parser.get(section, option, fallback=fallback)

    @staticmethod
    def write_str(parser: configparser.ConfigParser, section: str, option: str, value: str) -> None:
        if not parser.has_section(section):
            parser.add_section(section)
        parser.set(section, option, str(value))

    @staticmethod
    def read_float(parser: configparser.ConfigParser, section: str, option: str, fallback: float = 0.0) -> float:
        if not parser.has_section(section) or not parser.has_option(section, option):
            return fallback
        try:
            return parser.getfloat(section, option, fallback=fallback)
        except Exception:
            return fallback

    @staticmethod
    def write_float(parser: configparser.ConfigParser, section: str, option: str, value: float) -> None:
        if not parser.has_section(section):
            parser.add_section(section)
        parser.set(section, option, str(round(value, 3)))



def default_app_settings_path() -> Path:
    from platformdirs import user_config_path

    target = user_config_path(APP_NAME, appauthor=False) / SETTINGS_FILENAME
    if not target.exists():
        for legacy_name in ("rudietaPrint", "TiMini-Print"):
            legacy_target = user_config_path(legacy_name, appauthor=False) / SETTINGS_FILENAME
            if legacy_target.exists():
                return legacy_target
    return target
