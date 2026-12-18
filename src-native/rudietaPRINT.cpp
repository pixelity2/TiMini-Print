#define WIN32_LEAN_AND_MEAN
#ifndef UNICODE
#define UNICODE
#endif
#ifndef _UNICODE
#define _UNICODE
#endif

#include <windows.h>
#include <windowsx.h>
#include <commctrl.h>
#include <dwmapi.h>
#include <gdiplus.h>
#include <winsock2.h>
#include <ws2bth.h>
#include <bthsdpdef.h>
#include <bluetoothapis.h>
#include <shellapi.h>
#include <shlobj.h>
#include <commdlg.h>
#include <stdio.h>
#include <stdlib.h>
#include <string>
#include <vector>
#include <thread>
#include <atomic>
#include <mutex>
#include <chrono>
#include <memory>
#include <ctime>
#include <algorithm>

#pragma comment(lib, "user32.lib")
#pragma comment(lib, "gdi32.lib")
#pragma comment(lib, "gdiplus.lib")
#pragma comment(lib, "dwmapi.lib")
#pragma comment(lib, "ws2_32.lib")
#pragma comment(lib, "shell32.lib")
#pragma comment(lib, "comctl32.lib")
#pragma comment(lib, "comdlg32.lib")
#pragma comment(lib, "bthprops.lib")
#pragma comment(lib, "ole32.lib")
#pragma comment(lib, "advapi32.lib")

#pragma comment(linker, "\"/manifestdependency:type='win32' name='Microsoft.Windows.Common-Controls' version='6.0.0.0' processorArchitecture='*' publicKeyToken='6595b64144ccf1df' language='*'\"")

#define APP_NAME L"rudietaPRINT"
#define APP_SUBTITLE L"Professional Thermal Print Suite • for rudietaPOS"
#define APP_VERSION L"2.0.0"
#define WM_TRAYICON (WM_USER + 101)
#define IDT_AUTOCONNECT 2001
#define IDT_PREVIEW_UPDATE 2002

enum TabIndex {
    TAB_DASHBOARD = 0,
    TAB_STUDIO,
    TAB_RECEIPT,
    TAB_SERVICES,
    TAB_HISTORY,
    TAB_SETTINGS,
    TAB_COUNT
};

enum LanguageCode {
    LANG_EN = 0,
    LANG_SQ,
    LANG_SR
};

enum ControlIDs {
    IDC_NAV_DASHBOARD = 100,
    IDC_NAV_STUDIO,
    IDC_NAV_RECEIPT,
    IDC_NAV_SERVICES,
    IDC_NAV_HISTORY,
    IDC_NAV_SETTINGS,
    
    // Header & Global
    IDC_HEADER_THEME_BTN = 200,
    IDC_HEADER_LANG_COMBO,
    
    // Dashboard Controls
    IDC_DASH_DEV_LIST = 300,
    IDC_DASH_SCAN_BTN,
    IDC_DASH_CONNECT_BTN,
    IDC_DASH_AUTOCONN_CHK,
    IDC_DASH_FEED_BTN,
    IDC_DASH_RETRACT_BTN,
    IDC_DASH_STATUS_CARD,
    
    // Studio Controls
    IDC_STUDIO_FILE_EDIT = 400,
    IDC_STUDIO_BROWSE_BTN,
    IDC_STUDIO_METHOD_COMBO,
    IDC_STUDIO_CONTRAST_COMBO,
    IDC_STUDIO_DITHER_COMBO,
    IDC_STUDIO_DARKNESS_SLIDER,
    IDC_STUDIO_PRINT_BTN,
    IDC_STUDIO_ZOOM_COMBO,
    IDC_STUDIO_ROTATE_CHK,
    IDC_STUDIO_INVERT_CHK,
    
    // Receipt Designer Controls
    IDC_REC_STORE_NAME = 500,
    IDC_REC_SUBTITLE,
    IDC_REC_ITEMS_TEXT,
    IDC_REC_TOTAL,
    IDC_REC_FOOTER,
    IDC_REC_BARCODE_CHK,
    IDC_REC_PREVIEW_BTN,
    IDC_REC_PRINT_BTN,
    
    // Services Controls
    IDC_SVC_INSTALL_RECOMMENDED = 600,
    IDC_SVC_INSTALL_ALL,
    IDC_SVC_REMOVE_ALL,
    IDC_SVC_BTN_BASE = 610, // 610 to 615 for Install, 620 to 625 for Remove, 630 to 635 for Test
    
    // History Controls
    IDC_HIST_LIST = 700,
    IDC_HIST_REPRINT_KOPJE_BTN,
    IDC_HIST_REPRINT_NORMAL_BTN,
    IDC_HIST_CLEAR_BTN,
    
    // Settings Controls
    IDC_SET_ROLL_LIMIT_EDIT = 800,
    IDC_SET_ROLL_RESET_BTN,
    IDC_SET_START_ON_BOOT_CHK,
    IDC_SET_WIZARD_BTN,
    IDC_SET_LICENSES_BTN,
    
    // Tray
    ID_TRAY_OPEN = 900,
    ID_TRAY_RESET_PAPER,
    ID_TRAY_EXIT
};

struct Strings {
    const wchar_t* tab_dashboard;
    const wchar_t* tab_studio;
    const wchar_t* tab_receipt;
    const wchar_t* tab_services;
    const wchar_t* tab_history;
    const wchar_t* tab_settings;
    
    const wchar_t* btn_scan;
    const wchar_t* btn_connect;
    const wchar_t* btn_disconnect;
    const wchar_t* btn_print_now;
    const wchar_t* btn_feed_paper;
    const wchar_t* btn_retract_paper;
    const wchar_t* btn_browse;
    const wchar_t* btn_reset_roll;
    const wchar_t* btn_install_service;
    const wchar_t* btn_remove_service;
    const wchar_t* btn_test_print;
    const wchar_t* btn_reprint_kopje;
    const wchar_t* btn_reprint_normal;
    const wchar_t* btn_clear_history;
    
    const wchar_t* lbl_printer_status;
    const wchar_t* lbl_auto_reconnect;
    const wchar_t* lbl_paper_roll;
    const wchar_t* lbl_print_method;
    const wchar_t* lbl_contrast;
    const wchar_t* lbl_dithering;
    const wchar_t* lbl_darkness;
    const wchar_t* lbl_live_preview;
    const wchar_t* lbl_rotate_90;
    const wchar_t* lbl_invert_colors;
    
    const wchar_t* rec_store_name;
    const wchar_t* rec_subtitle;
    const wchar_t* rec_items;
    const wchar_t* rec_total;
    const wchar_t* rec_footer;
    const wchar_t* rec_barcode;
    const wchar_t* rec_preview_btn;
    const wchar_t* rec_print_btn;
    
    const wchar_t* status_idle;
    const wchar_t* status_connected;
    const wchar_t* status_disconnected;
    const wchar_t* status_scanning;
    const wchar_t* status_connecting;
    const wchar_t* status_printing;
    
    const wchar_t* notify_rejected_title;
    const wchar_t* notify_rejected_msg;
    const wchar_t* notify_paper_refill;
    const wchar_t* kopje_watermark;
};

static const Strings STRINGS_EN = {
    L"Dashboard", L"Print Studio", L"Receipt Designer", L"Print Services", L"History & KOPJE", L"Settings & Paper",
    L"🔍 Scan Devices", L"Connect", L"Disconnect", L"🖨️ PRINT NOW", L"⬇ Feed Paper", L"⬆ Retract Paper",
    L"Browse...", L"🔄 Roll Refilled (Reset)", L"Install to Windows", L"Remove", L"Test Print",
    L"🖨️ Reprint as KOPJE", L"Reprint Original", L"Clear History",
    L"Printer Status:", L"Auto-reconnect every 30s", L"Paper Meter:", L"Method:", L"Contrast:", L"Dithering:",
    L"Darkness:", L"Live Thermal Preview (384 dots / 58mm):", L"Rotate 90°", L"Invert Colors",
    L"Business / Store Name:", L"Tax ID / Address / Subtitle:", L"Invoice Items / Notes:", L"Total Amount:",
    L"Footer Note:", L"Include Barcode", L"👁️ Generate Preview", L"🧾 Print Receipt",
    L"Ready", L"Connected to printer", L"Disconnected", L"Scanning Bluetooth...", L"Connecting...", L"Printing job...",
    L"Print Rejected!", L"Thermal printer is not connected. Connect printer first.",
    L"Paper roll is almost empty (%.1fm used)! Please refill.",
    L"*** KOPJE / COPY / KOPIJA ***"
};

static const Strings STRINGS_SQ = {
    L"Paneli Kryesor", L"Studio e Printimit", L"Dizajni i Faturave", L"Shërbimet Windows", L"Historiku & KOPJE", L"Cilësimet & Letra",
    L"🔍 Kërko Pajisjet", L"Lidhu", L"Shkëputu", L"🖨️ PRINTO TANI", L"⬇ Nxirr Letër", L"⬆ Kthe Letër",
    L"Zgjidh...", L"🔄 Vendosa Letër të Re", L"Instalo në Windows", L"Hiq", L"Printim Prove",
    L"🖨️ Ri-printo KOPJE", L"Ri-printo Origjinal", L"Pastro Historikun",
    L"Statusi i Printerit:", L"Rilidhje automatike çdo 30s", L"Matësi i Letrës:", L"Metoda:", L"Kontrasti:", L"Hijezimi:",
    L"Errësira:", L"Pamja Paraprake Termale Live (384 pika / 58mm):", L"Rrotullo 90°", L"Inverto Ngjyrat",
    L"Emri i Biznesit / Dyqanit:", L"NIPT / Adresa / Nëntitulli:", L"Artikujt e Faturës / Shenime:", L"Shuma Totale:",
    L"Shënimi në Fund:", L"Shto Barkod", L"👁️ Gjenero Pamjen", L"🧾 Printo Faturën",
    L"Gati", L"I lidhur me printerin", L"I shkëputur", L"Duke kërkuar Bluetooth...", L"Duke u lidhur...", L"Duke printuar...",
    L"Printimi u Refuzua!", L"Printeri termal nuk është i lidhur. Lidhni printerin fillimisht.",
    L"Roloja e letrës po mbaron (%.1fm të përdorura)! Ju lutem vendosni letër.",
    L"*** KOPJE / COPY / KOPIJA ***"
};

static const Strings STRINGS_SR = {
    L"Kontrolna Tabla", L"Studio Štampe", L"Dizajn Računa", L"Windows Servisi", L"Istorija & KOPJE", L"Podešavanja & Papir",
    L"🔍 Skeniraj Uređaje", L"Poveži se", L"Prekini vezu", L"🖨️ ŠTAMPAJ ODMAH", L"⬇ Izbaci Papir", L"⬆ Uvuci Papir",
    L"Izaberi...", L"🔄 Novi Papir (Reset)", L"Instaliraj u Windows", L"Ukloni", L"Test Štampa",
    L"🖨️ Ponovi kao KOPIJA", L"Ponovi Original", L"Očisti Istoriju",
    L"Status Štampača:", L"Automatsko povezivanje na 30s", L"Merač Papira:", L"Metod:", L"Kontrast:", L"Nijansiranje:",
    L"Zatamnjenje:", L"Termalni Prikaz Uživo (384 tačke / 58mm):", L"Rotiraj 90°", L"Invertuj Boje",
    L"Naziv Firme / Prodavnice:", L"PIB / Adresa / Podnaslov:", L"Stavke Računa / Tekst:", L"Ukupan Iznos:",
    L"Tekst na Dnu:", L"Dodaj Barkod", L"👁️ Prikaži Račun", L"🧾 Štampaj Račun",
    L"Spremno", L"Povezan sa štampačem", L"Prekinuto", L"Skeniranje Bluetooth...", L"Povezivanje...", L"Štampanje...",
    L"Štampa Odbijena!", L"Termalni štampač nije povezan. Prvo povežite štampač.",
    L"Rolna papira je skoro prazna (%.1fm iskorišćeno)!",
    L"*** KOPJE / COPY / KOPIJA ***"
};

struct PrintServiceConfig {
    const wchar_t* id;
    const wchar_t* name;
    int port;
    const wchar_t* method;
    const wchar_t* image_mode;
    int darkness;
    const wchar_t* contrast;
    const wchar_t* description;
};

static const PrintServiceConfig SERVICES_LIST[6] = {
    { L"receipt_fast", L"rudietaPRINT - Fatura e Shpejte (Receipt FAST)", 9100, L"graphical", L"threshold", 3, L"default", L"Fast receipt printing with threshold raster" },
    { L"receipt_quality", L"rudietaPRINT - Fatura me Kualitet (Receipt QUALITY)", 9101, L"graphical", L"atkinson", 5, L"high", L"High contrast deep black receipt with sharp barcodes" },
    { L"receipt_fast_quality", L"rudietaPRINT - Fatura Shpejte + Kualitet (FAST+QUALITY)", 9102, L"graphical", L"bayer_8", 4, L"high", L"Balanced high-speed & high-quality printing" },
    { L"photo", L"rudietaPRINT - Foto (Photo)", 9103, L"graphical", L"floyd_steinberg", 4, L"default", L"Smooth photo dithering with natural tonal gradients" },
    { L"doc_graphical", L"rudietaPRINT - Dokument Grafik (PDF / Logo)", 9104, L"graphical", L"atkinson", 5, L"high", L"High-resolution document and logo printing" },
    { L"doc_ascii", L"rudietaPRINT - Dokument ASCII (Vetem Tekst)", 9105, L"ascii", L"none", 3, L"default", L"Direct hardware ASCII text stream" }
};

struct BluetoothDeviceInfo {
    std::wstring name;
    BTH_ADDR address;
    std::wstring addressStr;
    bool isConnected;
};

struct HistoryRecord {
    std::wstring title;
    std::wstring filePath;
    std::wstring timeStr;
    bool isCopy;
    int heightDots;
};

// -------------------------------------------------------------
// Global Application State
// -------------------------------------------------------------
static HWND g_hMainWnd = NULL;
static TabIndex g_activeTab = TAB_DASHBOARD;
static LanguageCode g_currentLang = LANG_SQ; // Default to Albanian as requested by user
static bool g_bDarkMode = true;
static bool g_bAutoConnect = true;

// Printing parameters
static std::wstring g_selectedFilePath = L"";
static std::wstring g_method = L"graphical";
static std::wstring g_contrast = L"default";
static std::wstring g_dither = L"atkinson";
static int g_darkness = 5;
static bool g_bRotate90 = false;
static bool g_bInvert = false;
static float g_zoomLevel = 1.0f;

// Paper Meter
static float g_paperUsedM = 0.0f;
static float g_paperLimitM = 4.5f;

// Bluetooth State
static std::vector<BluetoothDeviceInfo> g_discoveredPrinters;
static std::atomic<bool> g_bConnected(false);
static SOCKET g_printerSocket = INVALID_SOCKET;
static std::wstring g_connectedDeviceName = L"";
static BTH_ADDR g_connectedDeviceAddr = 0;
static std::mutex g_printerMutex;

// Saved Bluetooth Device State for instant connection
static std::wstring g_savedDeviceAddressStr = L"";
static std::wstring g_savedDeviceName = L"SC05-3AEC";
static BTH_ADDR g_savedDeviceAddr = 0;

// History & Server
static std::vector<HistoryRecord> g_printHistory;
static std::atomic<bool> g_bServerRunning(true);
static NOTIFYICONDATAW g_nid = { 0 };

// Live Preview Bitmap Data (in memory)
static std::mutex g_previewMutex;
static Gdiplus::Bitmap* g_pPreviewBitmap = NULL;
static int g_previewWidth = 384;
static int g_previewHeight = 200;

// UI Brushes and Fonts
static HBRUSH g_hBgBrush = NULL;
static HBRUSH g_hSidebarBrush = NULL;
static HBRUSH g_hCardBrush = NULL;
static HBRUSH g_hInputBrush = NULL;
static HFONT g_hFontNormal = NULL;
static HFONT g_hFontBold = NULL;
static HFONT g_hFontTitle = NULL;
static HFONT g_hFontMonospace = NULL;

