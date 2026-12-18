"""Theme styling for rudietaPRINT Desktop GUI (Light and Dark modes)."""
from __future__ import annotations

import tkinter as tk
from tkinter import ttk

THEME_LIGHT = "light"
THEME_DARK = "dark"

PALETTES = {
    THEME_LIGHT: {
        "bg": "#f4f5f7",
        "surface": "#ffffff",
        "surface_alt": "#eef1f5",
        "text": "#1f2937",
        "text_muted": "#6b7280",
        "primary": "#2563eb",
        "primary_hover": "#1d4ed8",
        "primary_text": "#ffffff",
        "accent": "#059669",
        "border": "#d1d5db",
        "entry_bg": "#ffffff",
        "entry_fg": "#111827",
        "card_bg": "#ffffff",
        "select_bg": "#bfdbfe",
        "select_fg": "#1e3a8a",
    },
    THEME_DARK: {
        "bg": "#13151f",
        "surface": "#1c1f2e",
        "surface_alt": "#262a3d",
        "text": "#f1f5f9",
        "text_muted": "#94a3b8",
        "primary": "#3b82f6",
        "primary_hover": "#60a5fa",
        "primary_text": "#ffffff",
        "accent": "#10b981",
        "border": "#33384c",
        "entry_bg": "#232738",
        "entry_fg": "#f8fafc",
        "card_bg": "#1c1f2e",
        "select_bg": "#2563eb",
        "select_fg": "#ffffff",
    },
}


