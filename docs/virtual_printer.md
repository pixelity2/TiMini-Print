# System Virtual Printer & Print Server Guide

rudietaPrint includes a built-in **Virtual TCP Print Server** (AppSocket/JetDirect port 9100) and **Folder Watcher**, allowing any application on your computer (Word, Chrome, Acrobat, Edge, Notepad, etc.) to print directly to your Bluetooth thermal printer using standard `Ctrl+P`.

---

## 1. Quick Setup (1-Click)

### Graphical Interface (GUI)
1. Open **rudietaPrint**.
2. Click **"Install System Printer (Ctrl+P)"**.
3. Connect your 58mm / 80mm Bluetooth printer.
4. Check **"Virtual Print Server (Port 9100)"**.

### Command Line Interface (CLI)
- **Step 1**: Register the system printer (Run once):
  ```bash
  python timiniprint_command_line.py --install-system-printer
  ```
- **Step 2**: Start the server service:
  ```bash
  python timiniprint_command_line.py --listen-port 9100
  ```

---

## 2. Manual OS Printer Registration

If you prefer to configure the system printer manually:

### Windows Setup
1. Open **Settings** > **Bluetooth & devices** > **Printers & scanners** > **Add device** > **Add manually**.
2. Choose **"Add a local printer or network printer with manual settings"**.
3. Select **"Create a new port"** -> Type: **Standard TCP/IP Port**.
4. Enter Hostname or IP address: `127.0.0.1`, Port name: `rudietaPRINT_TCP_Port`.
5. Select Driver: **Generic / Text Only** or **Generic Class Driver**.
6. Name the printer **"rudietaPRINT 58mm Printer"** and click **Finish**.

### Linux & macOS Setup (CUPS)
Run the following command in terminal:
```bash
lpadmin -p "rudietaPRINT_58mm_Printer" -v "socket://127.0.0.1:9100" -E
```

---

## 3. Printing via Hot Directory (Spooler)

You can also run rudietaPrint in directory watcher mode:
```bash
python timiniprint_command_line.py --watch-dir ./print_spool
```
Any PDF, PNG, JPG, or TXT file dropped into `./print_spool` will be automatically printed and removed.

---

## 4. 58mm Thermal Roll Sizing & Auto-Scaling

- Standard 58mm thermal printers have a printable raster width of **384 pixels**.
- When receiving documents via `Ctrl+P` (PDF, images, or text), rudietaPrint automatically fits and scales document pages to your printer's exact paper roll width without clipping or overflowing.