const Strings* GetCurrentStrings() {
    switch (g_currentLang) {
        case LANG_SQ: return &STRINGS_SQ;
        case LANG_SR: return &STRINGS_SR;
        default: return &STRINGS_EN;
    }
}

BTH_ADDR ParseBthAddress(const std::wstring& str) {
    unsigned int b[6] = { 0 };
    if (swscanf_s(str.c_str(), L"%02x:%02x:%02x:%02x:%02x:%02x", &b[0], &b[1], &b[2], &b[3], &b[4], &b[5]) == 6 ||
        swscanf_s(str.c_str(), L"%02X:%02X:%02X:%02X:%02X:%02X", &b[0], &b[1], &b[2], &b[3], &b[4], &b[5]) == 6 ||
        swscanf_s(str.c_str(), L"%02x-%02x-%02x-%02x-%02x-%02x", &b[0], &b[1], &b[2], &b[3], &b[4], &b[5]) == 6 ||
        swscanf_s(str.c_str(), L"%02X-%02X-%02X-%02X-%02X-%02X", &b[0], &b[1], &b[2], &b[3], &b[4], &b[5]) == 6) {
        BTH_ADDR addr = 0;
        for (int i = 0; i < 6; i++) {
            addr = (addr << 8) | (b[i] & 0xFF);
        }
        return addr;
    }
    return 0;
}

std::wstring ResolveSettingsPath() {
    wchar_t path[MAX_PATH];
    // 1. %LOCALAPPDATA%\rudietaPRINT\settings.ini
    if (SUCCEEDED(SHGetFolderPathW(NULL, CSIDL_LOCAL_APPDATA, NULL, 0, path))) {
        std::wstring p1 = std::wstring(path) + L"\\rudietaPRINT\\settings.ini";
        if (GetFileAttributesW(p1.c_str()) != INVALID_FILE_ATTRIBUTES) return p1;
        // 2. %LOCALAPPDATA%\TiMini-Print\settings.ini (user's existing config with EC:3A:BF:6A:E6:44!)
        std::wstring p2 = std::wstring(path) + L"\\TiMini-Print\\settings.ini";
        if (GetFileAttributesW(p2.c_str()) != INVALID_FILE_ATTRIBUTES) return p2;
    }
    // 3. %APPDATA%\rudietaPRINT\settings_full.ini
    if (SUCCEEDED(SHGetFolderPathW(NULL, CSIDL_APPDATA, NULL, 0, path))) {
        std::wstring p3 = std::wstring(path) + L"\\rudietaPRINT\\settings_full.ini";
        if (GetFileAttributesW(p3.c_str()) != INVALID_FILE_ATTRIBUTES) return p3;
        std::wstring p4 = std::wstring(path) + L"\\rudietaPRINT\\settings.ini";
        if (GetFileAttributesW(p4.c_str()) != INVALID_FILE_ATTRIBUTES) return p4;
    }
    // Default to %LOCALAPPDATA%\rudietaPRINT\settings.ini
    if (SUCCEEDED(SHGetFolderPathW(NULL, CSIDL_LOCAL_APPDATA, NULL, 0, path))) {
        std::wstring dir = std::wstring(path) + L"\\rudietaPRINT";
        CreateDirectoryW(dir.c_str(), NULL);
        return dir + L"\\settings.ini";
    }
    return L"settings.ini";
}

void LoadSettings() {
    std::wstring ini = ResolveSettingsPath();
    g_currentLang = (LanguageCode)GetPrivateProfileIntW(L"Interface", L"language", LANG_SQ, ini.c_str());
    g_bDarkMode = GetPrivateProfileIntW(L"Interface", L"dark_mode", 1, ini.c_str()) != 0;
    g_bAutoConnect = GetPrivateProfileIntW(L"Bluetooth", L"auto_connect", 1, ini.c_str()) != 0;
    g_darkness = GetPrivateProfileIntW(L"Printing", L"darkness", 5, ini.c_str());
    
    wchar_t devBuf[128] = { 0 };
    GetPrivateProfileStringW(L"Bluetooth", L"device", L"", devBuf, 128, ini.c_str());
    g_savedDeviceAddressStr = devBuf;
    if (!g_savedDeviceAddressStr.empty()) {
        g_savedDeviceAddr = ParseBthAddress(g_savedDeviceAddressStr);
    }

    wchar_t nameBuf[128] = { 0 };
    GetPrivateProfileStringW(L"Bluetooth", L"name", L"SC05-3AEC", nameBuf, 128, ini.c_str());
    g_savedDeviceName = nameBuf;
    if (g_savedDeviceName.empty()) g_savedDeviceName = L"SC05-3AEC";

    wchar_t buf[64];
    GetPrivateProfileStringW(L"PaperMeter", L"used_m", L"0.0", buf, 64, ini.c_str());
    g_paperUsedM = (float)_wtof(buf);
    GetPrivateProfileStringW(L"PaperMeter", L"limit_m", L"4.5", buf, 64, ini.c_str());
    g_paperLimitM = (float)_wtof(buf);

    if (g_savedDeviceAddr != 0) {
        BluetoothDeviceInfo dev;
        dev.name = g_savedDeviceName;
        dev.address = g_savedDeviceAddr;
        dev.addressStr = g_savedDeviceAddressStr;
        dev.isConnected = false;
        g_discoveredPrinters.push_back(dev);
    }
}

void SaveSettings() {
    std::wstring ini = ResolveSettingsPath();
    WritePrivateProfileStringW(L"Interface", L"language", std::to_wstring(g_currentLang).c_str(), ini.c_str());
    WritePrivateProfileStringW(L"Interface", L"dark_mode", g_bDarkMode ? L"1" : L"0", ini.c_str());
    WritePrivateProfileStringW(L"Bluetooth", L"auto_connect", g_bAutoConnect ? L"1" : L"0", ini.c_str());
    if (!g_savedDeviceAddressStr.empty()) {
        WritePrivateProfileStringW(L"Bluetooth", L"device", g_savedDeviceAddressStr.c_str(), ini.c_str());
    }
    if (!g_savedDeviceName.empty()) {
        WritePrivateProfileStringW(L"Bluetooth", L"name", g_savedDeviceName.c_str(), ini.c_str());
    }
    WritePrivateProfileStringW(L"Printing", L"darkness", std::to_wstring(g_darkness).c_str(), ini.c_str());
    
    wchar_t buf[64];
    swprintf_s(buf, L"%.2f", g_paperUsedM);
    WritePrivateProfileStringW(L"PaperMeter", L"used_m", buf, ini.c_str());
    swprintf_s(buf, L"%.1f", g_paperLimitM);
    WritePrivateProfileStringW(L"PaperMeter", L"limit_m", buf, ini.c_str());
}

void ShowNotification(const wchar_t* title, const wchar_t* message, DWORD infoFlags = NIIF_INFO) {
    if (g_nid.cbSize == 0) return;
    wcsncpy_s(g_nid.szInfoTitle, title, 63);
    wcsncpy_s(g_nid.szInfo, message, 255);
    g_nid.dwInfoFlags = infoFlags;
    g_nid.uFlags |= NIF_INFO;
    Shell_NotifyIconW(NIM_MODIFY, &g_nid);
}

std::wstring FormatBthAddress(BTH_ADDR address) {
    wchar_t buffer[32];
    swprintf_s(buffer, L"%02X:%02X:%02X:%02X:%02X:%02X",
        (unsigned int)((address >> 40) & 0xFF),
        (unsigned int)((address >> 32) & 0xFF),
        (unsigned int)((address >> 24) & 0xFF),
        (unsigned int)((address >> 16) & 0xFF),
        (unsigned int)((address >> 8) & 0xFF),
        (unsigned int)(address & 0xFF));
    return std::wstring(buffer);
}

// -------------------------------------------------------------
// Bluetooth Engine
// -------------------------------------------------------------
void ScanBluetoothPrinters(bool issueInquiry = false) {
    std::vector<BluetoothDeviceInfo> devices;

    // Preserve saved device as first item
    if (g_savedDeviceAddr != 0) {
        BluetoothDeviceInfo dev;
        dev.name = g_savedDeviceName;
        dev.address = g_savedDeviceAddr;
        dev.addressStr = g_savedDeviceAddressStr;
        dev.isConnected = g_bConnected.load();
        devices.push_back(dev);
    }

    BLUETOOTH_DEVICE_SEARCH_PARAMS searchParams = { sizeof(BLUETOOTH_DEVICE_SEARCH_PARAMS) };
    searchParams.fReturnAuthenticated = TRUE;
    searchParams.fReturnRemembered = TRUE;
    searchParams.fReturnUnknown = issueInquiry ? TRUE : FALSE;
    searchParams.fReturnConnected = TRUE;
    searchParams.fIssueInquiry = issueInquiry ? TRUE : FALSE;
    searchParams.cTimeoutMultiplier = 2;

    BLUETOOTH_DEVICE_INFO devInfo = { sizeof(BLUETOOTH_DEVICE_INFO) };
    HBLUETOOTH_DEVICE_FIND hFind = BluetoothFindFirstDevice(&searchParams, &devInfo);
    if (hFind != NULL) {
        do {
            BTH_ADDR addr = devInfo.Address.ullLong;
            bool exists = false;
            for (const auto& d : devices) {
                if (d.address == addr) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                BluetoothDeviceInfo item;
                item.name = devInfo.szName;
                item.address = addr;
                item.addressStr = FormatBthAddress(addr);
                item.isConnected = (devInfo.fConnected != FALSE);
                devices.push_back(item);
            }
        } while (BluetoothFindNextDevice(hFind, &devInfo));
        BluetoothFindDeviceClose(hFind);
    }

    g_discoveredPrinters = devices;
}

bool ConnectPrinterByAddress(BTH_ADDR address, const std::wstring& name) {
    if (address == 0) return false;

    std::lock_guard<std::mutex> lock(g_printerMutex);
    if (g_printerSocket != INVALID_SOCKET) {
        closesocket(g_printerSocket);
        g_printerSocket = INVALID_SOCKET;
    }

    SOCKET s = socket(AF_BTH, SOCK_STREAM, BTHPROTO_RFCOMM);
    if (s == INVALID_SOCKET) return false;

    // 2500ms socket timeouts so UI never hangs
    DWORD timeout = 2500;
    setsockopt(s, SOL_SOCKET, SO_RCVTIMEO, (const char*)&timeout, sizeof(timeout));
    setsockopt(s, SOL_SOCKET, SO_SNDTIMEO, (const char*)&timeout, sizeof(timeout));

    // Connect directly to RFCOMM Channel 1 with GUID_NULL first!
    // Connects in under 200 milliseconds without SDP timeout delay!
    SOCKADDR_BTH sa = { 0 };
    sa.addressFamily = AF_BTH;
    sa.btAddr = address;
    sa.port = 1;

    int res = connect(s, (SOCKADDR*)&sa, sizeof(sa));
    if (res == SOCKET_ERROR) {
        // Fallback: SDP SerialPortService if channel 1 was refused
        static const GUID GUID_SerialPortService = { 0x00001101, 0x0000, 0x1000, { 0x80, 0x00, 0x00, 0x80, 0x5F, 0x9B, 0x34, 0xFB } };
        sa.serviceClassId = GUID_SerialPortService;
        sa.port = 0;
        res = connect(s, (SOCKADDR*)&sa, sizeof(sa));
        if (res == SOCKET_ERROR) {
            closesocket(s);
            return false;
        }
    }

    g_printerSocket = s;
    g_bConnected = true;
    g_connectedDeviceAddr = address;
    g_connectedDeviceName = name;
    g_savedDeviceAddr = address;
    g_savedDeviceName = name;
    g_savedDeviceAddressStr = FormatBthAddress(address);
    SaveSettings();

    const char initCmd[] = "\x1B\x40";
    send(s, initCmd, 2, 0);
    return true;
}

void DisconnectPrinter() {
    std::lock_guard<std::mutex> lock(g_printerMutex);
    if (g_printerSocket != INVALID_SOCKET) {
        closesocket(g_printerSocket);
        g_printerSocket = INVALID_SOCKET;
    }
    g_bConnected = false;
    g_connectedDeviceName = L"";
}

bool SendPrinterBytes(const unsigned char* data, size_t length) {
    std::lock_guard<std::mutex> lock(g_printerMutex);
    if (!g_bConnected || g_printerSocket == INVALID_SOCKET) return false;
    
    size_t totalSent = 0;
    while (totalSent < length) {
        int sent = send(g_printerSocket, (const char*)(data + totalSent), (int)(length - totalSent), 0);
        if (sent <= 0) {
            g_bConnected = false;
            closesocket(g_printerSocket);
            g_printerSocket = INVALID_SOCKET;
            return false;
        }
        totalSent += sent;
    }
    return true;
}

void FeedPaper() {
    const unsigned char feedCmd[] = "\x1B\x64\x04";
    SendPrinterBytes(feedCmd, sizeof(feedCmd) - 1);
}

void RetractPaper() {
    const unsigned char revCmd[] = "\x1B\x6A\x60\xA0\x00\x00\x00";
    SendPrinterBytes(revCmd, sizeof(revCmd) - 1);
}

// -------------------------------------------------------------
// Dithering & Live Raster Simulation Engine
// -------------------------------------------------------------
void DitherAtkinson(std::vector<int>& gray, int width, int height, std::vector<unsigned char>& outBits) {
    outBits.assign((width / 8) * height, 0);
    for (int y = 0; y < height; y++) {
        for (int x = 0; x < width; x++) {
            int idx = y * width + x;
            int oldVal = gray[idx];
            int newVal = (oldVal < 128) ? 0 : 255;
            int err = (oldVal - newVal) >> 3;

            if (newVal == 0) {
                outBits[(y * (width / 8)) + (x / 8)] |= (1 << (7 - (x % 8)));
            }

            if (x + 1 < width) gray[idx + 1] += err;
            if (x + 2 < width) gray[idx + 2] += err;
            if (y + 1 < height) {
                if (x - 1 >= 0) gray[(y + 1) * width + (x - 1)] += err;
                gray[(y + 1) * width + x] += err;
                if (x + 1 < width) gray[(y + 1) * width + (x + 1)] += err;
            }
            if (y + 2 < height) {
                gray[(y + 2) * width + x] += err;
            }
        }
    }
}

void DitherFloydSteinberg(std::vector<int>& gray, int width, int height, std::vector<unsigned char>& outBits) {
    outBits.assign((width / 8) * height, 0);
    for (int y = 0; y < height; y++) {
        for (int x = 0; x < width; x++) {
            int idx = y * width + x;
            int oldVal = gray[idx];
            int newVal = (oldVal < 128) ? 0 : 255;
            int err = oldVal - newVal;

            if (newVal == 0) {
                outBits[(y * (width / 8)) + (x / 8)] |= (1 << (7 - (x % 8)));
            }

            if (x + 1 < width) gray[idx + 1] += (err * 7) / 16;
            if (y + 1 < height) {
                if (x - 1 >= 0) gray[(y + 1) * width + (x - 1)] += (err * 3) / 16;
                gray[(y + 1) * width + x] += (err * 5) / 16;
                if (x + 1 < width) gray[(y + 1) * width + (x + 1)] += (err * 1) / 16;
            }
        }
    }
}

void DitherBayer(const std::vector<int>& gray, int width, int height, std::vector<unsigned char>& outBits) {
    static const int bayer8[8][8] = {
        {  0, 32,  8, 40,  2, 34, 10, 42 },
        { 48, 16, 56, 24, 50, 18, 58, 26 },
        { 12, 44,  4, 36, 14, 46,  6, 38 },
        { 60, 28, 52, 20, 62, 30, 54, 22 },
        {  3, 35, 11, 43,  1, 33,  9, 41 },
        { 51, 19, 59, 27, 49, 17, 57, 25 },
        { 15, 47,  7, 39, 13, 45,  5, 37 },
        { 63, 31, 55, 23, 61, 29, 53, 21 }
    };
    outBits.assign((width / 8) * height, 0);
    for (int y = 0; y < height; y++) {
        for (int x = 0; x < width; x++) {
            int threshold = (bayer8[y % 8][x % 8] * 255) / 64;
            int val = gray[y * width + x];
            if (val < threshold) {
                outBits[(y * (width / 8)) + (x / 8)] |= (1 << (7 - (x % 8)));
            }
        }
    }
}