def apply_theme(root: tk.Tk, theme: str = THEME_LIGHT) -> None:
    """Apply modern light or dark theme styling to Tkinter/ttk widgets."""
    colors = PALETTES.get(theme, PALETTES[THEME_LIGHT])
    style = ttk.Style(root)
    
    # Try clam theme as baseline for full customization
    try:
        style.theme_use("clam")
    except Exception:
        pass

    root.configure(bg=colors["bg"])
    try:
        root.option_add("*Scale.background", colors["surface"])
        root.option_add("*Scale.foreground", colors["text"])
        root.option_add("*Scale.troughColor", colors["surface_alt"])
        root.option_add("*Scale.activeBackground", colors["primary"])
        root.option_add("*Scale.highlightThickness", 0)
        root.option_add("*Text.background", colors["entry_bg"])
        root.option_add("*Text.foreground", colors["entry_fg"])
        root.option_add("*Text.insertBackground", colors["text"])
    except Exception:
        pass

    # Style existing tk.Scale widgets if any
    def _style_tk_widgets(w):
        try:
            if isinstance(w, tk.Scale):
                w.configure(bg=colors["surface"], fg=colors["text"], troughcolor=colors["surface_alt"], highlightthickness=0)
            elif isinstance(w, tk.Text):
                w.configure(bg=colors["entry_bg"], fg=colors["entry_fg"], insertbackground=colors["text"])
        except Exception:
            pass
        for child in w.winfo_children():
            _style_tk_widgets(child)

    try:
        _style_tk_widgets(root)
    except Exception:
        pass

    # Base TFrame
    style.configure(
        "TFrame",
        background=colors["bg"],
    )
    style.configure(
        "Card.TFrame",
        background=colors["surface"],
        relief="flat",
    )
    style.configure(
        "Header.TFrame",
        background=colors["surface"],
    )

    # Base TLabel
    style.configure(
        "TLabel",
        background=colors["bg"],
        foreground=colors["text"],
        font=("Segoe UI", 9),
    )
    style.configure(
        "Card.TLabel",
        background=colors["surface"],
        foreground=colors["text"],
        font=("Segoe UI", 9),
    )
    style.configure(
        "HeaderTitle.TLabel",
        background=colors["surface"],
        foreground=colors["primary"],
        font=("Segoe UI", 14, "bold"),
    )
    style.configure(
        "Muted.TLabel",
        background=colors["surface"],
        foreground=colors["text_muted"],
        font=("Segoe UI", 8),
    )
    style.configure(
        "BadgeConnected.TLabel",
        background="#dcfce7" if theme == THEME_LIGHT else "#064e3b",
        foreground="#15803d" if theme == THEME_LIGHT else "#86efac",
        font=("Segoe UI", 8, "bold"),
        padding=(6, 2),
    )
    style.configure(
        "BadgeDisconnected.TLabel",
        background="#fee2e2" if theme == THEME_LIGHT else "#7f1d1d",
        foreground="#b91c1c" if theme == THEME_LIGHT else "#fca5a5",
        font=("Segoe UI", 8, "bold"),
        padding=(6, 2),
    )

    # LabelFrame
    style.configure(
        "TLabelframe",
        background=colors["surface"],
        foreground=colors["text"],
        relief="solid",
        borderwidth=1,
    )
    style.configure(
        "TLabelframe.Label",
        background=colors["surface"],
        foreground=colors["primary"],
        font=("Segoe UI", 9, "bold"),
    )

    # Base TButton
    style.configure(
        "TButton",
        background=colors["surface_alt"],
        foreground=colors["text"],
        font=("Segoe UI", 9),
        borderwidth=1,
        focuscolor="none",
        padding=(8, 4),
    )
    style.map(
        "TButton",
        background=[("active", colors["border"])],
        foreground=[("active", colors["text"])],
    )

    # Primary Action Button (Print)
    style.configure(
        "Primary.TButton",
        background=colors["accent"],
        foreground="#ffffff",
        font=("Segoe UI", 10, "bold"),
        borderwidth=0,
        padding=(14, 6),
    )
    style.map(
        "Primary.TButton",
        background=[("active", "#047857")],
        foreground=[("active", "#ffffff")],
    )

    # Action Motion Button (Feed/Retract)
    style.configure(
        "Motion.TButton",
        background=colors["surface_alt"],
        foreground=colors["text"],
        font=("Segoe UI", 9),
        padding=(8, 4),
    )

    # TCombobox styling & state mapping
    style.configure(
        "TCombobox",
        fieldbackground=colors["entry_bg"],
        background=colors["surface_alt"],
        foreground=colors["entry_fg"],
        selectbackground=colors["select_bg"],
        selectforeground=colors["select_fg"],
        arrowcolor=colors["text"],
        bordercolor=colors["border"],
        lightcolor=colors["border"],
        darkcolor=colors["border"],
        font=("Segoe UI", 9),
    )
    style.map(
        "TCombobox",
        fieldbackground=[("readonly", colors["entry_bg"]), ("!disabled", colors["entry_bg"])],
        foreground=[("readonly", colors["entry_fg"]), ("!disabled", colors["entry_fg"])],
        selectbackground=[("readonly", colors["select_bg"])],
        selectforeground=[("readonly", colors["select_fg"])],
        background=[("active", colors["surface_alt"]), ("!disabled", colors["surface_alt"])],
    )

    # Popdown listbox options for comboboxes
    try:
        root.option_add("*TCombobox*Listbox.background", colors["entry_bg"])
        root.option_add("*TCombobox*Listbox.foreground", colors["entry_fg"])
        root.option_add("*TCombobox*Listbox.selectBackground", colors["select_bg"])
        root.option_add("*TCombobox*Listbox.selectForeground", colors["select_fg"])
        root.option_add("*TCombobox*Listbox.font", ("Segoe UI", 9))
    except Exception:
        pass

    # Entry
    style.configure(
        "TEntry",
        fieldbackground=colors["entry_bg"],
        foreground=colors["entry_fg"],
        insertcolor=colors["text"],
        bordercolor=colors["border"],
        lightcolor=colors["border"],
        darkcolor=colors["border"],
        font=("Segoe UI", 9),
    )
    style.map(
        "TEntry",
        fieldbackground=[("!disabled", colors["entry_bg"])],
        foreground=[("!disabled", colors["entry_fg"])],
    )

    # Checkbutton
    style.configure(
        "TCheckbutton",
        background=colors["surface"],
        foreground=colors["text"],
        font=("Segoe UI", 9),
    )
    style.map(
        "TCheckbutton",
        background=[("active", colors["surface"])],
        foreground=[("active", colors["text"])],
    )

    # Radiobutton
    style.configure(
        "TRadiobutton",
        background=colors["surface"],
        foreground=colors["text"],
        font=("Segoe UI", 9),
    )
    style.map(
        "TRadiobutton",
        background=[("active", colors["surface"])],
        foreground=[("active", colors["text"])],
    )

    # Native Windows 10/11 Dark Titlebar (DWM)
    try:
        import ctypes
        hwnd = root.winfo_id()
        # Ensure we get top-level window handle
        parent = ctypes.windll.user32.GetParent(hwnd)
        if parent:
            hwnd = parent
        val = ctypes.c_int(1 if theme == THEME_DARK else 0)
        ctypes.windll.dwmapi.DwmSetWindowAttribute(hwnd, 20, ctypes.byref(val), 4)  # DWMWA_USE_IMMERSIVE_DARK_MODE
        ctypes.windll.dwmapi.DwmSetWindowAttribute(hwnd, 19, ctypes.byref(val), 4)  # fallback older Windows 10
    except Exception:
        pass