void DitherThreshold(const std::vector<int>& gray, int width, int height, int threshold, std::vector<unsigned char>& outBits) {
    outBits.assign((width / 8) * height, 0);
    for (int y = 0; y < height; y++) {
        for (int x = 0; x < width; x++) {
            int val = gray[y * width + x];
            if (val < threshold) {
                outBits[(y * (width / 8)) + (x / 8)] |= (1 << (7 - (x % 8)));
            }
        }
    }
}

// Convert monochrome bits into a visible GDI+ bitmap for the Live Thermal Preview
void UpdateLivePreviewBitmap(const std::vector<unsigned char>& monoBits, int width, int height) {
    std::lock_guard<std::mutex> lock(g_previewMutex);
    if (g_pPreviewBitmap) {
        delete g_pPreviewBitmap;
        g_pPreviewBitmap = NULL;
    }

    g_previewWidth = width;
    g_previewHeight = height;
    g_pPreviewBitmap = new Gdiplus::Bitmap(width, height, PixelFormat32bppARGB);

    Gdiplus::BitmapData bmpData;
    Gdiplus::Rect rect(0, 0, width, height);
    if (g_pPreviewBitmap->LockBits(&rect, Gdiplus::ImageLockModeWrite, PixelFormat32bppARGB, &bmpData) == Gdiplus::Ok) {
        unsigned char* pixels = (unsigned char*)bmpData.Scan0;
        int stride = bmpData.Stride;
        int xBytes = width / 8;

        for (int y = 0; y < height; y++) {
            unsigned char* row = pixels + y * stride;
            for (int x = 0; x < width; x++) {
                int byteIdx = y * xBytes + (x / 8);
                bool isDot = (byteIdx < (int)monoBits.size()) && ((monoBits[byteIdx] & (1 << (7 - (x % 8)))) != 0);

                // Thermal dot color: crisp black dot on thermal white paper
                unsigned char c = isDot ? 18 : 255;
                row[x * 4 + 0] = c;       // B
                row[x * 4 + 1] = c;       // G
                row[x * 4 + 2] = c;       // R
                row[x * 4 + 3] = 255;     // A
            }
        }
        g_pPreviewBitmap->UnlockBits(&bmpData);
    }
}

// Full rasterizer for any image file, with optional watermark (KOPJE)
std::vector<unsigned char> RasterizeImageFileAdvanced(
    const std::wstring& filePath,
    const std::wstring& ditherMode,
    int darkness,
    bool rotate90,
    bool invertColors,
    bool stampKopje = false,
    bool updateLivePreview = true)
{
    std::vector<unsigned char> rasterPayload;
    Gdiplus::Bitmap* bmp = Gdiplus::Bitmap::FromFile(filePath.c_str());
    if (!bmp || bmp->GetLastStatus() != Gdiplus::Ok) {
        delete bmp;
        return rasterPayload;
    }

    if (rotate90) {
        bmp->RotateFlip(Gdiplus::Rotate90FlipNone);
    }

    int targetWidth = 384;
    int origWidth = bmp->GetWidth();
    int origHeight = bmp->GetHeight();
    if (origWidth <= 0 || origHeight <= 0) {
        delete bmp;
        return rasterPayload;
    }

    int targetHeight = (int)((double)origHeight * ((double)targetWidth / (double)origWidth));
    if (targetHeight <= 0) targetHeight = 1;

    int extraHeight = stampKopje ? 80 : 0;
    int finalHeight = targetHeight + extraHeight;

    Gdiplus::Bitmap resized(targetWidth, finalHeight, PixelFormat32bppARGB);
    {
        Gdiplus::Graphics g(&resized);
        g.Clear(Gdiplus::Color(255, 255, 255));
        g.SetInterpolationMode(Gdiplus::InterpolationModeHighQualityBicubic);

        int imgY = stampKopje ? 40 : 0;
        g.DrawImage(bmp, 0, imgY, targetWidth, targetHeight);

        if (stampKopje) {
            Gdiplus::FontFamily fontFamily(L"Segoe UI");
            Gdiplus::Font font(&fontFamily, 10, Gdiplus::FontStyleBold, Gdiplus::UnitPoint);
            Gdiplus::SolidBrush textBrush(Gdiplus::Color(255, 0, 0, 0));
            Gdiplus::StringFormat format;
            format.SetAlignment(Gdiplus::StringAlignmentCenter);
            format.SetLineAlignment(Gdiplus::StringAlignmentCenter);

            const wchar_t* watermark = L"*** KOPJE / COPY / KOPIJA ***";
            Gdiplus::RectF rectTop(0, 5, 384, 30);
            g.DrawString(watermark, -1, &font, rectTop, &format, &textBrush);

            Gdiplus::RectF rectBottom(0, (Gdiplus::REAL)(finalHeight - 35), 384, 30);
            g.DrawString(watermark, -1, &font, rectBottom, &format, &textBrush);
        }
    }
    delete bmp;

    std::vector<int> gray(targetWidth * finalHeight, 0);
    Gdiplus::BitmapData bmpData;
    Gdiplus::Rect rect(0, 0, targetWidth, finalHeight);
    if (resized.LockBits(&rect, Gdiplus::ImageLockModeRead, PixelFormat32bppARGB, &bmpData) == Gdiplus::Ok) {
        unsigned char* pixels = (unsigned char*)bmpData.Scan0;
        int stride = bmpData.Stride;
        float darkFactor = 1.0f - (float)(darkness - 3) * 0.12f;
        if (darkFactor < 0.35f) darkFactor = 0.35f;

        for (int y = 0; y < finalHeight; y++) {
            unsigned char* row = pixels + y * stride;
            for (int x = 0; x < targetWidth; x++) {
                unsigned char b = row[x * 4 + 0];
                unsigned char g_val = row[x * 4 + 1];
                unsigned char r = row[x * 4 + 2];
                int luma = (int)(0.299f * r + 0.587f * g_val + 0.114f * b);
                luma = (int)(luma * darkFactor);
                if (invertColors) luma = 255 - luma;
                if (luma < 0) luma = 0;
                if (luma > 255) luma = 255;
                gray[y * targetWidth + x] = luma;
            }
        }
        resized.UnlockBits(&bmpData);
    }

    std::vector<unsigned char> monoBits;
    if (ditherMode == L"threshold") {
        DitherThreshold(gray, targetWidth, finalHeight, 128, monoBits);
    } else if (ditherMode == L"floyd_steinberg") {
        DitherFloydSteinberg(gray, targetWidth, finalHeight, monoBits);
    } else if (ditherMode == L"bayer_8") {
        DitherBayer(gray, targetWidth, finalHeight, monoBits);
    } else {
        DitherAtkinson(gray, targetWidth, finalHeight, monoBits);
    }

    if (updateLivePreview) {
        UpdateLivePreviewBitmap(monoBits, targetWidth, finalHeight);
    }

    // Build standard ESC/POS raster payload (1D 76 30 00 xL xH yL yH data...)
    int xBytes = targetWidth / 8;
    rasterPayload.push_back(0x1D);
    rasterPayload.push_back(0x76);
    rasterPayload.push_back(0x30);
    rasterPayload.push_back(0x00);
    rasterPayload.push_back((unsigned char)(xBytes & 0xFF));
    rasterPayload.push_back((unsigned char)((xBytes >> 8) & 0xFF));
    rasterPayload.push_back((unsigned char)(finalHeight & 0xFF));
    rasterPayload.push_back((unsigned char)((finalHeight >> 8) & 0xFF));
    rasterPayload.insert(rasterPayload.end(), monoBits.begin(), monoBits.end());

    // Feed lines
    rasterPayload.push_back(0x1B);
    rasterPayload.push_back(0x64);
    rasterPayload.push_back(0x04);

    return rasterPayload;
}

// Rasterize receipt text & structure designed in Tab 3
std::vector<unsigned char> RasterizeReceiptDesigner(
    const std::wstring& storeName,
    const std::wstring& subtitle,
    const std::wstring& itemsText,
    const std::wstring& totalAmount,
    const std::wstring& footerNote,
    bool includeBarcode,
    bool stampKopje = false,
    bool updateLivePreview = true)
{
    int targetWidth = 384;
    // Estimate height
    int estimatedHeight = 240 + (int)itemsText.length() * 2 + (includeBarcode ? 80 : 0) + (stampKopje ? 80 : 0);
    if (estimatedHeight < 320) estimatedHeight = 320;

    Gdiplus::Bitmap bmp(targetWidth, estimatedHeight, PixelFormat32bppARGB);
    {
        Gdiplus::Graphics g(&bmp);
        g.Clear(Gdiplus::Color(255, 255, 255));
        g.SetTextRenderingHint(Gdiplus::TextRenderingHintAntiAliasGridFit);

        Gdiplus::FontFamily fontFamily(L"Segoe UI");
        Gdiplus::Font fontTitle(&fontFamily, 13, Gdiplus::FontStyleBold, Gdiplus::UnitPoint);
        Gdiplus::Font fontSub(&fontFamily, 8, Gdiplus::FontStyleRegular, Gdiplus::UnitPoint);
        Gdiplus::Font fontMono(&fontFamily, 9, Gdiplus::FontStyleRegular, Gdiplus::UnitPoint);
        Gdiplus::Font fontTotal(&fontFamily, 12, Gdiplus::FontStyleBold, Gdiplus::UnitPoint);
        Gdiplus::SolidBrush blackBrush(Gdiplus::Color(255, 0, 0, 0));

        Gdiplus::StringFormat fmtCenter;
        fmtCenter.SetAlignment(Gdiplus::StringAlignmentCenter);

        Gdiplus::StringFormat fmtLeft;
        fmtLeft.SetAlignment(Gdiplus::StringAlignmentNear);

        Gdiplus::Pen dashPen(Gdiplus::Color(255, 0, 0, 0), 1);
        dashPen.SetDashStyle(Gdiplus::DashStyleDash);

        int curY = 10;
        if (stampKopje) {
            Gdiplus::Font fontKopje(&fontFamily, 10, Gdiplus::FontStyleBold, Gdiplus::UnitPoint);
            Gdiplus::RectF rKopje(0, (Gdiplus::REAL)curY, 384, 25);
            g.DrawString(L"*** KOPJE / COPY / KOPIJA ***", -1, &fontKopje, rKopje, &fmtCenter, &blackBrush);
            curY += 30;
        }

        // Store Name
        Gdiplus::RectF rTitle(0, (Gdiplus::REAL)curY, 384, 25);
        g.DrawString(storeName.c_str(), -1, &fontTitle, rTitle, &fmtCenter, &blackBrush);
        curY += 28;

        // Subtitle
        if (!subtitle.empty()) {
            Gdiplus::RectF rSub(10, (Gdiplus::REAL)curY, 364, 30);
            g.DrawString(subtitle.c_str(), -1, &fontSub, rSub, &fmtCenter, &blackBrush);
            curY += 32;
        }

        // Divider
        g.DrawLine(&dashPen, 10, curY, 374, curY);
        curY += 8;

        // Items Text
        Gdiplus::RectF rItems(12, (Gdiplus::REAL)curY, 360, 200);
        g.DrawString(itemsText.c_str(), -1, &fontMono, rItems, &fmtLeft, &blackBrush);
        curY += 120; // Dynamic or fixed block

        // Divider
        g.DrawLine(&dashPen, 10, curY, 374, curY);
        curY += 8;

        // Total
        Gdiplus::RectF rTotal(12, (Gdiplus::REAL)curY, 360, 26);
        g.DrawString(totalAmount.c_str(), -1, &fontTotal, rTotal, &fmtCenter, &blackBrush);
        curY += 30;

        // Barcode simulation
        if (includeBarcode) {
            int barX = 40;
            int barY = curY + 6;
            for (int i = 0; i < 304; i += 4) {
                if ((i % 12 != 0) && (i % 16 != 8)) {
                    g.FillRectangle(&blackBrush, barX + i, barY, 2, 40);
                }
            }
            Gdiplus::RectF rBarCode(0, (Gdiplus::REAL)(barY + 44), 384, 18);
            g.DrawString(L"* RUDIETA-POS-98124 *", -1, &fontSub, rBarCode, &fmtCenter, &blackBrush);
            curY += 70;
        }

        // Footer Note
        if (!footerNote.empty()) {
            Gdiplus::RectF rFoot(10, (Gdiplus::REAL)curY, 364, 25);
            g.DrawString(footerNote.c_str(), -1, &fontSub, rFoot, &fmtCenter, &blackBrush);
            curY += 28;
        }

        if (stampKopje) {
            Gdiplus::Font fontKopje(&fontFamily, 10, Gdiplus::FontStyleBold, Gdiplus::UnitPoint);
            Gdiplus::RectF rKopje2(0, (Gdiplus::REAL)curY, 384, 25);
            g.DrawString(L"*** KOPJE / COPY / KOPIJA ***", -1, &fontKopje, rKopje2, &fmtCenter, &blackBrush);
            curY += 30;
        }
    }

    // Convert bmp to temporary file to rasterize
    wchar_t tempPath[MAX_PATH];
    wchar_t tempFile[MAX_PATH];
    GetTempPathW(MAX_PATH, tempPath);
    GetTempFileNameW(tempPath, L"rec", 0, tempFile);

    CLSID pngClsid;
    CLSIDFromString(L"{557CF406-1A04-11D3-9A73-0000F81EF32E}", &pngClsid);
    bmp.Save(tempFile, &pngClsid, NULL);

    auto raster = RasterizeImageFileAdvanced(tempFile, L"atkinson", g_darkness, false, false, false, updateLivePreview);
    DeleteFileW(tempFile);
    return raster;
}

// -------------------------------------------------------------
// Multi-Service TCP Print Spooler (Ports 9100-9105)
// -------------------------------------------------------------
void ServiceClientWorker(SOCKET clientSocket, const PrintServiceConfig& svc) {
    if (!g_bConnected) {
        closesocket(clientSocket);
        const Strings* s = GetCurrentStrings();
        ShowNotification(s->notify_rejected_title, s->notify_rejected_msg, NIIF_WARNING);
        return;
    }

    std::vector<unsigned char> buffer;
    char chunk[4096];
    int bytesRead = 0;
    while ((bytesRead = recv(clientSocket, chunk, sizeof(chunk), 0)) > 0) {
        buffer.insert(buffer.end(), chunk, chunk + bytesRead);
    }
    closesocket(clientSocket);

    if (buffer.empty()) return;

    if (wcscmp(svc.method, L"ascii") == 0) {
        SendPrinterBytes(buffer.data(), buffer.size());
    } else {
        wchar_t tempPath[MAX_PATH];
        wchar_t tempFile[MAX_PATH];
        GetTempPathW(MAX_PATH, tempPath);
        GetTempFileNameW(tempPath, L"rud", 0, tempFile);

        FILE* f = NULL;
        if (_wfopen_s(&f, tempFile, L"wb") == 0 && f) {
            fwrite(buffer.data(), 1, buffer.size(), f);
            fclose(f);

            auto raster = RasterizeImageFileAdvanced(tempFile, svc.image_mode, svc.darkness, false, false, false, true);
            if (!raster.empty()) {
                SendPrinterBytes(raster.data(), raster.size());
            }
            DeleteFileW(tempFile);
        }
    }

    g_paperUsedM += 0.12f;
    SaveSettings();

    // Add to history
    HistoryRecord rec;
    rec.title = std::wstring(svc.name);
    rec.filePath = L"Windows Spooler Job";
    wchar_t timeBuf[64];
    time_t now = time(NULL);
    struct tm t;
    localtime_s(&t, &now);
    wcsftime(timeBuf, 64, L"%H:%M:%S", &t);
    rec.timeStr = timeBuf;
    rec.isCopy = false;
    rec.heightDots = 400;
    g_printHistory.push_back(rec);

    if (g_hMainWnd) {
        PostMessageW(g_hMainWnd, WM_USER + 201, 0, 0);
    }

    if (g_paperUsedM >= g_paperLimitM) {
        const Strings* s = GetCurrentStrings();
        wchar_t refillMsg[256];
        swprintf_s(refillMsg, s->notify_paper_refill, g_paperUsedM);
        ShowNotification(APP_NAME, refillMsg, NIIF_WARNING);
    }
}

void ServiceListenerThread(int portIndex) {
    const PrintServiceConfig& svc = SERVICES_LIST[portIndex];
    SOCKET listenSocket = socket(AF_INET, SOCK_STREAM, IPPROTO_TCP);
    if (listenSocket == INVALID_SOCKET) return;

    sockaddr_in serverAddr = { 0 };
    serverAddr.sin_family = AF_INET;
    serverAddr.sin_addr.s_addr = htonl(INADDR_LOOPBACK);
    serverAddr.sin_port = htons((u_short)svc.port);

    int opt = 1;
    setsockopt(listenSocket, SOL_SOCKET, SO_REUSEADDR, (const char*)&opt, sizeof(opt));

    if (bind(listenSocket, (sockaddr*)&serverAddr, sizeof(serverAddr)) == SOCKET_ERROR ||
        listen(listenSocket, SOMAXCONN) == SOCKET_ERROR) {
        closesocket(listenSocket);
        return;
    }

    while (g_bServerRunning) {
        fd_set readSet;
        FD_ZERO(&readSet);
        FD_SET(listenSocket, &readSet);
        timeval timeout = { 1, 0 };

        int sel = select(0, &readSet, NULL, NULL, &timeout);
        if (sel > 0 && FD_ISSET(listenSocket, &readSet)) {
            SOCKET clientSocket = accept(listenSocket, NULL, NULL);
            if (clientSocket != INVALID_SOCKET) {
                std::thread(ServiceClientWorker, clientSocket, svc).detach();
            }
        }
    }
    closesocket(listenSocket);
}

void StartMultiServiceServer() {
    for (int i = 0; i < 6; i++) {
        std::thread(ServiceListenerThread, i).detach();
    }
}

bool InstallPrintService(int serviceIdx) {
    const PrintServiceConfig& svc = SERVICES_LIST[serviceIdx];
    wchar_t cmd[1024];
    swprintf_s(cmd, L"powershell.exe -NoProfile -ExecutionPolicy Bypass -Command \""
        L"if (-not (Get-PrinterPort -Name 'rudieta_port_%d' -ErrorAction SilentlyContinue)) { Add-PrinterPort -Name 'rudieta_port_%d' -PrinterHostAddress '127.0.0.1' -PortNumber %d }; "
        L"if (-not (Get-Printer -Name '%s' -ErrorAction SilentlyContinue)) { Add-Printer -Name '%s' -DriverName 'Generic / Text Only' -PortName 'rudieta_port_%d' }\"",
        svc.port, svc.port, svc.port, svc.name, svc.name, svc.port);

    STARTUPINFOW si = { sizeof(STARTUPINFOW) };
    si.dwFlags = STARTF_USESHOWWINDOW;
    si.wShowWindow = SW_HIDE;
    PROCESS_INFORMATION pi;
    if (CreateProcessW(NULL, cmd, NULL, NULL, FALSE, CREATE_NO_WINDOW, NULL, NULL, &si, &pi)) {
        WaitForSingleObject(pi.hProcess, 6000);
        CloseHandle(pi.hThread);
        CloseHandle(pi.hProcess);
        return true;
    }
    return false;
}

bool UninstallPrintService(int serviceIdx) {
    const PrintServiceConfig& svc = SERVICES_LIST[serviceIdx];
    wchar_t cmd[1024];
    swprintf_s(cmd, L"powershell.exe -NoProfile -ExecutionPolicy Bypass -Command \""
        L"Remove-Printer -Name '%s' -ErrorAction SilentlyContinue; "
        L"Remove-PrinterPort -Name 'rudieta_port_%d' -ErrorAction SilentlyContinue;\"",
        svc.name, svc.port);

    STARTUPINFOW si = { sizeof(STARTUPINFOW) };
    si.dwFlags = STARTF_USESHOWWINDOW;
    si.wShowWindow = SW_HIDE;
    PROCESS_INFORMATION pi;
    if (CreateProcessW(NULL, cmd, NULL, NULL, FALSE, CREATE_NO_WINDOW, NULL, NULL, &si, &pi)) {
        WaitForSingleObject(pi.hProcess, 6000);
        CloseHandle(pi.hThread);
        CloseHandle(pi.hProcess);
        return true;
    }
    return false;
}

// -------------------------------------------------------------
// UI Navigation & Tab Control Handlers
// -------------------------------------------------------------
void SwitchTab(HWND hwnd, TabIndex newTab);
void UpdateControlVisibility(HWND hwnd);
void UpdateUIStrings(HWND hwnd);

void ShowLicensesDialog(HWND hParent) {
    const wchar_t* licMsg =
        L"rudietaPRINT\n"
        L"Professional Thermal Printing Suite\n"
        L"Modified by Rudieta eServices L.L.C., made for rudietaPOS.\n"
        L"Original creator: Daniel Banecki (TiMini-Print).\n\n"
        L"Licensed under the Apache License, Version 2.0 (the \"License\");\n"
        L"you may not use this file except in compliance with the License.\n"
        L"You may obtain a copy of the License at:\n\n"
        L"    http://www.apache.org/licenses/LICENSE-2.0\n\n"
        L"Unless required by applicable law or agreed to in writing, software\n"
        L"distributed under the License is distributed on an \"AS IS\" BASIS,\n"
        L"WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.";
    MessageBoxW(hParent, licMsg, L"rudietaPRINT Licenses & Attribution", MB_OK | MB_ICONINFORMATION);
}

void ShowWizardWindow(HWND hParent) {
    const wchar_t* wizMsg =
        L"Mirësevini në Konfigurimin Fillestar të rudietaPRINT!\n\n"
        L"1. Sigurohuni që printeri juaj termal 58mm është i ndezur.\n"
        L"2. Shkoni te 'Paneli Kryesor' dhe klikoni 'Kërko Pajisjet' -> 'Lidhu'.\n"
        L"3. Verifikoni që letra termale është e vendosur saktë.\n"
        L"4. Te 'Shërbimet Windows', instaloni shërbimet e faturave (FAST + QUALITY) për printim të menjëhershëm me Ctrl+P nga rudietaPOS.\n\n"
        L"A dëshironi të instaloni shërbimet e rekomanduara të Windows tani?";
    if (MessageBoxW(hParent, wizMsg, L"rudietaPRINT - Setup Wizard", MB_YESNO | MB_ICONQUESTION) == IDYES) {
        InstallPrintService(0); // Receipt FAST
        InstallPrintService(1); // Receipt QUALITY
        MessageBoxW(hParent, L"Shërbimet e printimit u instaluan me sukses!", APP_NAME, MB_OK | MB_ICONINFORMATION);
    }
}

// Create Controls across all 6 tabs
void CreateAllChildControls(HWND hwnd) {
    HINSTANCE hInst = (HINSTANCE)GetWindowLongPtrW(hwnd, GWLP_HINSTANCE);

    // --- Header Global Controls ---
    HWND hLang = CreateWindowExW(0, WC_COMBOBOXW, L"", WS_CHILD | WS_VISIBLE | CBS_DROPDOWNLIST,
        740, 15, 170, 140, hwnd, (HMENU)IDC_HEADER_LANG_COMBO, hInst, NULL);
    SendMessageW(hLang, CB_ADDSTRING, 0, (LPARAM)L"English");
    SendMessageW(hLang, CB_ADDSTRING, 0, (LPARAM)L"Shqip (Albanian)");
    SendMessageW(hLang, CB_ADDSTRING, 0, (LPARAM)L"Srpski (Serbian)");
    SendMessageW(hLang, CB_SETCURSEL, g_currentLang, 0);

    CreateWindowExW(0, WC_BUTTONW, g_bDarkMode ? L"☀️ Light" : L"🌙 Dark", WS_CHILD | WS_VISIBLE | BS_OWNERDRAW,
        920, 14, 100, 28, hwnd, (HMENU)IDC_HEADER_THEME_BTN, hInst, NULL);

    // --- Tab 1: Dashboard Controls ---
    CreateWindowExW(WS_EX_CLIENTEDGE, WC_LISTBOXW, L"", WS_CHILD | LBS_NOTIFY | WS_VSCROLL,
        240, 110, 480, 210, hwnd, (HMENU)IDC_DASH_DEV_LIST, hInst, NULL);

    CreateWindowExW(0, WC_BUTTONW, L"🔍 Kërko Pajisjet", WS_CHILD | BS_OWNERDRAW,
        735, 110, 140, 36, hwnd, (HMENU)IDC_DASH_SCAN_BTN, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"Lidhu", WS_CHILD | BS_OWNERDRAW,
        885, 110, 140, 36, hwnd, (HMENU)IDC_DASH_CONNECT_BTN, hInst, NULL);

    CreateWindowExW(0, WC_BUTTONW, L"Rilidhje automatike çdo 30s", WS_CHILD | BS_AUTOCHECKBOX,
        735, 160, 280, 24, hwnd, (HMENU)IDC_DASH_AUTOCONN_CHK, hInst, NULL);
    CheckDlgButton(hwnd, IDC_DASH_AUTOCONN_CHK, g_bAutoConnect ? BST_CHECKED : BST_UNCHECKED);

    CreateWindowExW(0, WC_BUTTONW, L"⬇ Nxirr Letër (Feed)", WS_CHILD | BS_OWNERDRAW,
        735, 200, 140, 32, hwnd, (HMENU)IDC_DASH_FEED_BTN, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"⬆ Kthe Letër (Retract)", WS_CHILD | BS_OWNERDRAW,
        885, 200, 140, 32, hwnd, (HMENU)IDC_DASH_RETRACT_BTN, hInst, NULL);

    // --- Tab 2: Studio Controls ---
    CreateWindowExW(WS_EX_CLIENTEDGE, WC_EDITW, L"", WS_CHILD | ES_AUTOHSCROLL,
        240, 100, 320, 26, hwnd, (HMENU)IDC_STUDIO_FILE_EDIT, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"Zgjidh...", WS_CHILD | BS_OWNERDRAW,
        568, 99, 90, 28, hwnd, (HMENU)IDC_STUDIO_BROWSE_BTN, hInst, NULL);

    HWND hMethod = CreateWindowExW(0, WC_COMBOBOXW, L"", WS_CHILD | CBS_DROPDOWNLIST,
        320, 140, 220, 120, hwnd, (HMENU)IDC_STUDIO_METHOD_COMBO, hInst, NULL);
    SendMessageW(hMethod, CB_ADDSTRING, 0, (LPARAM)L"Graphical (Best Quality)");
    SendMessageW(hMethod, CB_ADDSTRING, 0, (LPARAM)L"ASCII (Text - Fast)");
    SendMessageW(hMethod, CB_SETCURSEL, 0, 0);

    HWND hContrast = CreateWindowExW(0, WC_COMBOBOXW, L"", WS_CHILD | CBS_DROPDOWNLIST,
        320, 178, 220, 120, hwnd, (HMENU)IDC_STUDIO_CONTRAST_COMBO, hInst, NULL);
    SendMessageW(hContrast, CB_ADDSTRING, 0, (LPARAM)L"Default");
    SendMessageW(hContrast, CB_ADDSTRING, 0, (LPARAM)L"High");
    SendMessageW(hContrast, CB_ADDSTRING, 0, (LPARAM)L"Extreme");
    SendMessageW(hContrast, CB_ADDSTRING, 0, (LPARAM)L"Ultra");
    SendMessageW(hContrast, CB_SETCURSEL, 0, 0);

    HWND hDither = CreateWindowExW(0, WC_COMBOBOXW, L"", WS_CHILD | CBS_DROPDOWNLIST,
        320, 216, 220, 120, hwnd, (HMENU)IDC_STUDIO_DITHER_COMBO, hInst, NULL);
    SendMessageW(hDither, CB_ADDSTRING, 0, (LPARAM)L"Atkinson (Sharp)");
    SendMessageW(hDither, CB_ADDSTRING, 0, (LPARAM)L"Floyd-Steinberg (Photo)");
    SendMessageW(hDither, CB_ADDSTRING, 0, (LPARAM)L"Bayer 8x8 (Fast)");
    SendMessageW(hDither, CB_ADDSTRING, 0, (LPARAM)L"Threshold (B&W)");
    SendMessageW(hDither, CB_SETCURSEL, 0, 0);

    HWND hDarkness = CreateWindowExW(0, TRACKBAR_CLASSW, L"", WS_CHILD | TBS_HORZ | TBS_AUTOTICKS,
        320, 256, 220, 30, hwnd, (HMENU)IDC_STUDIO_DARKNESS_SLIDER, hInst, NULL);
    SendMessageW(hDarkness, TBM_SETRANGE, TRUE, MAKELONG(1, 5));
    SendMessageW(hDarkness, TBM_SETPOS, TRUE, g_darkness);

    CreateWindowExW(0, WC_BUTTONW, L"Rrotullo 90°", WS_CHILD | BS_AUTOCHECKBOX,
        240, 300, 140, 22, hwnd, (HMENU)IDC_STUDIO_ROTATE_CHK, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"Inverto Ngjyrat", WS_CHILD | BS_AUTOCHECKBOX,
        390, 300, 140, 22, hwnd, (HMENU)IDC_STUDIO_INVERT_CHK, hInst, NULL);

    CreateWindowExW(0, WC_BUTTONW, L"🖨️ PRINTO TANI", WS_CHILD | BS_OWNERDRAW,
        240, 340, 300, 44, hwnd, (HMENU)IDC_STUDIO_PRINT_BTN, hInst, NULL);

    // --- Tab 3: Receipt Designer Controls ---
    CreateWindowExW(WS_EX_CLIENTEDGE, WC_EDITW, L"rudietaPOS Market", WS_CHILD | ES_AUTOHSCROLL,
        240, 110, 420, 26, hwnd, (HMENU)IDC_REC_STORE_NAME, hInst, NULL);
    CreateWindowExW(WS_EX_CLIENTEDGE, WC_EDITW, L"NIPT: L12345678X • Prishtinë / Tiranë", WS_CHILD | ES_AUTOHSCROLL,
        240, 158, 420, 26, hwnd, (HMENU)IDC_REC_SUBTITLE, hInst, NULL);
    CreateWindowExW(WS_EX_CLIENTEDGE, WC_EDITW,
        L"Kafe Espresso        1x   1.20 EUR\r\nUjë Natyral 0.5L    2x   1.00 EUR\r\nSandwich Toast       1x   2.50 EUR",
        WS_CHILD | ES_MULTILINE | ES_AUTOVSCROLL | WS_VSCROLL,
        240, 206, 420, 80, hwnd, (HMENU)IDC_REC_ITEMS_TEXT, hInst, NULL);
    CreateWindowExW(WS_EX_CLIENTEDGE, WC_EDITW, L"TOTAL: 4.70 EUR", WS_CHILD | ES_AUTOHSCROLL,
        240, 310, 200, 26, hwnd, (HMENU)IDC_REC_TOTAL, hInst, NULL);
    CreateWindowExW(WS_EX_CLIENTEDGE, WC_EDITW, L"Ju faleminderit për vizitën!", WS_CHILD | ES_AUTOHSCROLL,
        240, 356, 420, 26, hwnd, (HMENU)IDC_REC_FOOTER, hInst, NULL);

    CreateWindowExW(0, WC_BUTTONW, L"Shto Barkod", WS_CHILD | BS_AUTOCHECKBOX,
        460, 312, 140, 22, hwnd, (HMENU)IDC_REC_BARCODE_CHK, hInst, NULL);
    CheckDlgButton(hwnd, IDC_REC_BARCODE_CHK, BST_CHECKED);

    CreateWindowExW(0, WC_BUTTONW, L"👁️ Gjenero Pamjen", WS_CHILD | BS_OWNERDRAW,
        240, 400, 180, 38, hwnd, (HMENU)IDC_REC_PREVIEW_BTN, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"🧾 Printo Faturën", WS_CHILD | BS_OWNERDRAW,
        430, 400, 230, 38, hwnd, (HMENU)IDC_REC_PRINT_BTN, hInst, NULL);

    // --- Tab 4: Windows Services Controls ---
    CreateWindowExW(0, WC_BUTTONW, L"Instalo Shërbimet e Rekomanduara (Fast+Quality)", WS_CHILD | BS_OWNERDRAW,
        240, 390, 340, 34, hwnd, (HMENU)IDC_SVC_INSTALL_RECOMMENDED, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"Instalo të Gjitha 6 Shërbimet", WS_CHILD | BS_OWNERDRAW,
        590, 390, 240, 34, hwnd, (HMENU)IDC_SVC_INSTALL_ALL, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"Hiq të Gjitha", WS_CHILD | BS_OWNERDRAW,
        840, 390, 140, 34, hwnd, (HMENU)IDC_SVC_REMOVE_ALL, hInst, NULL);

    for (int i = 0; i < 6; i++) {
        int y = 96 + i * 46;
        CreateWindowExW(0, WC_BUTTONW, L"Instalo", WS_CHILD | BS_OWNERDRAW,
            760, y, 76, 26, hwnd, (HMENU)(INT_PTR)(IDC_SVC_BTN_BASE + i), hInst, NULL);
        CreateWindowExW(0, WC_BUTTONW, L"Hiq", WS_CHILD | BS_OWNERDRAW,
            844, y, 66, 26, hwnd, (HMENU)(INT_PTR)(IDC_SVC_BTN_BASE + 10 + i), hInst, NULL);
        CreateWindowExW(0, WC_BUTTONW, L"Test", WS_CHILD | BS_OWNERDRAW,
            918, y, 66, 26, hwnd, (HMENU)(INT_PTR)(IDC_SVC_BTN_BASE + 20 + i), hInst, NULL);
    }

    // --- Tab 5: History Controls ---
    CreateWindowExW(WS_EX_CLIENTEDGE, WC_LISTBOXW, L"", WS_CHILD | LBS_NOTIFY | WS_VSCROLL,
        240, 100, 760, 280, hwnd, (HMENU)IDC_HIST_LIST, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"🖨️ Ri-printo si KOPJE", WS_CHILD | BS_OWNERDRAW,
        240, 390, 240, 36, hwnd, (HMENU)IDC_HIST_REPRINT_KOPJE_BTN, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"Ri-printo Origjinal", WS_CHILD | BS_OWNERDRAW,
        490, 390, 180, 36, hwnd, (HMENU)IDC_HIST_REPRINT_NORMAL_BTN, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"Pastro Historikun", WS_CHILD | BS_OWNERDRAW,
        680, 390, 160, 36, hwnd, (HMENU)IDC_HIST_CLEAR_BTN, hInst, NULL);

    // --- Tab 6: Settings Controls ---
    CreateWindowExW(0, WC_BUTTONW, L"🔄 Vendosa Letër të Re (Reset)", WS_CHILD | BS_OWNERDRAW,
        600, 126, 240, 32, hwnd, (HMENU)IDC_SET_ROLL_RESET_BTN, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"🧙 Nis Konfigurimin Fillestar", WS_CHILD | BS_OWNERDRAW,
        240, 320, 260, 36, hwnd, (HMENU)IDC_SET_WIZARD_BTN, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"Attribution & Licenca (Apache 2.0)", WS_CHILD | BS_OWNERDRAW,
        510, 320, 280, 36, hwnd, (HMENU)IDC_SET_LICENSES_BTN, hInst, NULL);

    // Set font for all children
    HWND hChild = GetWindow(hwnd, GW_CHILD);
    while (hChild) {
        SendMessageW(hChild, WM_SETFONT, (WPARAM)g_hFontNormal, TRUE);
        hChild = GetWindow(hChild, GW_HWNDNEXT);
    }

    UpdateControlVisibility(hwnd);
}

void UpdateControlVisibility(HWND hwnd) {
    // Show/hide based on g_activeTab
    auto show = [hwnd](int id, bool bShow) {
        HWND h = GetDlgItem(hwnd, id);
        if (h) ShowWindow(h, bShow ? SW_SHOW : SW_HIDE);
    };

    // Dashboard
    bool isDash = (g_activeTab == TAB_DASHBOARD);
    show(IDC_DASH_DEV_LIST, isDash);
    show(IDC_DASH_SCAN_BTN, isDash);
    show(IDC_DASH_CONNECT_BTN, isDash);
    show(IDC_DASH_AUTOCONN_CHK, isDash);
    show(IDC_DASH_FEED_BTN, isDash);
    show(IDC_DASH_RETRACT_BTN, isDash);

    // Studio
    bool isStudio = (g_activeTab == TAB_STUDIO);
    show(IDC_STUDIO_FILE_EDIT, isStudio);
    show(IDC_STUDIO_BROWSE_BTN, isStudio);
    show(IDC_STUDIO_METHOD_COMBO, isStudio);
    show(IDC_STUDIO_CONTRAST_COMBO, isStudio);
    show(IDC_STUDIO_DITHER_COMBO, isStudio);
    show(IDC_STUDIO_DARKNESS_SLIDER, isStudio);
    show(IDC_STUDIO_ROTATE_CHK, isStudio);
    show(IDC_STUDIO_INVERT_CHK, isStudio);
    show(IDC_STUDIO_PRINT_BTN, isStudio);

    // Receipt Designer
    bool isRec = (g_activeTab == TAB_RECEIPT);
    show(IDC_REC_STORE_NAME, isRec);
    show(IDC_REC_SUBTITLE, isRec);
    show(IDC_REC_ITEMS_TEXT, isRec);
    show(IDC_REC_TOTAL, isRec);
    show(IDC_REC_FOOTER, isRec);
    show(IDC_REC_BARCODE_CHK, isRec);
    show(IDC_REC_PREVIEW_BTN, isRec);
    show(IDC_REC_PRINT_BTN, isRec);

    // Services
    bool isSvc = (g_activeTab == TAB_SERVICES);
    show(IDC_SVC_INSTALL_RECOMMENDED, isSvc);
    show(IDC_SVC_INSTALL_ALL, isSvc);
    show(IDC_SVC_REMOVE_ALL, isSvc);
    for (int i = 0; i < 6; i++) {
        show(IDC_SVC_BTN_BASE + i, isSvc);
        show(IDC_SVC_BTN_BASE + 10 + i, isSvc);
        show(IDC_SVC_BTN_BASE + 20 + i, isSvc);
    }

    // History
    bool isHist = (g_activeTab == TAB_HISTORY);
    show(IDC_HIST_LIST, isHist);
    show(IDC_HIST_REPRINT_KOPJE_BTN, isHist);
    show(IDC_HIST_REPRINT_NORMAL_BTN, isHist);
    show(IDC_HIST_CLEAR_BTN, isHist);

    // Settings
    bool isSet = (g_activeTab == TAB_SETTINGS);
    show(IDC_SET_ROLL_RESET_BTN, isSet);
    show(IDC_SET_WIZARD_BTN, isSet);
    show(IDC_SET_LICENSES_BTN, isSet);

    InvalidateRect(hwnd, NULL, TRUE);
}

void SwitchTab(HWND hwnd, TabIndex newTab) {
    if (newTab >= 0 && newTab < TAB_COUNT) {
        g_activeTab = newTab;
        UpdateControlVisibility(hwnd);
    }
}

void UpdateUIStrings(HWND hwnd) {
    const Strings* s = GetCurrentStrings();
    SetWindowTextW(hwnd, APP_NAME);

    SetDlgItemTextW(hwnd, IDC_DASH_SCAN_BTN, s->btn_scan);
    SetDlgItemTextW(hwnd, IDC_DASH_CONNECT_BTN, g_bConnected ? s->btn_disconnect : s->btn_connect);
    SetDlgItemTextW(hwnd, IDC_DASH_FEED_BTN, s->btn_feed_paper);
    SetDlgItemTextW(hwnd, IDC_DASH_RETRACT_BTN, s->btn_retract_paper);
    SetDlgItemTextW(hwnd, IDC_DASH_AUTOCONN_CHK, s->lbl_auto_reconnect);

    SetDlgItemTextW(hwnd, IDC_STUDIO_BROWSE_BTN, s->btn_browse);
    SetDlgItemTextW(hwnd, IDC_STUDIO_PRINT_BTN, s->btn_print_now);
    SetDlgItemTextW(hwnd, IDC_STUDIO_ROTATE_CHK, s->lbl_rotate_90);
    SetDlgItemTextW(hwnd, IDC_STUDIO_INVERT_CHK, s->lbl_invert_colors);

    SetDlgItemTextW(hwnd, IDC_REC_PREVIEW_BTN, s->rec_preview_btn);
    SetDlgItemTextW(hwnd, IDC_REC_PRINT_BTN, s->rec_print_btn);
    SetDlgItemTextW(hwnd, IDC_REC_BARCODE_CHK, s->rec_barcode);

    SetDlgItemTextW(hwnd, IDC_HIST_REPRINT_KOPJE_BTN, s->btn_reprint_kopje);
    SetDlgItemTextW(hwnd, IDC_HIST_REPRINT_NORMAL_BTN, s->btn_reprint_normal);
    SetDlgItemTextW(hwnd, IDC_HIST_CLEAR_BTN, s->btn_clear_history);

    SetDlgItemTextW(hwnd, IDC_SET_ROLL_RESET_BTN, s->btn_reset_roll);

    InvalidateRect(hwnd, NULL, TRUE);
}

void DrawModernButton(HWND hwnd, LPDRAWITEMSTRUCT pDIS) {
    if (!pDIS || !pDIS->hDC) return;

    Gdiplus::Graphics g(pDIS->hDC);
    g.SetSmoothingMode(Gdiplus::SmoothingModeAntiAlias);
    g.SetTextRenderingHint(Gdiplus::TextRenderingHintAntiAliasGridFit);

    RECT rc = pDIS->rcItem;
    int w = rc.right - rc.left;
    int h = rc.bottom - rc.top;
    if (w <= 0 || h <= 0) return;

    bool isPressed = (pDIS->itemState & ODS_SELECTED) != 0;
    bool isDisabled = (pDIS->itemState & ODS_DISABLED) != 0;
    int id = pDIS->CtlID;

    bool isConnect = (id == IDC_DASH_CONNECT_BTN);
    bool isDisconnect = (isConnect && g_bConnected.load());
    bool isPrint = (id == IDC_STUDIO_PRINT_BTN || id == IDC_REC_PRINT_BTN || id == IDC_HIST_REPRINT_KOPJE_BTN);
    bool isInstallRec = (id == IDC_SVC_INSTALL_RECOMMENDED || id == IDC_SVC_INSTALL_ALL);
    bool isDanger = isDisconnect || (id == IDC_HIST_CLEAR_BTN) || (id == IDC_SVC_REMOVE_ALL);

    Gdiplus::Color bgNormal, bgHover, borderColor, textColor;
    if (isDanger) {
        bgNormal = Gdiplus::Color(255, 220, 38, 38);      // Red #dc2626
        bgHover = Gdiplus::Color(255, 185, 28, 28);       // #b91c1c
        borderColor = Gdiplus::Color(255, 239, 68, 68);
        textColor = Gdiplus::Color(255, 255, 255, 255);
    } else if (isPrint || (isConnect && !g_bConnected.load()) || isInstallRec) {
        bgNormal = Gdiplus::Color(255, 5, 150, 105);      // Emerald Green #059669
        bgHover = Gdiplus::Color(255, 4, 120, 87);        // #047857
        borderColor = Gdiplus::Color(255, 16, 185, 129);
        textColor = Gdiplus::Color(255, 255, 255, 255);
    } else {
        if (g_bDarkMode) {
            bgNormal = Gdiplus::Color(255, 30, 41, 59);   // Slate #1e293b
            bgHover = Gdiplus::Color(255, 51, 65, 85);    // #334155
            borderColor = Gdiplus::Color(255, 71, 85, 105);
            textColor = Gdiplus::Color(255, 248, 250, 252);
        } else {
            bgNormal = Gdiplus::Color(255, 241, 245, 249);
            bgHover = Gdiplus::Color(255, 226, 232, 240);
            borderColor = Gdiplus::Color(255, 203, 213, 225);
            textColor = Gdiplus::Color(255, 15, 23, 42);
        }
    }

    if (isDisabled) {
        bgNormal = g_bDarkMode ? Gdiplus::Color(255, 30, 36, 51) : Gdiplus::Color(255, 243, 244, 246);
        textColor = Gdiplus::Color(255, 100, 116, 139);
        borderColor = Gdiplus::Color(255, 51, 65, 85);
    }

    // Fill parent background to ensure clean edges
    Gdiplus::Color parentBg = g_bDarkMode ? Gdiplus::Color(255, 30, 36, 51) : Gdiplus::Color(255, 255, 255, 255);
    if (id == IDC_HEADER_THEME_BTN) {
        parentBg = g_bDarkMode ? Gdiplus::Color(255, 18, 22, 31) : Gdiplus::Color(255, 243, 244, 246);
    }
    Gdiplus::SolidBrush brParent(parentBg);
    g.FillRectangle(&brParent, 0, 0, w, h);

    // Rounded rectangle path
    Gdiplus::GraphicsPath path;
    int r = 6;
    int d = r * 2;
    path.AddArc(0, 0, d, d, 180, 90);
    path.AddArc(w - 1 - d, 0, d, d, 270, 90);
    path.AddArc(w - 1 - d, h - 1 - d, d, d, 0, 90);
    path.AddArc(0, h - 1 - d, d, d, 90, 90);
    path.CloseFigure();

    Gdiplus::SolidBrush brFill(isPressed ? bgHover : bgNormal);
    g.FillPath(&brFill, &path);

    Gdiplus::Pen penBorder(borderColor, 1);
    g.DrawPath(&penBorder, &path);

    // Button Text
    wchar_t text[128] = { 0 };
    GetWindowTextW(pDIS->hwndItem, text, 128);

    Gdiplus::FontFamily ffSegoe(L"Segoe UI");
    bool isBold = (isPrint || isConnect || isInstallRec);
    Gdiplus::Font font(&ffSegoe, (isPrint && h >= 40) ? 12.0f : 9.5f, isBold ? Gdiplus::FontStyleBold : Gdiplus::FontStyleRegular, Gdiplus::UnitPoint);
    Gdiplus::SolidBrush brText(textColor);

    Gdiplus::StringFormat fmt;
    fmt.SetAlignment(Gdiplus::StringAlignmentCenter);
    fmt.SetLineAlignment(Gdiplus::StringAlignmentCenter);

    Gdiplus::RectF rectF(0, 0, (Gdiplus::REAL)w, (Gdiplus::REAL)h);
    g.DrawString(text, -1, &font, rectF, &fmt, &brText);
}

// -------------------------------------------------------------
// Custom Painting: Modern Dark/Light GDI+ Interface
// -------------------------------------------------------------
void PaintCustomUI(HWND hwnd, HDC hdc) {
    RECT rcClient;
    GetClientRect(hwnd, &rcClient);
    int w = rcClient.right - rcClient.left;
    int h = rcClient.bottom - rcClient.top;

    // Double buffer memory DC
    HDC memDC = CreateCompatibleDC(hdc);
    HBITMAP memBmp = CreateCompatibleBitmap(hdc, w, h);
    HGDIOBJ oldBmp = SelectObject(memDC, memBmp);

    Gdiplus::Graphics g(memDC);
    g.SetSmoothingMode(Gdiplus::SmoothingModeAntiAlias);
    g.SetTextRenderingHint(Gdiplus::TextRenderingHintAntiAliasGridFit);

    // Palette
    Gdiplus::Color colBg = g_bDarkMode ? Gdiplus::Color(255, 18, 22, 31) : Gdiplus::Color(255, 243, 244, 246);
    Gdiplus::Color colSidebar = g_bDarkMode ? Gdiplus::Color(255, 24, 29, 41) : Gdiplus::Color(255, 255, 255, 255);
    Gdiplus::Color colCard = g_bDarkMode ? Gdiplus::Color(255, 30, 36, 51) : Gdiplus::Color(255, 255, 255, 255);
    Gdiplus::Color colCardBorder = g_bDarkMode ? Gdiplus::Color(255, 45, 55, 72) : Gdiplus::Color(255, 229, 231, 235);
    Gdiplus::Color colTextPrimary = g_bDarkMode ? Gdiplus::Color(255, 248, 250, 252) : Gdiplus::Color(255, 15, 23, 42);
    Gdiplus::Color colTextMuted = g_bDarkMode ? Gdiplus::Color(255, 148, 163, 184) : Gdiplus::Color(255, 100, 116, 139);
    Gdiplus::Color colAccent = Gdiplus::Color(255, 14, 165, 233); // Cyan / Blue accent
    Gdiplus::Color colActiveNav = g_bDarkMode ? Gdiplus::Color(255, 38, 47, 66) : Gdiplus::Color(255, 224, 242, 254);

    // 1. Fill Main Background
    Gdiplus::SolidBrush brBg(colBg);
    g.FillRectangle(&brBg, 0, 0, w, h);

    // 2. Render Left Sidebar (w: 220)
    int sidebarWidth = 220;
    Gdiplus::SolidBrush brSidebar(colSidebar);
    g.FillRectangle(&brSidebar, 0, 0, sidebarWidth, h);

    Gdiplus::Pen penBorder(colCardBorder, 1);
    g.DrawLine(&penBorder, sidebarWidth, 0, sidebarWidth, h);

    // Sidebar Logo & Branding
    Gdiplus::FontFamily ffSegoe(L"Segoe UI");
    Gdiplus::Font fontBrand(&ffSegoe, 16, Gdiplus::FontStyleBold, Gdiplus::UnitPoint);
    Gdiplus::Font fontBrandSub(&ffSegoe, 8, Gdiplus::FontStyleRegular, Gdiplus::UnitPoint);
    Gdiplus::SolidBrush brAccent(colAccent);
    Gdiplus::SolidBrush brText(colTextPrimary);
    Gdiplus::SolidBrush brMuted(colTextMuted);

    g.DrawString(L"rudietaPRINT", -1, &fontBrand, Gdiplus::PointF(18, 16), &brAccent);
    g.DrawString(L"PRO • for rudietaPOS", -1, &fontBrandSub, Gdiplus::PointF(20, 42), &brMuted);

    g.DrawLine(&penBorder, 12, 64, sidebarWidth - 12, 64);

    // Sidebar Navigation Tabs
    const Strings* s = GetCurrentStrings();
    const wchar_t* tabTitles[TAB_COUNT] = {
        s->tab_dashboard, s->tab_studio, s->tab_receipt, s->tab_services, s->tab_history, s->tab_settings
    };
    const wchar_t* tabIcons[TAB_COUNT] = {
        L"📊", L"🖨️", L"🧾", L"⚙️", L"📜", L"📏"
    };

    Gdiplus::Font fontTab(&ffSegoe, 10, Gdiplus::FontStyleRegular, Gdiplus::UnitPoint);
    Gdiplus::Font fontTabActive(&ffSegoe, 10, Gdiplus::FontStyleBold, Gdiplus::UnitPoint);

    for (int i = 0; i < TAB_COUNT; i++) {
        int tabY = 80 + i * 44;
        bool isActive = (g_activeTab == i);

        if (isActive) {
            Gdiplus::SolidBrush brActivePill(colActiveNav);
            g.FillRectangle(&brActivePill, 10, tabY, sidebarWidth - 20, 36);

            Gdiplus::SolidBrush brIndicator(colAccent);
            g.FillRectangle(&brIndicator, 10, tabY, 4, 36);
        }

        wchar_t tabLine[64];
        swprintf_s(tabLine, L"%s  %s", tabIcons[i], tabTitles[i]);
        g.DrawString(tabLine, -1, isActive ? &fontTabActive : &fontTab, Gdiplus::PointF(22, (Gdiplus::REAL)(tabY + 8)), isActive ? &brAccent : &brText);
    }

    // Sidebar Bottom Status Badge
    int footY = h - 60;
    g.DrawLine(&penBorder, 12, footY - 10, sidebarWidth - 12, footY - 10);
    Gdiplus::Color badgeCol = g_bConnected ? Gdiplus::Color(255, 16, 185, 129) : Gdiplus::Color(255, 239, 68, 68);
    Gdiplus::SolidBrush brBadge(badgeCol);
    g.FillEllipse(&brBadge, 18, footY + 8, 10, 10);

    Gdiplus::Font fontStatus(&ffSegoe, 9, Gdiplus::FontStyleBold, Gdiplus::UnitPoint);
    g.DrawString(g_bConnected ? L"ONLINE (Connected)" : L"OFFLINE (Disconnected)", -1, &fontStatus, Gdiplus::PointF(34, (Gdiplus::REAL)(footY + 5)), &brText);
    if (g_bConnected) {
        g.DrawString(g_connectedDeviceName.c_str(), -1, &fontBrandSub, Gdiplus::PointF(34, (Gdiplus::REAL)(footY + 22)), &brMuted);
    }

    // 3. Render Header Bar (Top area w: w - sidebarWidth, h: 60)
    int contentX = sidebarWidth + 20;
    int contentW = w - sidebarWidth - 40;

    Gdiplus::Font fontHead(&ffSegoe, 14, Gdiplus::FontStyleBold, Gdiplus::UnitPoint);
    wchar_t headTitle[128];
    swprintf_s(headTitle, L"%s %s", tabIcons[g_activeTab], tabTitles[g_activeTab]);
    g.DrawString(headTitle, -1, &fontHead, Gdiplus::PointF((Gdiplus::REAL)contentX, 16), &brText);

    g.DrawLine(&penBorder, sidebarWidth, 58, w, 58);

    // 4. Render Active Tab Content Details
    Gdiplus::SolidBrush brCard(colCard);
    Gdiplus::Font fontCardTitle(&ffSegoe, 11, Gdiplus::FontStyleBold, Gdiplus::UnitPoint);
    Gdiplus::Font fontSmall(&ffSegoe, 8.5f, Gdiplus::FontStyleRegular, Gdiplus::UnitPoint);

    if (g_activeTab == TAB_DASHBOARD) {
        // Devices Card
        g.FillRectangle(&brCard, contentX, 74, 490, 260);
        g.DrawRectangle(&penBorder, contentX, 74, 490, 260);
        g.DrawString(L"Bluetooth Thermal Printers", -1, &fontCardTitle, Gdiplus::PointF((Gdiplus::REAL)(contentX + 14), 86), &brText);

        // Actions & Status Card
        g.FillRectangle(&brCard, contentX + 505, 74, contentW - 505, 260);
        g.DrawRectangle(&penBorder, contentX + 505, 74, contentW - 505, 260);
        g.DrawString(L"Printer Hardware Telemetry", -1, &fontCardTitle, Gdiplus::PointF((Gdiplus::REAL)(contentX + 519), 86), &brText);

        // Telemetry details
        wchar_t statusBuf[128];
        swprintf_s(statusBuf, L"● %s", g_bConnected.load() ? s->status_connected : s->status_disconnected);
        Gdiplus::SolidBrush brStatusBadge(g_bConnected.load() ? Gdiplus::Color(255, 16, 185, 129) : Gdiplus::Color(255, 239, 68, 68));
        g.DrawString(statusBuf, -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)(contentX + 519), 238), &brStatusBadge);

        wchar_t devNameBuf[128];
        std::wstring displayDev = g_bConnected.load() ? g_connectedDeviceName : (!g_savedDeviceName.empty() ? g_savedDeviceName : L"None");
        std::wstring displayMac = g_bConnected.load() ? FormatBthAddress(g_connectedDeviceAddr) : (!g_savedDeviceAddressStr.empty() ? g_savedDeviceAddressStr : L"");
        swprintf_s(devNameBuf, L"Target: %s  [%s]", displayDev.c_str(), displayMac.c_str());
        g.DrawString(devNameBuf, -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)(contentX + 519), 256), &brMuted);

        g.DrawString(L"Transport: Bluetooth RFCOMM (Port 1 Direct • ~150ms)", -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)(contentX + 519), 274), &brMuted);

        // Quick Stats row
        int statY = 350;
        int cardW = (contentW - 30) / 3;
        for (int i = 0; i < 3; i++) {
            g.FillRectangle(&brCard, contentX + i * (cardW + 15), statY, cardW, 110);
            g.DrawRectangle(&penBorder, contentX + i * (cardW + 15), statY, cardW, 110);
        }

        // Card 1: Paper Meter
        g.DrawString(L"Paper Roll Usage", -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)(contentX + 12), (Gdiplus::REAL)(statY + 12)), &brMuted);
        wchar_t paperBuf[64];
        int pct = (int)((g_paperUsedM / (g_paperLimitM > 0.01f ? g_paperLimitM : 0.1f)) * 100.0f);
        if (pct > 100) pct = 100;
        swprintf_s(paperBuf, L"%.2f m / %.1f m", g_paperUsedM, g_paperLimitM);
        g.DrawString(paperBuf, -1, &fontCardTitle, Gdiplus::PointF((Gdiplus::REAL)(contentX + 12), (Gdiplus::REAL)(statY + 34)), &brText);

        // Mini progress bar
        Gdiplus::SolidBrush brProgressBg(colActiveNav);
        g.FillRectangle(&brProgressBg, contentX + 12, statY + 68, cardW - 24, 8);
        Gdiplus::SolidBrush brProgressBar(pct > 80 ? Gdiplus::Color(255, 239, 68, 68) : colAccent);
        g.FillRectangle(&brProgressBar, contentX + 12, statY + 68, (int)((cardW - 24) * (pct / 100.0f)), 8);

        // Card 2: Print Services Status
        g.DrawString(L"Spooler Services", -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)(contentX + cardW + 27), (Gdiplus::REAL)(statY + 12)), &brMuted);
        g.DrawString(L"6 Active Ports (9100-9105)", -1, &fontCardTitle, Gdiplus::PointF((Gdiplus::REAL)(contentX + cardW + 27), (Gdiplus::REAL)(statY + 34)), &brText);
        g.DrawString(L"1-Click Ctrl+P ready for POS", -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)(contentX + cardW + 27), (Gdiplus::REAL)(statY + 64)), &brMuted);

        // Card 3: Session Jobs
        g.DrawString(L"Print Jobs History", -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)(contentX + 2 * (cardW + 15) + 12), (Gdiplus::REAL)(statY + 12)), &brMuted);
        wchar_t histBuf[64];
        swprintf_s(histBuf, L"%d Jobs Printed", (int)g_printHistory.size());
        g.DrawString(histBuf, -1, &fontCardTitle, Gdiplus::PointF((Gdiplus::REAL)(contentX + 2 * (cardW + 15) + 12), (Gdiplus::REAL)(statY + 34)), &brText);
        g.DrawString(L"KOPJE watermark supported", -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)(contentX + 2 * (cardW + 15) + 12), (Gdiplus::REAL)(statY + 64)), &brMuted);

    } else if (g_activeTab == TAB_STUDIO || g_activeTab == TAB_RECEIPT) {
        // Left Column: Controls (handled by child HWND controls)
        // Right Column: Live Thermal Canvas (384 dots width)
        int canvasX = (g_activeTab == TAB_STUDIO) ? 568 : 685;
        int canvasW = w - canvasX - 25;
        int canvasH = h - 90;

        g.FillRectangle(&brCard, canvasX, 74, canvasW, canvasH);
        g.DrawRectangle(&penBorder, canvasX, 74, canvasW, canvasH);

        g.DrawString(s->lbl_live_preview, -1, &fontCardTitle, Gdiplus::PointF((Gdiplus::REAL)(canvasX + 14), 86), &brText);

        // Draw thermal paper sheet in center of canvas
        std::lock_guard<std::mutex> lock(g_previewMutex);
        if (g_pPreviewBitmap) {
            int paperW = 384;
            int paperH = g_previewHeight;
            int paperX = canvasX + (canvasW - paperW) / 2;
            if (paperX < canvasX + 10) paperX = canvasX + 10;
            int paperY = 120;

            // Paper shadow
            Gdiplus::SolidBrush brShadow(Gdiplus::Color(80, 0, 0, 0));
            g.FillRectangle(&brShadow, paperX + 4, paperY + 4, paperW, std::min(paperH, canvasH - 60));

            // Thermal paper white background
            Gdiplus::SolidBrush brPaper(Gdiplus::Color(255, 255, 255, 255));
            g.FillRectangle(&brPaper, paperX, paperY, paperW, std::min(paperH, canvasH - 60));

            // Draw dithered dots
            g.DrawImage(g_pPreviewBitmap, paperX, paperY, paperW, std::min(paperH, canvasH - 60));

            // Paper borders
            Gdiplus::Pen penPaper(Gdiplus::Color(255, 203, 213, 225), 1);
            g.DrawRectangle(&penPaper, paperX, paperY, paperW, std::min(paperH, canvasH - 60));

            // Dimension stats
            wchar_t dimBuf[128];
            float heightMm = paperH * 0.125f;
            swprintf_s(dimBuf, L"384 px • 58mm Roll • %.1f mm (~%.2fm paper)", heightMm, heightMm / 1000.0f);
            g.DrawString(dimBuf, -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)(canvasX + 14), (Gdiplus::REAL)(canvasH + 50)), &brMuted);
        } else {
            // Placeholder hint
            Gdiplus::StringFormat fmtCenter;
            fmtCenter.SetAlignment(Gdiplus::StringAlignmentCenter);
            fmtCenter.SetLineAlignment(Gdiplus::StringAlignmentCenter);
            Gdiplus::RectF rHint((Gdiplus::REAL)canvasX, (Gdiplus::REAL)74, (Gdiplus::REAL)canvasW, (Gdiplus::REAL)canvasH);
            g.DrawString(L"Select a file or design a receipt\nto see instant Live Thermal Preview", -1, &fontSmall, rHint, &fmtCenter, &brMuted);
        }

        if (g_activeTab == TAB_STUDIO) {
            // Labels for Studio controls
            g.DrawString(s->lbl_print_method, -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)contentX, 142), &brText);
            g.DrawString(s->lbl_contrast, -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)contentX, 180), &brText);
            g.DrawString(s->lbl_dithering, -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)contentX, 218), &brText);
            g.DrawString(s->lbl_darkness, -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)contentX, 260), &brText);
        } else {
            // Labels for Receipt Designer
            g.DrawString(s->rec_store_name, -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)contentX, 94), &brText);
            g.DrawString(s->rec_subtitle, -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)contentX, 142), &brText);
            g.DrawString(s->rec_items, -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)contentX, 188), &brText);
            g.DrawString(s->rec_total, -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)contentX, 292), &brText);
            g.DrawString(s->rec_footer, -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)contentX, 338), &brText);
        }

    } else if (g_activeTab == TAB_SERVICES) {
        // Card listing 6 Windows Services
        g.FillRectangle(&brCard, contentX, 74, contentW, 290);
        g.DrawRectangle(&penBorder, contentX, 74, contentW, 290);
        g.DrawString(L"Windows Spooler Print Services (Ports 9100 - 9105)", -1, &fontCardTitle, Gdiplus::PointF((Gdiplus::REAL)(contentX + 14), 86), &brText);

        for (int i = 0; i < 6; i++) {
            int y = 100 + i * 46;
            wchar_t svcLine[128];
            swprintf_s(svcLine, L"%s  (Port %d)", SERVICES_LIST[i].name, SERVICES_LIST[i].port);
            g.DrawString(svcLine, -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)(contentX + 14), (Gdiplus::REAL)(y + 4)), &brText);
        }

        // Help tip card
        g.FillRectangle(&brCard, contentX, 435, contentW, 90);
        g.DrawRectangle(&penBorder, contentX, 435, contentW, 90);
        g.DrawString(L"💡 How Windows Print Services Work with rudietaPOS & Small Businesses:", -1, &fontCardTitle, Gdiplus::PointF((Gdiplus::REAL)(contentX + 14), 447), &brText);
        g.DrawString(L"Installing these services adds pre-configured thermal printers directly into Windows. In rudietaPOS or Word, simply press Ctrl+P and select the printer. If the Bluetooth printer is offline, the job is immediately rejected to prevent queue hang.", -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)(contentX + 14), 472), &brMuted);

    } else if (g_activeTab == TAB_HISTORY) {
        // History List
        g.DrawString(L"Printed Documents & Reprints (Click to Reprint with KOPJE Watermark)", -1, &fontCardTitle, Gdiplus::PointF((Gdiplus::REAL)contentX, 78), &brText);

    } else if (g_activeTab == TAB_SETTINGS) {
        // Paper Roll Card
        g.FillRectangle(&brCard, contentX, 74, contentW, 110);
        g.DrawRectangle(&penBorder, contentX, 74, contentW, 110);
        g.DrawString(L"Thermal Paper Roll Meter (Default: 4.5m)", -1, &fontCardTitle, Gdiplus::PointF((Gdiplus::REAL)(contentX + 14), 86), &brText);

        int pct = (int)((g_paperUsedM / (g_paperLimitM > 0.01f ? g_paperLimitM : 0.1f)) * 100.0f);
        if (pct > 100) pct = 100;
        wchar_t meterStr[128];
        swprintf_s(meterStr, L"Used: %.2fm / %.1fm  (%d%% used) — Estimated remaining: %.2fm",
            g_paperUsedM, g_paperLimitM, pct, std::max(0.0f, g_paperLimitM - g_paperUsedM));
        g.DrawString(meterStr, -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)(contentX + 14), 114), &brText);

        // Progress bar
        Gdiplus::SolidBrush brProgressBg(colActiveNav);
        g.FillRectangle(&brProgressBg, contentX + 14, 138, 340, 10);
        Gdiplus::SolidBrush brProgressBar(pct > 80 ? Gdiplus::Color(255, 239, 68, 68) : colAccent);
        g.FillRectangle(&brProgressBar, contentX + 14, 138, (int)(340 * (pct / 100.0f)), 10);

        // System Settings Card
        g.FillRectangle(&brCard, contentX, 200, contentW, 250);
        g.DrawRectangle(&penBorder, contentX, 200, contentW, 250);
        g.DrawString(L"Application Preferences & Wizard", -1, &fontCardTitle, Gdiplus::PointF((Gdiplus::REAL)(contentX + 14), 212), &brText);
        g.DrawString(L"Configure first-time hardware setup, licenses, and background startup.", -1, &fontSmall, Gdiplus::PointF((Gdiplus::REAL)(contentX + 14), 236), &brMuted);
    }

    // Blit to window DC
    BitBlt(hdc, 0, 0, w, h, memDC, 0, 0, SRCCOPY);

    SelectObject(memDC, oldBmp);
    DeleteObject(memBmp);
    DeleteDC(memDC);
}

// -------------------------------------------------------------
// Window Procedure
// -------------------------------------------------------------
LRESULT CALLBACK MainWndProc(HWND hwnd, UINT msg, WPARAM wParam, LPARAM lParam) {
    switch (msg) {
        case WM_DRAWITEM: {
            LPDRAWITEMSTRUCT pDIS = (LPDRAWITEMSTRUCT)lParam;
            if (pDIS && pDIS->CtlType == ODT_BUTTON) {
                DrawModernButton(hwnd, pDIS);
                return TRUE;
            }
            break;
        }

        case WM_ERASEBKGND:
            return 1;

        case WM_CREATE: {
            g_hMainWnd = hwnd;
            BOOL dark = g_bDarkMode;
            DwmSetWindowAttribute(hwnd, 20, &dark, sizeof(dark));
            DwmSetWindowAttribute(hwnd, 19, &dark, sizeof(dark));

            DragAcceptFiles(hwnd, TRUE);

            g_hFontNormal = CreateFontW(-13, 0, 0, 0, FW_NORMAL, FALSE, FALSE, FALSE, DEFAULT_CHARSET, OUT_DEFAULT_PRECIS, CLIP_DEFAULT_PRECIS, CLEARTYPE_QUALITY, DEFAULT_PITCH, L"Segoe UI");
            g_hFontBold = CreateFontW(-13, 0, 0, 0, FW_BOLD, FALSE, FALSE, FALSE, DEFAULT_CHARSET, OUT_DEFAULT_PRECIS, CLIP_DEFAULT_PRECIS, CLEARTYPE_QUALITY, DEFAULT_PITCH, L"Segoe UI");
            g_hFontTitle = CreateFontW(-18, 0, 0, 0, FW_BOLD, FALSE, FALSE, FALSE, DEFAULT_CHARSET, OUT_DEFAULT_PRECIS, CLIP_DEFAULT_PRECIS, CLEARTYPE_QUALITY, DEFAULT_PITCH, L"Segoe UI");
            g_hFontMonospace = CreateFontW(-13, 0, 0, 0, FW_NORMAL, FALSE, FALSE, FALSE, DEFAULT_CHARSET, OUT_DEFAULT_PRECIS, CLIP_DEFAULT_PRECIS, CLEARTYPE_QUALITY, FIXED_PITCH, L"Consolas");

            g_hBgBrush = CreateSolidBrush(g_bDarkMode ? RGB(18, 22, 31) : RGB(243, 244, 246));
            g_hSidebarBrush = CreateSolidBrush(g_bDarkMode ? RGB(24, 29, 41) : RGB(255, 255, 255));
            g_hCardBrush = CreateSolidBrush(g_bDarkMode ? RGB(30, 36, 51) : RGB(255, 255, 255));
            g_hInputBrush = CreateSolidBrush(g_bDarkMode ? RGB(38, 47, 66) : RGB(241, 245, 249));

            CreateAllChildControls(hwnd);

            // Setup Tray Icon
            g_nid.cbSize = sizeof(NOTIFYICONDATAW);
            g_nid.hWnd = hwnd;
            g_nid.uID = 1;
            g_nid.uFlags = NIF_MESSAGE | NIF_ICON | NIF_TIP;
            g_nid.uCallbackMessage = WM_TRAYICON;
            g_nid.hIcon = LoadIconW(NULL, IDI_APPLICATION);
            wcsncpy_s(g_nid.szTip, APP_NAME, 63);
            Shell_NotifyIconW(NIM_ADD, &g_nid);

            // Reconnect timer every 10 seconds
            SetTimer(hwnd, IDT_AUTOCONNECT, 10000, NULL);

            // Immediate UI populate from saved printer
            PostMessageW(hwnd, WM_USER + 202, 0, 0);

            // Instant auto-connect to saved printer on launch!
            if (g_savedDeviceAddr != 0) {
                std::thread([]() {
                    ConnectPrinterByAddress(g_savedDeviceAddr, g_savedDeviceName);
                    if (g_hMainWnd) PostMessageW(g_hMainWnd, WM_USER + 203, 0, 0);
                }).detach();
            }

            // Quick background device query (< 5ms, non-blocking)
            std::thread([]() {
                ScanBluetoothPrinters(false);
                if (g_hMainWnd) PostMessageW(g_hMainWnd, WM_USER + 202, 0, 0);
            }).detach();

            return 0;
        }

        case WM_PAINT: {
            PAINTSTRUCT ps;
            HDC hdc = BeginPaint(hwnd, &ps);
            PaintCustomUI(hwnd, hdc);
            EndPaint(hwnd, &ps);
            return 0;
        }

        case WM_LBUTTONDOWN: {
            int x = GET_X_LPARAM(lParam);
            int y = GET_Y_LPARAM(lParam);

            // Check if clicked in left sidebar navigation
            if (x < 220 && y >= 80 && y < 80 + TAB_COUNT * 44) {
                int clickedTab = (y - 80) / 44;
                if (clickedTab >= 0 && clickedTab < TAB_COUNT) {
                    SwitchTab(hwnd, (TabIndex)clickedTab);
                }
            }
            return 0;
        }

        case WM_DROPFILES: {
            HDROP hDrop = (HDROP)wParam;
            wchar_t droppedPath[MAX_PATH];
            if (DragQueryFileW(hDrop, 0, droppedPath, MAX_PATH)) {
                g_selectedFilePath = droppedPath;
                SetDlgItemTextW(hwnd, IDC_STUDIO_FILE_EDIT, droppedPath);
                SwitchTab(hwnd, TAB_STUDIO);
                std::thread([droppedPath]() {
                    RasterizeImageFileAdvanced(droppedPath, g_dither, g_darkness, g_bRotate90, g_bInvert, false, true);
                    if (g_hMainWnd) InvalidateRect(g_hMainWnd, NULL, TRUE);
                }).detach();
            }
            DragFinish(hDrop);
            return 0;
        }

        case WM_CTLCOLORSTATIC:
        case WM_CTLCOLORDLG: {
            HDC hdc = (HDC)wParam;
            if (g_bDarkMode) {
                SetTextColor(hdc, RGB(241, 245, 249));
                SetBkColor(hdc, RGB(30, 36, 51));
                return (LRESULT)g_hCardBrush;
            } else {
                SetTextColor(hdc, RGB(15, 23, 42));
                SetBkColor(hdc, RGB(255, 255, 255));
                return (LRESULT)g_hCardBrush;
            }
            break;
        }

        case WM_CTLCOLOREDIT:
        case WM_CTLCOLORLISTBOX: {
            HDC hdc = (HDC)wParam;
            if (g_bDarkMode) {
                SetTextColor(hdc, RGB(248, 250, 252));
                SetBkColor(hdc, RGB(38, 47, 66));
                return (LRESULT)g_hInputBrush;
            } else {
                SetTextColor(hdc, RGB(15, 23, 42));
                SetBkColor(hdc, RGB(241, 245, 249));
                return (LRESULT)g_hInputBrush;
            }
            break;
        }

        case WM_TIMER: {
            if (wParam == IDT_AUTOCONNECT && g_bAutoConnect && !g_bConnected.load()) {
                BTH_ADDR targetAddr = g_savedDeviceAddr;
                std::wstring targetName = g_savedDeviceName;
                if (targetAddr == 0 && !g_discoveredPrinters.empty()) {
                    targetAddr = g_discoveredPrinters[0].address;
                    targetName = g_discoveredPrinters[0].name;
                }
                if (targetAddr != 0) {
                    std::thread([targetAddr, targetName]() {
                        ConnectPrinterByAddress(targetAddr, targetName);
                        if (g_hMainWnd) PostMessageW(g_hMainWnd, WM_USER + 203, 0, 0);
                    }).detach();
                }
            }
            return 0;
        }

        case WM_USER + 201: { // Update UI / History
            HWND hList = GetDlgItem(hwnd, IDC_HIST_LIST);
            if (hList) {
                SendMessageW(hList, LB_RESETCONTENT, 0, 0);
                for (const auto& rec : g_printHistory) {
                    wchar_t line[256];
                    swprintf_s(line, L"[%s]  %s %s", rec.timeStr.c_str(), rec.title.c_str(), rec.isCopy ? L"(KOPJE)" : L"(Original)");
                    SendMessageW(hList, LB_ADDSTRING, 0, (LPARAM)line);
                }
            }
            InvalidateRect(hwnd, NULL, FALSE);
            return 0;
        }

        case WM_USER + 202: { // Discovered printers
            HWND hList = GetDlgItem(hwnd, IDC_DASH_DEV_LIST);
            if (hList) {
                SendMessageW(hList, LB_RESETCONTENT, 0, 0);
                for (const auto& dev : g_discoveredPrinters) {
                    wchar_t line[256];
                    swprintf_s(line, L"  🖨️ %s   [%s]%s", dev.name.c_str(), dev.addressStr.c_str(), dev.isConnected ? L"  • Connected" : L"");
                    SendMessageW(hList, LB_ADDSTRING, 0, (LPARAM)line);
                }
                if (!g_discoveredPrinters.empty()) {
                    SendMessageW(hList, LB_SETCURSEL, 0, 0);
                }
            }
            InvalidateRect(hwnd, NULL, FALSE);
            return 0;
        }

        case WM_USER + 203: { // Connection status changed
            UpdateUIStrings(hwnd);
            InvalidateRect(hwnd, NULL, FALSE);
            return 0;
        }

        case WM_COMMAND: {
            int wmId = LOWORD(wParam);
            int wmEvent = HIWORD(wParam);

            if (wmId == IDC_HEADER_LANG_COMBO && wmEvent == CBN_SELCHANGE) {
                HWND hLang = GetDlgItem(hwnd, IDC_HEADER_LANG_COMBO);
                g_currentLang = (LanguageCode)SendMessageW(hLang, CB_GETCURSEL, 0, 0);
                SaveSettings();
                UpdateUIStrings(hwnd);
            } else if (wmId == IDC_HEADER_THEME_BTN) {
                g_bDarkMode = !g_bDarkMode;
                SaveSettings();
                BOOL dark = g_bDarkMode;
                DwmSetWindowAttribute(hwnd, 20, &dark, sizeof(dark));
                DwmSetWindowAttribute(hwnd, 19, &dark, sizeof(dark));
                SetDlgItemTextW(hwnd, IDC_HEADER_THEME_BTN, g_bDarkMode ? L"☀️ Light" : L"🌙 Dark");

                if (g_hBgBrush) DeleteObject(g_hBgBrush);
                if (g_hSidebarBrush) DeleteObject(g_hSidebarBrush);
                if (g_hCardBrush) DeleteObject(g_hCardBrush);
                if (g_hInputBrush) DeleteObject(g_hInputBrush);
                g_hBgBrush = CreateSolidBrush(g_bDarkMode ? RGB(18, 22, 31) : RGB(243, 244, 246));
                g_hSidebarBrush = CreateSolidBrush(g_bDarkMode ? RGB(24, 29, 41) : RGB(255, 255, 255));
                g_hCardBrush = CreateSolidBrush(g_bDarkMode ? RGB(30, 36, 51) : RGB(255, 255, 255));
                g_hInputBrush = CreateSolidBrush(g_bDarkMode ? RGB(38, 47, 66) : RGB(241, 245, 249));

                InvalidateRect(hwnd, NULL, TRUE);
            } else if (wmId == IDC_DASH_SCAN_BTN) {
                std::thread([]() {
                    ScanBluetoothPrinters(true); // Active inquiry on manual user request
                    if (g_hMainWnd) PostMessageW(g_hMainWnd, WM_USER + 202, 0, 0);
                }).detach();
            } else if (wmId == IDC_DASH_CONNECT_BTN) {
                if (g_bConnected.load()) {
                    DisconnectPrinter();
                    PostMessageW(hwnd, WM_USER + 203, 0, 0);
                } else {
                    HWND hList = GetDlgItem(hwnd, IDC_DASH_DEV_LIST);
                    int sel = (int)SendMessageW(hList, LB_GETCURSEL, 0, 0);
                    BTH_ADDR targetAddr = 0;
                    std::wstring targetName = L"";
                    if (sel >= 0 && sel < (int)g_discoveredPrinters.size()) {
                        targetAddr = g_discoveredPrinters[sel].address;
                        targetName = g_discoveredPrinters[sel].name;
                    } else if (g_savedDeviceAddr != 0) {
                        targetAddr = g_savedDeviceAddr;
                        targetName = g_savedDeviceName;
                    }
                    if (targetAddr != 0) {
                        std::thread([targetAddr, targetName]() {
                            ConnectPrinterByAddress(targetAddr, targetName);
                            if (g_hMainWnd) PostMessageW(g_hMainWnd, WM_USER + 203, 0, 0);
                        }).detach();
                    }
                }
            } else if (wmId == IDC_DASH_FEED_BTN) {
                std::thread(FeedPaper).detach();
            } else if (wmId == IDC_DASH_RETRACT_BTN) {
                std::thread(RetractPaper).detach();
            } else if (wmId == IDC_DASH_AUTOCONN_CHK) {
                g_bAutoConnect = (IsDlgButtonChecked(hwnd, IDC_DASH_AUTOCONN_CHK) == BST_CHECKED);
                SaveSettings();
            } else if (wmId == IDC_STUDIO_BROWSE_BTN) {
                wchar_t fileBuf[MAX_PATH] = { 0 };
                OPENFILENAMEW ofn = { sizeof(OPENFILENAMEW) };
                ofn.hwndOwner = hwnd;
                ofn.lpstrFilter = L"Printable Files (*.png;*.jpg;*.bmp;*.pdf;*.txt)\0*.png;*.jpg;*.jpeg;*.bmp;*.pdf;*.txt\0All Files (*.*)\0*.*\0";
                ofn.lpstrFile = fileBuf;
                ofn.nMaxFile = MAX_PATH;
                ofn.Flags = OFN_FILEMUSTEXIST | OFN_PATHMUSTEXIST;
                if (GetOpenFileNameW(&ofn)) {
                    g_selectedFilePath = fileBuf;
                    SetDlgItemTextW(hwnd, IDC_STUDIO_FILE_EDIT, fileBuf);
                    std::thread([fileBuf]() {
                        RasterizeImageFileAdvanced(fileBuf, g_dither, g_darkness, g_bRotate90, g_bInvert, false, true);
                        if (g_hMainWnd) InvalidateRect(g_hMainWnd, NULL, TRUE);
                    }).detach();
                }
            } else if (wmId == IDC_STUDIO_DITHER_COMBO && wmEvent == CBN_SELCHANGE) {
                HWND hD = GetDlgItem(hwnd, IDC_STUDIO_DITHER_COMBO);
                int sel = (int)SendMessageW(hD, CB_GETCURSEL, 0, 0);
                if (sel == 0) g_dither = L"atkinson";
                else if (sel == 1) g_dither = L"floyd_steinberg";
                else if (sel == 2) g_dither = L"bayer_8";
                else g_dither = L"threshold";

                if (!g_selectedFilePath.empty()) {
                    std::thread([]() {
                        RasterizeImageFileAdvanced(g_selectedFilePath, g_dither, g_darkness, g_bRotate90, g_bInvert, false, true);
                        if (g_hMainWnd) InvalidateRect(g_hMainWnd, NULL, TRUE);
                    }).detach();
                }
            } else if (wmId == IDC_STUDIO_ROTATE_CHK) {
                g_bRotate90 = (IsDlgButtonChecked(hwnd, IDC_STUDIO_ROTATE_CHK) == BST_CHECKED);
                if (!g_selectedFilePath.empty()) {
                    std::thread([]() {
                        RasterizeImageFileAdvanced(g_selectedFilePath, g_dither, g_darkness, g_bRotate90, g_bInvert, false, true);
                        if (g_hMainWnd) InvalidateRect(g_hMainWnd, NULL, TRUE);
                    }).detach();
                }
            } else if (wmId == IDC_STUDIO_INVERT_CHK) {
                g_bInvert = (IsDlgButtonChecked(hwnd, IDC_STUDIO_INVERT_CHK) == BST_CHECKED);
                if (!g_selectedFilePath.empty()) {
                    std::thread([]() {
                        RasterizeImageFileAdvanced(g_selectedFilePath, g_dither, g_darkness, g_bRotate90, g_bInvert, false, true);
                        if (g_hMainWnd) InvalidateRect(g_hMainWnd, NULL, TRUE);
                    }).detach();
                }
            } else if (wmId == IDC_STUDIO_PRINT_BTN) {
                if (g_selectedFilePath.empty()) {
                    MessageBoxW(hwnd, L"Please select a file to print first.", APP_NAME, MB_OK | MB_ICONWARNING);
                    return 0;
                }
                if (!g_bConnected) {
                    const Strings* s = GetCurrentStrings();
                    ShowNotification(s->notify_rejected_title, s->notify_rejected_msg, NIIF_WARNING);
                    MessageBoxW(hwnd, s->notify_rejected_msg, APP_NAME, MB_OK | MB_ICONERROR);
                    return 0;
                }

                std::thread([]() {
                    auto raster = RasterizeImageFileAdvanced(g_selectedFilePath, g_dither, g_darkness, g_bRotate90, g_bInvert, false, false);
                    if (!raster.empty()) {
                        SendPrinterBytes(raster.data(), raster.size());
                        g_paperUsedM += 0.12f;
                        SaveSettings();

                        HistoryRecord rec;
                        rec.filePath = g_selectedFilePath;
                        size_t slash = g_selectedFilePath.find_last_of(L"\\/");
                        rec.title = (slash != std::wstring::npos) ? g_selectedFilePath.substr(slash + 1) : g_selectedFilePath;
                        wchar_t timeBuf[64];
                        time_t now = time(NULL);
                        struct tm t;
                        localtime_s(&t, &now);
                        wcsftime(timeBuf, 64, L"%H:%M:%S", &t);
                        rec.timeStr = timeBuf;
                        rec.isCopy = false;
                        rec.heightDots = 400;
                        g_printHistory.push_back(rec);
                    }
                    if (g_hMainWnd) PostMessageW(g_hMainWnd, WM_USER + 201, 0, 0);
                }).detach();
            } else if (wmId == IDC_REC_PREVIEW_BTN) {
                wchar_t store[128], sub[256], items[1024], tot[64], foot[128];
                GetDlgItemTextW(hwnd, IDC_REC_STORE_NAME, store, 128);
                GetDlgItemTextW(hwnd, IDC_REC_SUBTITLE, sub, 256);
                GetDlgItemTextW(hwnd, IDC_REC_ITEMS_TEXT, items, 1024);
                GetDlgItemTextW(hwnd, IDC_REC_TOTAL, tot, 64);
                GetDlgItemTextW(hwnd, IDC_REC_FOOTER, foot, 128);
                bool bc = (IsDlgButtonChecked(hwnd, IDC_REC_BARCODE_CHK) == BST_CHECKED);

                RasterizeReceiptDesigner(store, sub, items, tot, foot, bc, false, true);
                InvalidateRect(hwnd, NULL, TRUE);
            } else if (wmId == IDC_REC_PRINT_BTN) {
                if (!g_bConnected) {
                    const Strings* s = GetCurrentStrings();
                    ShowNotification(s->notify_rejected_title, s->notify_rejected_msg, NIIF_WARNING);
                    MessageBoxW(hwnd, s->notify_rejected_msg, APP_NAME, MB_OK | MB_ICONERROR);
                    return 0;
                }

                wchar_t store[128], sub[256], items[1024], tot[64], foot[128];
                GetDlgItemTextW(hwnd, IDC_REC_STORE_NAME, store, 128);
                GetDlgItemTextW(hwnd, IDC_REC_SUBTITLE, sub, 256);
                GetDlgItemTextW(hwnd, IDC_REC_ITEMS_TEXT, items, 1024);
                GetDlgItemTextW(hwnd, IDC_REC_TOTAL, tot, 64);
                GetDlgItemTextW(hwnd, IDC_REC_FOOTER, foot, 128);
                bool bc = (IsDlgButtonChecked(hwnd, IDC_REC_BARCODE_CHK) == BST_CHECKED);

                std::thread([store, sub, items, tot, foot, bc]() {
                    auto raster = RasterizeReceiptDesigner(store, sub, items, tot, foot, bc, false, false);
                    if (!raster.empty()) {
                        SendPrinterBytes(raster.data(), raster.size());
                        g_paperUsedM += 0.15f;
                        SaveSettings();

                        HistoryRecord rec;
                        rec.title = L"Receipt: " + std::wstring(store);
                        rec.filePath = L"Receipt Designer";
                        wchar_t timeBuf[64];
                        time_t now = time(NULL);
                        struct tm t;
                        localtime_s(&t, &now);
                        wcsftime(timeBuf, 64, L"%H:%M:%S", &t);
                        rec.timeStr = timeBuf;
                        rec.isCopy = false;
                        rec.heightDots = 450;
                        g_printHistory.push_back(rec);
                    }
                    if (g_hMainWnd) PostMessageW(g_hMainWnd, WM_USER + 201, 0, 0);
                }).detach();
            } else if (wmId >= IDC_SVC_BTN_BASE && wmId < IDC_SVC_BTN_BASE + 6) { // Install service
                int idx = wmId - IDC_SVC_BTN_BASE;
                InstallPrintService(idx);
                MessageBoxW(hwnd, L"Installed Windows service printer successfully!", APP_NAME, MB_OK | MB_ICONINFORMATION);
            } else if (wmId >= IDC_SVC_BTN_BASE + 10 && wmId < IDC_SVC_BTN_BASE + 16) { // Remove service
                int idx = wmId - (IDC_SVC_BTN_BASE + 10);
                UninstallPrintService(idx);
                MessageBoxW(hwnd, L"Removed Windows service printer.", APP_NAME, MB_OK | MB_ICONINFORMATION);
            } else if (wmId == IDC_SVC_INSTALL_RECOMMENDED) {
                InstallPrintService(0);
                InstallPrintService(1);
                MessageBoxW(hwnd, L"Installed Recommended Services (FAST + QUALITY) into Windows!", APP_NAME, MB_OK | MB_ICONINFORMATION);
            } else if (wmId == IDC_SVC_INSTALL_ALL) {
                for (int i = 0; i < 6; i++) InstallPrintService(i);
                MessageBoxW(hwnd, L"Installed all 6 Print Services into Windows!", APP_NAME, MB_OK | MB_ICONINFORMATION);
            } else if (wmId == IDC_SVC_REMOVE_ALL) {
                for (int i = 0; i < 6; i++) UninstallPrintService(i);
                MessageBoxW(hwnd, L"Removed all Print Services from Windows.", APP_NAME, MB_OK | MB_ICONINFORMATION);
            } else if (wmId == IDC_HIST_REPRINT_KOPJE_BTN) {
                HWND hList = GetDlgItem(hwnd, IDC_HIST_LIST);
                int sel = (int)SendMessageW(hList, LB_GETCURSEL, 0, 0);
                if (sel >= 0 && sel < (int)g_printHistory.size()) {
                    auto targetRec = g_printHistory[sel];
                    if (!g_bConnected) {
                        const Strings* s = GetCurrentStrings();
                        ShowNotification(s->notify_rejected_title, s->notify_rejected_msg, NIIF_WARNING);
                        MessageBoxW(hwnd, s->notify_rejected_msg, APP_NAME, MB_OK | MB_ICONERROR);
                        return 0;
                    }
                    std::thread([targetRec]() {
                        // Stamp with KOPJE
                        std::vector<unsigned char> raster;
                        if (targetRec.filePath == L"Receipt Designer") {
                            raster = RasterizeReceiptDesigner(L"rudietaPOS", L"Attribution Copy", L"REPRINTED TRANSACTION", L"PAID", L"Valid copy", true, true, true);
                        } else {
                            raster = RasterizeImageFileAdvanced(targetRec.filePath, g_dither, g_darkness, false, false, true, true);
                        }
                        if (!raster.empty()) {
                            SendPrinterBytes(raster.data(), raster.size());
                            g_paperUsedM += 0.12f;
                            SaveSettings();

                            HistoryRecord newRec = targetRec;
                            newRec.isCopy = true;
                            newRec.title += L" [KOPJE]";
                            g_printHistory.push_back(newRec);
                        }
                        if (g_hMainWnd) PostMessageW(g_hMainWnd, WM_USER + 201, 0, 0);
                    }).detach();
                }
            } else if (wmId == IDC_HIST_CLEAR_BTN) {
                g_printHistory.clear();
                PostMessageW(hwnd, WM_USER + 201, 0, 0);
            } else if (wmId == IDC_SET_ROLL_RESET_BTN) {
                g_paperUsedM = 0.0f;
                SaveSettings();
                InvalidateRect(hwnd, NULL, TRUE);
                MessageBoxW(hwnd, L"Paper roll counter reset to 0.0m. New roll active!", APP_NAME, MB_OK | MB_ICONINFORMATION);
            } else if (wmId == IDC_SET_WIZARD_BTN) {
                ShowWizardWindow(hwnd);
            } else if (wmId == IDC_SET_LICENSES_BTN) {
                ShowLicensesDialog(hwnd);
            }
            return 0;
        }

        case WM_HSCROLL: {
            HWND hDarkness = GetDlgItem(hwnd, IDC_STUDIO_DARKNESS_SLIDER);
            if ((HWND)lParam == hDarkness) {
                g_darkness = (int)SendMessageW(hDarkness, TBM_GETPOS, 0, 0);
                SaveSettings();
                if (!g_selectedFilePath.empty()) {
                    std::thread([]() {
                        RasterizeImageFileAdvanced(g_selectedFilePath, g_dither, g_darkness, g_bRotate90, g_bInvert, false, true);
                        if (g_hMainWnd) InvalidateRect(g_hMainWnd, NULL, TRUE);
                    }).detach();
                }
            }
            return 0;
        }

        case WM_TRAYICON: {
            if (lParam == WM_RBUTTONUP) {
                POINT pt;
                GetCursorPos(&pt);
                HMENU hMenu = CreatePopupMenu();
                InsertMenuW(hMenu, 0, MF_BYPOSITION | MF_STRING, ID_TRAY_OPEN, L"Open rudietaPRINT");
                InsertMenuW(hMenu, 1, MF_BYPOSITION | MF_STRING, ID_TRAY_RESET_PAPER, L"Reset Paper Counter");
                InsertMenuW(hMenu, 2, MF_BYPOSITION | MF_SEPARATOR, 0, NULL);
                InsertMenuW(hMenu, 3, MF_BYPOSITION | MF_STRING, ID_TRAY_EXIT, L"Exit");
                SetForegroundWindow(hwnd);
                TrackPopupMenu(hMenu, TPM_RIGHTBUTTON, pt.x, pt.y, 0, hwnd, NULL);
                DestroyMenu(hMenu);
            } else if (lParam == WM_LBUTTONDBLCLK) {
                ShowWindow(hwnd, SW_SHOW);
                SetForegroundWindow(hwnd);
            }
            return 0;
        }

        case WM_SYSCOMMAND: {
            if ((wParam & 0xFFF0) == SC_MINIMIZE) {
                ShowWindow(hwnd, SW_HIDE);
                return 0;
            }
            break;
        }

        case WM_CLOSE: {
            ShowWindow(hwnd, SW_HIDE);
            return 0;
        }

        case WM_DESTROY: {
            g_bServerRunning = false;
            Shell_NotifyIconW(NIM_DELETE, &g_nid);
            DisconnectPrinter();
            PostQuitMessage(0);
            return 0;
        }
    }
    return DefWindowProcW(hwnd, msg, wParam, lParam);
}

int WINAPI wWinMain(HINSTANCE hInstance, HINSTANCE hPrevInstance, LPWSTR lpCmdLine, int nShowCmd) {
    WSADATA wsaData;
    if (WSAStartup(MAKEWORD(2, 2), &wsaData) != 0) return 1;

    Gdiplus::GdiplusStartupInput gdiplusStartupInput;
    ULONG_PTR gdiplusToken;
    Gdiplus::GdiplusStartup(&gdiplusToken, &gdiplusStartupInput, NULL);

    INITCOMMONCONTROLSEX icex = { sizeof(INITCOMMONCONTROLSEX), ICC_STANDARD_CLASSES | ICC_PROGRESS_CLASS | ICC_BAR_CLASSES };
    InitCommonControlsEx(&icex);

    LoadSettings();
    StartMultiServiceServer();

    WNDCLASSEXW wc = { sizeof(WNDCLASSEXW) };
    wc.lpfnWndProc = MainWndProc;
    wc.hInstance = hInstance;
    wc.lpszClassName = L"rudietaPRINT_Full_NativeClass";
    wc.hCursor = LoadCursorW(NULL, IDC_ARROW);
    wc.hIcon = LoadIconW(NULL, IDI_APPLICATION);
    wc.hbrBackground = (HBRUSH)(COLOR_WINDOW + 1);
    RegisterClassExW(&wc);

    HWND hwnd = CreateWindowExW(
        WS_EX_APPWINDOW,
        wc.lpszClassName,
        APP_NAME,
        WS_OVERLAPPED | WS_CAPTION | WS_SYSMENU | WS_MINIMIZEBOX | WS_CLIPCHILDREN,
        CW_USEDEFAULT, CW_USEDEFAULT, 1060, 680,
        NULL, NULL, hInstance, NULL);

    if (!hwnd) return 1;

    ShowWindow(hwnd, nShowCmd);
    UpdateWindow(hwnd);

    MSG msg;
    while (GetMessageW(&msg, NULL, 0, 0)) {
        TranslateMessage(&msg);
        DispatchMessageW(&msg);
    }

    if (g_pPreviewBitmap) {
        delete g_pPreviewBitmap;
        g_pPreviewBitmap = NULL;
    }

    Gdiplus::GdiplusShutdown(gdiplusToken);
    WSACleanup();
    return (int)msg.wParam;
}
