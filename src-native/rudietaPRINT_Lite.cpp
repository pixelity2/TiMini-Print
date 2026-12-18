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

#define APP_NAME L"rudietaPRINT Lite"
#define APP_VERSION L"1.0.0 (Lite)"
#define WM_TRAYICON (WM_USER + 101)
#define IDT_AUTOCONNECT 2001

enum ControlIDs {
    IDC_LANG_COMBO = 1001,
    IDC_THEME_BTN,
    IDC_DEVICE_COMBO,
    IDC_SCAN_BTN,
    IDC_CONNECT_BTN,
    IDC_FILE_EDIT,
    IDC_BROWSE_BTN,
    IDC_PRINT_BTN,
    IDC_METHOD_COMBO,
    IDC_CONTRAST_COMBO,
    IDC_DITHER_COMBO,
    IDC_ADVANCED_CHK,
    IDC_DARKNESS_SLIDER,
    IDC_PAPER_RESET_BTN,
    IDC_AUTOCONNECT_CHK,
    IDC_SERVICES_BTN,
    IDC_WIZARD_BTN,
    IDC_LICENSES_BTN,
    IDC_HISTORY_BTN,
    IDC_FEED_BTN,
    IDC_RETRACT_BTN,
    IDC_STATUS_LABEL,
    IDC_PAPER_METER_PROGRESS,
    IDC_PAPER_METER_LABEL,
    ID_TRAY_OPEN = 3001,
    ID_TRAY_RESET_PAPER,
    ID_TRAY_EXIT
};

enum LanguageCode {
    LANG_EN = 0,
    LANG_SQ,
    LANG_SR
};

struct Strings {
    const wchar_t* app_title;
    const wchar_t* btn_scan;
    const wchar_t* btn_connect;
    const wchar_t* btn_disconnect;
    const wchar_t* btn_print;
    const wchar_t* btn_feed;
    const wchar_t* btn_retract;
    const wchar_t* btn_browse;
    const wchar_t* btn_reset_paper;
    const wchar_t* btn_services;
    const wchar_t* btn_wizard;
    const wchar_t* btn_licenses;
    const wchar_t* btn_history;
    const wchar_t* lbl_language;
    const wchar_t* lbl_printer;
    const wchar_t* lbl_file;
    const wchar_t* lbl_method;
    const wchar_t* lbl_contrast;
    const wchar_t* lbl_dither;
    const wchar_t* lbl_darkness;
    const wchar_t* lbl_auto_connect;
    const wchar_t* lbl_advanced_mode;
    const wchar_t* lbl_paper_used;
    const wchar_t* status_idle;
    const wchar_t* status_connected;
    const wchar_t* status_disconnected;
    const wchar_t* status_connecting;
    const wchar_t* status_scanning;
    const wchar_t* status_printing;
    const wchar_t* notify_rejected_title;
    const wchar_t* notify_rejected_msg;
    const wchar_t* notify_disconnected;
    const wchar_t* notify_paper_refill;
    const wchar_t* notify_low_battery;
    const wchar_t* method_graphical;
    const wchar_t* method_ascii;
    const wchar_t* contrast_default;
    const wchar_t* contrast_high;
    const wchar_t* contrast_extreme;
    const wchar_t* contrast_ultra;
    const wchar_t* dither_clean;
    const wchar_t* dither_smooth;
    const wchar_t* dither_contrast;
    const wchar_t* dither_standard;
    const wchar_t* dither_fast;
    const wchar_t* dither_threshold;
    const wchar_t* kopje_watermark;
};

static const Strings STRINGS_EN = {
    L"rudietaPRINT Lite",
    L"Scan",
    L"Connect",
    L"Disconnect",
    L"PRINT",
    L"Feed Paper",
    L"Retract Paper",
    L"Browse...",
    L"🔄 Roll Refilled (Reset)",
    L"⚙️ Windows Print Services",
    L"🧙 Setup Wizard",
    L"Licenses",
    L"History",
    L"Language:",
    L"Printer:",
    L"Document / Image:",
    L"Print Method:",
    L"Contrast:",
    L"Dithering:",
    L"Darkness:",
    L"Auto-reconnect every 30s",
    L"Advanced mode",
    L"Paper Roll: %.2fm / %.1fm (%d%%)",
    L"Ready",
    L"Connected to printer",
    L"Disconnected",
    L"Connecting...",
    L"Scanning Bluetooth printers...",
    L"Printing...",
    L"Print Rejected!",
    L"Bluetooth printer is not connected. Connect printer first.",
    L"Printer disconnected from computer.",
    L"Paper roll is almost empty (%.1fm used)! Please refill.",
    L"Printer battery is low! Please charge.",
    L"Graphical (Best Quality)",
    L"ASCII (Text - Fast)",
    L"Default",
    L"High (Enhanced)",
    L"Extreme (Deep Black)",
    L"Ultra (Darkest)",
    L"Clean (Text & Invoices)",
    L"Smooth (Photos)",
    L"High Contrast (Barcodes)",
    L"Standard Grayscale",
    L"Pattern Fast (Bayer)",
    L"Pure Black & White (Receipts)",
    L"*** KOPJE / COPY / KOPIJA ***"
};

static const Strings STRINGS_SQ = {
    L"rudietaPRINT Lite",
    L"Kërko",
    L"Lidhu",
    L"Shkëputu",
    L"PRINTO",
    L"Nxirr Letër",
    L"Kthe Letër",
    L"Zgjidh...",
    L"🔄 Vendosa Letër të Re",
    L"⚙️ Shërbimet e Printimit",
    L"🧙 Konfigurimi Fillestar",
    L"Licencat",
    L"Historiku",
    L"Gjuha:",
    L"Printeri:",
    L"Dokumenti / Foto:",
    L"Metoda e Printimit:",
    L"Kontrasti:",
    L"Hijezimi (Dithering):",
    L"Errësira:",
    L"Rilidhu automatikisht çdo 30s",
    L"Modi i Avancuar",
    L"Letra: %.2fm / %.1fm (%d%%)",
    L"Gati",
    L"I lidhur me printerin",
    L"I shkëputur",
    L"Duke u lidhur...",
    L"Duke kërkuar printera...",
    L"Duke printuar...",
    L"Printimi u Refuzua!",
    L"Printeri Bluetooth nuk është i lidhur. Lidhni printerin fillimisht.",
    L"Printeri u shkëput nga kompjuteri.",
    L"Roloja e letrës po mbaron (%.1fm të përdorura)! Ndërroni letrën.",
    L"Bateria e printerit është e ulët! Ju lutem karikoni.",
    L"Grafike (Kualitet Maksimal)",
    L"ASCII (Tekst Direkt - Shpejtë)",
    L"Standard",
    L"I Lartë (I Theksuar)",
    L"Ekstrem (I Zi i Thellë)",
    L"Ultra (Maksimal)",
    L"E Qartë (Tekst & Fatura)",
    L"E Butë (Foto & Hije)",
    L"Kontrast i Lartë (Barkode)",
    L"Standarde",
    L"E Shpejtë (Bayer)",
    L"E Zezë e Pastër (Fatura)",
    L"*** KOPJE / COPY / KOPIJA ***"
};

static const Strings STRINGS_SR = {
    L"rudietaPRINT Lite",
    L"Skeniraj",
    L"Poveži se",
    L"Prekini vezu",
    L"ŠTAMPAJ",
    L"Izbaci Papir",
    L"Uvuci Papir",
    L"Izaberi...",
    L"🔄 Novi Papir (Reset)",
    L"⚙️ Servisi Štampe",
    L"🧙 Čarobnjak Podešavanja",
    L"Licence",
    L"Istorija",
    L"Jezik:",
    L"Štampač:",
    L"Dokument / Slika:",
    L"Metod Štampe:",
    L"Kontrast:",
    L"Nijansiranje:",
    L"Zatamnjenje:",
    L"Automatsko povezivanje na 30s",
    L"Napredni režim",
    L"Papir: %.2fm / %.1fm (%d%%)",
    L"Spremno",
    L"Povezan sa štampačem",
    L"Prekinuto",
    L"Povezivanje...",
    L"Skeniranje štampača...",
    L"Štampanje...",
    L"Štampa Odbijena!",
    L"Bluetooth štampač nije povezan. Prvo povežite štampač.",
    L"Štampač je isključen sa računara.",
    L"Rolna papira je skoro prazna (%.1fm iskorišćeno)!",
    L"Baterija štampača je pri kraju!",
    L"Grafički (Najbolji kvalitet)",
    L"ASCII (Brzi tekst)",
    L"Standardno",
    L"Visok Kontrast",
    L"Ekstremno Crno",
    L"Ultra Tamno",
    L"Čisto (Tekst i računi)",
    L"Glatko (Fotografije)",
    L"Visok Kontrast (Barkodovi)",
    L"Standardno",
    L"Brzo (Bayer)",
    L"Čisto Crno-Belo",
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
};

struct HistoryRecord {
    std::wstring title;
    std::wstring filePath;
    std::wstring dateStr;
    bool isCopy;
};

static HWND g_hMainWnd = NULL;
static LanguageCode g_currentLang = LANG_EN;
static bool g_bDarkMode = true;
static bool g_bAdvancedMode = false;
static bool g_bAutoConnect = true;
static int g_darkness = 5;
static std::wstring g_method = L"graphical";
static std::wstring g_contrast = L"default";
static std::wstring g_dither = L"atkinson";
static float g_paperUsedM = 0.0f;
static float g_paperLimitM = 4.5f;

static std::vector<BluetoothDeviceInfo> g_discoveredPrinters;
static std::vector<HistoryRecord> g_printHistory;
static std::atomic<bool> g_bConnected(false);
static SOCKET g_printerSocket = INVALID_SOCKET;
static std::wstring g_connectedDeviceName = L"";
static BTH_ADDR g_connectedDeviceAddr = 0;
static std::mutex g_printerMutex;

// Saved Bluetooth Device State for instant connection
static std::wstring g_savedDeviceAddressStr = L"";
static std::wstring g_savedDeviceName = L"SC05-3AEC";
static BTH_ADDR g_savedDeviceAddr = 0;

static NOTIFYICONDATAW g_nid = { 0 };
static HBRUSH g_hBgBrush = NULL;
static HBRUSH g_hCardBrush = NULL;
static HBRUSH g_hInputBrush = NULL;
static HFONT g_hFontNormal = NULL;
static HFONT g_hFontBold = NULL;
static HFONT g_hFontTitle = NULL;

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
    // 1. %LOCALAPPDATA%\rudietaPRINT\settings_lite.ini
    if (SUCCEEDED(SHGetFolderPathW(NULL, CSIDL_LOCAL_APPDATA, NULL, 0, path))) {
        std::wstring p0 = std::wstring(path) + L"\\rudietaPRINT\\settings_lite.ini";
        if (GetFileAttributesW(p0.c_str()) != INVALID_FILE_ATTRIBUTES) return p0;
        // 2. %LOCALAPPDATA%\rudietaPRINT\settings.ini
        std::wstring p1 = std::wstring(path) + L"\\rudietaPRINT\\settings.ini";
        if (GetFileAttributesW(p1.c_str()) != INVALID_FILE_ATTRIBUTES) return p1;
        // 3. %LOCALAPPDATA%\TiMini-Print\settings.ini (user config with EC:3A:BF:6A:E6:44)
        std::wstring p2 = std::wstring(path) + L"\\TiMini-Print\\settings.ini";
        if (GetFileAttributesW(p2.c_str()) != INVALID_FILE_ATTRIBUTES) return p2;
    }
    // 4. %APPDATA%\rudietaPRINT\settings_lite.ini
    if (SUCCEEDED(SHGetFolderPathW(NULL, CSIDL_APPDATA, NULL, 0, path))) {
        std::wstring p3 = std::wstring(path) + L"\\rudietaPRINT\\settings_lite.ini";
        if (GetFileAttributesW(p3.c_str()) != INVALID_FILE_ATTRIBUTES) return p3;
    }
    // Default to %LOCALAPPDATA%\rudietaPRINT\settings_lite.ini
    if (SUCCEEDED(SHGetFolderPathW(NULL, CSIDL_LOCAL_APPDATA, NULL, 0, path))) {
        std::wstring dir = std::wstring(path) + L"\\rudietaPRINT";
        CreateDirectoryW(dir.c_str(), NULL);
        return dir + L"\\settings_lite.ini";
    }
    return L"settings_lite.ini";
}

void LoadSettings() {
    std::wstring ini = ResolveSettingsPath();
    g_currentLang = (LanguageCode)GetPrivateProfileIntW(L"Interface", L"language", 0, ini.c_str());
    g_bDarkMode = GetPrivateProfileIntW(L"Interface", L"dark_mode", 1, ini.c_str()) != 0;
    g_bAdvancedMode = GetPrivateProfileIntW(L"Printing", L"advanced_mode", 0, ini.c_str()) != 0;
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
        g_discoveredPrinters.push_back(dev);
    }
}

void SaveSettings() {
    std::wstring ini = ResolveSettingsPath();
    WritePrivateProfileStringW(L"Interface", L"language", std::to_wstring(g_currentLang).c_str(), ini.c_str());
    WritePrivateProfileStringW(L"Interface", L"dark_mode", g_bDarkMode ? L"1" : L"0", ini.c_str());
    WritePrivateProfileStringW(L"Printing", L"advanced_mode", g_bAdvancedMode ? L"1" : L"0", ini.c_str());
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

void ScanBluetoothPrinters(bool issueInquiry = false) {
    std::vector<BluetoothDeviceInfo> devices;

    if (g_savedDeviceAddr != 0) {
        BluetoothDeviceInfo dev;
        dev.name = g_savedDeviceName;
        dev.address = g_savedDeviceAddr;
        dev.addressStr = g_savedDeviceAddressStr;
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

    DWORD timeout = 2500;
    setsockopt(s, SOL_SOCKET, SO_RCVTIMEO, (const char*)&timeout, sizeof(timeout));
    setsockopt(s, SOL_SOCKET, SO_SNDTIMEO, (const char*)&timeout, sizeof(timeout));

    SOCKADDR_BTH sa = { 0 };
    sa.addressFamily = AF_BTH;
    sa.btAddr = address;
    sa.port = 1;

    int res = connect(s, (SOCKADDR*)&sa, sizeof(sa));
    if (res == SOCKET_ERROR) {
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

std::vector<unsigned char> RasterizeImageFile(const std::wstring& filePath, const std::wstring& ditherMode, int darkness) {
    std::vector<unsigned char> rasterPayload;
    Gdiplus::Bitmap* bmp = Gdiplus::Bitmap::FromFile(filePath.c_str());
    if (!bmp || bmp->GetLastStatus() != Gdiplus::Ok) {
        delete bmp;
        return rasterPayload;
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

    Gdiplus::Bitmap resized(targetWidth, targetHeight, PixelFormat32bppARGB);
    {
        Gdiplus::Graphics g(&resized);
        g.SetInterpolationMode(Gdiplus::InterpolationModeHighQualityBicubic);
        g.DrawImage(bmp, 0, 0, targetWidth, targetHeight);
    }
    delete bmp;

    std::vector<int> gray(targetWidth * targetHeight, 0);
    Gdiplus::BitmapData bmpData;
    Gdiplus::Rect rect(0, 0, targetWidth, targetHeight);
    if (resized.LockBits(&rect, Gdiplus::ImageLockModeRead, PixelFormat32bppARGB, &bmpData) == Gdiplus::Ok) {
        unsigned char* pixels = (unsigned char*)bmpData.Scan0;
        int stride = bmpData.Stride;
        float darkFactor = 1.0f - (float)(darkness - 3) * 0.12f;
        if (darkFactor < 0.4f) darkFactor = 0.4f;

        for (int y = 0; y < targetHeight; y++) {
            unsigned char* row = pixels + y * stride;
            for (int x = 0; x < targetWidth; x++) {
                unsigned char b = row[x * 4 + 0];
                unsigned char g_val = row[x * 4 + 1];
                unsigned char r = row[x * 4 + 2];
                int luma = (int)(0.299f * r + 0.587f * g_val + 0.114f * b);
                luma = (int)(luma * darkFactor);
                if (luma < 0) luma = 0;
                if (luma > 255) luma = 255;
                gray[y * targetWidth + x] = luma;
            }
        }
        resized.UnlockBits(&bmpData);
    }

    std::vector<unsigned char> monoBits;
    if (ditherMode == L"threshold") {
        DitherThreshold(gray, targetWidth, targetHeight, 128, monoBits);
    } else {
        DitherAtkinson(gray, targetWidth, targetHeight, monoBits);
    }

    int xBytes = targetWidth / 8;
    rasterPayload.push_back(0x1D);
    rasterPayload.push_back(0x76);
    rasterPayload.push_back(0x30);
    rasterPayload.push_back(0x00);
    rasterPayload.push_back((unsigned char)(xBytes & 0xFF));
    rasterPayload.push_back((unsigned char)((xBytes >> 8) & 0xFF));
    rasterPayload.push_back((unsigned char)(targetHeight & 0xFF));
    rasterPayload.push_back((unsigned char)((targetHeight >> 8) & 0xFF));
    rasterPayload.insert(rasterPayload.end(), monoBits.begin(), monoBits.end());

    rasterPayload.push_back(0x1B);
    rasterPayload.push_back(0x64);
    rasterPayload.push_back(0x04);

    return rasterPayload;
}

static std::atomic<bool> g_bServerRunning(true);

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

            auto raster = RasterizeImageFile(tempFile, svc.image_mode, svc.darkness);
            if (!raster.empty()) {
                SendPrinterBytes(raster.data(), raster.size());
            }
            DeleteFileW(tempFile);
        }
    }

    g_paperUsedM += 0.12f;
    SaveSettings();

    if (g_hMainWnd) {
        PostMessageW(g_hMainWnd, WM_USER + 201, 0, 0);
    }

    if (g_paperUsedM >= g_paperLimitM) {
        const Strings* s = GetCurrentStrings();
        wchar_t refillMsg[256];
        swprintf_s(refillMsg, s->notify_paper_refill, g_paperUsedM);
        ShowNotification(s->app_title, refillMsg, NIIF_WARNING);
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

LRESULT CALLBACK ServicesWndProc(HWND hwnd, UINT msg, WPARAM wParam, LPARAM lParam) {
    switch (msg) {
        case WM_CREATE: {
            BOOL dark = g_bDarkMode;
            DwmSetWindowAttribute(hwnd, 20, &dark, sizeof(dark));
            DwmSetWindowAttribute(hwnd, 19, &dark, sizeof(dark));

            CreateWindowExW(0, WC_STATICW, L"Windows Print Services (Dialog Queues)", WS_CHILD | WS_VISIBLE, 15, 12, 500, 24, hwnd, NULL, NULL, NULL);
            CreateWindowExW(0, WC_STATICW, L"Install preconfigured Windows printers (Ports 9100-9105) for 1-click Ctrl+P printing in POS & system dialogs.", WS_CHILD | WS_VISIBLE, 15, 36, 680, 20, hwnd, NULL, NULL, NULL);

            for (int i = 0; i < 6; i++) {
                int y = 68 + i * 48;
                wchar_t titleBuf[128];
                swprintf_s(titleBuf, L"%s (Port %d)", SERVICES_LIST[i].name, SERVICES_LIST[i].port);
                CreateWindowExW(0, WC_STATICW, titleBuf, WS_CHILD | WS_VISIBLE, 15, y, 480, 20, hwnd, NULL, NULL, NULL);

                CreateWindowExW(0, WC_BUTTONW, L"Install to Windows", WS_CHILD | WS_VISIBLE | BS_PUSHBUTTON,
                    500, y - 2, 130, 26, hwnd, (HMENU)(INT_PTR)(100 + i), NULL, NULL);
                CreateWindowExW(0, WC_BUTTONW, L"Remove", WS_CHILD | WS_VISIBLE | BS_PUSHBUTTON,
                    640, y - 2, 80, 26, hwnd, (HMENU)(INT_PTR)(200 + i), NULL, NULL);
            }

            CreateWindowExW(0, WC_BUTTONW, L"Install All Recommended", WS_CHILD | WS_VISIBLE | BS_PUSHBUTTON,
                15, 365, 180, 30, hwnd, (HMENU)301, NULL, NULL);
            CreateWindowExW(0, WC_BUTTONW, L"Install All 6 Services", WS_CHILD | WS_VISIBLE | BS_PUSHBUTTON,
                205, 365, 160, 30, hwnd, (HMENU)302, NULL, NULL);
            CreateWindowExW(0, WC_BUTTONW, L"Remove All", WS_CHILD | WS_VISIBLE | BS_PUSHBUTTON,
                375, 365, 110, 30, hwnd, (HMENU)303, NULL, NULL);
            CreateWindowExW(0, WC_BUTTONW, L"Close", WS_CHILD | WS_VISIBLE | BS_PUSHBUTTON,
                640, 365, 80, 30, hwnd, (HMENU)IDCANCEL, NULL, NULL);
            return 0;
        }

        case WM_CTLCOLORSTATIC:
        case WM_CTLCOLORDLG: {
            HDC hdc = (HDC)wParam;
            if (g_bDarkMode) {
                SetTextColor(hdc, RGB(241, 245, 249));
                SetBkColor(hdc, RGB(19, 21, 31));
                return (LRESULT)g_hBgBrush;
            }
            break;
        }

        case WM_COMMAND: {
            int wmId = LOWORD(wParam);
            if (wmId >= 100 && wmId < 106) {
                int idx = wmId - 100;
                InstallPrintService(idx);
                MessageBoxW(hwnd, L"Installed service printer into Windows successfully!", APP_NAME, MB_OK | MB_ICONINFORMATION);
            } else if (wmId >= 200 && wmId < 206) {
                int idx = wmId - 200;
                UninstallPrintService(idx);
                MessageBoxW(hwnd, L"Removed service printer from Windows.", APP_NAME, MB_OK | MB_ICONINFORMATION);
            } else if (wmId == 301) { // Install Recommended
                InstallPrintService(0); // Fast
                InstallPrintService(1); // Quality
                MessageBoxW(hwnd, L"Installed recommended receipt services (FAST + QUALITY) into Windows!", APP_NAME, MB_OK | MB_ICONINFORMATION);
            } else if (wmId == 302) { // Install All
                for (int i = 0; i < 6; i++) InstallPrintService(i);
                MessageBoxW(hwnd, L"Installed all 6 service printers into Windows!", APP_NAME, MB_OK | MB_ICONINFORMATION);
            } else if (wmId == 303) { // Remove All
                for (int i = 0; i < 6; i++) UninstallPrintService(i);
                MessageBoxW(hwnd, L"Removed all service printers from Windows.", APP_NAME, MB_OK | MB_ICONINFORMATION);
            } else if (wmId == IDCANCEL) {
                DestroyWindow(hwnd);
            }
            return 0;
        }
    }
    return DefWindowProcW(hwnd, msg, wParam, lParam);
}

void ShowServicesWindow(HWND hParent) {
    WNDCLASSEXW wc = { sizeof(WNDCLASSEXW) };
    wc.lpfnWndProc = ServicesWndProc;
    wc.hInstance = GetModuleHandleW(NULL);
    wc.lpszClassName = L"rudietaPRINT_Lite_ServicesClass";
    wc.hCursor = LoadCursorW(NULL, IDC_ARROW);
    wc.hbrBackground = (HBRUSH)(COLOR_WINDOW + 1);
    RegisterClassExW(&wc);

    HWND hDlg = CreateWindowExW(WS_EX_DLGMODALFRAME, wc.lpszClassName, L"Windows Print Services",
        WS_POPUP | WS_CAPTION | WS_SYSMENU, 200, 200, 755, 450, hParent, NULL, wc.hInstance, NULL);
    ShowWindow(hDlg, SW_SHOW);
}

void ShowWizardWindow(HWND hParent) {
    const wchar_t* wizMsg =
        L"Welcome to rudietaPRINT Lite Setup Wizard!\n\n"
        L"1. Ensure your 58mm thermal printer is powered ON.\n"
        L"2. Click 'Scan' and then 'Connect' to pair via Bluetooth.\n"
        L"3. Verify that thermal paper roll is loaded in the printer.\n"
        L"4. Click 'Windows Print Services' to install 1-click Ctrl+P printing for rudietaPOS, Word, and system apps.\n\n"
        L"Would you like to install the recommended Windows receipt print services now?";
    if (MessageBoxW(hParent, wizMsg, L"rudietaPRINT Lite - Setup Wizard", MB_YESNO | MB_ICONQUESTION) == IDYES) {
        InstallPrintService(0); // Receipt FAST
        InstallPrintService(1); // Receipt QUALITY
        MessageBoxW(hParent, L"Recommended Windows print services installed successfully!", APP_NAME, MB_OK | MB_ICONINFORMATION);
    }
}

void ShowHistoryWindow(HWND hParent) {
    wchar_t histBuf[2048] = L"Recent Print Jobs:\n\n";
    if (g_printHistory.empty()) {
        wcscat_s(histBuf, L"No print jobs recorded in this session yet.\nAll printed jobs will appear here and can be reprinted as KOPJE.");
    } else {
        for (const auto& rec : g_printHistory) {
            wcscat_s(histBuf, rec.title.c_str());
            wcscat_s(histBuf, L" [");
            wcscat_s(histBuf, rec.dateStr.c_str());
            wcscat_s(histBuf, rec.isCopy ? L"] (KOPJE)\n" : L"] (Original)\n");
        }
    }
    MessageBoxW(hParent, histBuf, L"rudietaPRINT Lite - Printing History", MB_OK | MB_ICONINFORMATION);
}

void ShowLicensesDialog(HWND hParent) {
    const wchar_t* licMsg =
        L"rudietaPRINT Lite\n"
        L"Modified by Rudieta eServices L.L.C., made for rudietaPOS.\n"
        L"Original creator: Daniel Banecki (TiMini-Print).\n\n"
        L"Licensed under the Apache License, Version 2.0 (the \"License\");\n"
        L"you may not use this file except in compliance with the License.\n"
        L"You may obtain a copy of the License at:\n\n"
        L"    http://www.apache.org/licenses/LICENSE-2.0\n\n"
        L"Unless required by applicable law or agreed to in writing, software\n"
        L"distributed under the License is distributed on an \"AS IS\" BASIS,\n"
        L"WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.";
    MessageBoxW(hParent, licMsg, L"rudietaPRINT Lite Licenses & Attribution", MB_OK | MB_ICONINFORMATION);
}

void UpdateUIStrings(HWND hwnd) {
    const Strings* s = GetCurrentStrings();
    SetWindowTextW(hwnd, s->app_title);
    SetDlgItemTextW(hwnd, IDC_SCAN_BTN, s->btn_scan);
    SetDlgItemTextW(hwnd, IDC_CONNECT_BTN, g_bConnected ? s->btn_disconnect : s->btn_connect);
    SetDlgItemTextW(hwnd, IDC_PRINT_BTN, s->btn_print);
    SetDlgItemTextW(hwnd, IDC_FEED_BTN, s->btn_feed);
    SetDlgItemTextW(hwnd, IDC_RETRACT_BTN, s->btn_retract);
    SetDlgItemTextW(hwnd, IDC_BROWSE_BTN, s->btn_browse);
    SetDlgItemTextW(hwnd, IDC_PAPER_RESET_BTN, s->btn_reset_paper);
    SetDlgItemTextW(hwnd, IDC_SERVICES_BTN, s->btn_services);
    SetDlgItemTextW(hwnd, IDC_WIZARD_BTN, s->btn_wizard);
    SetDlgItemTextW(hwnd, IDC_LICENSES_BTN, s->btn_licenses);
    SetDlgItemTextW(hwnd, IDC_HISTORY_BTN, s->btn_history);
    SetDlgItemTextW(hwnd, IDC_ADVANCED_CHK, s->lbl_advanced_mode);
    SetDlgItemTextW(hwnd, IDC_AUTOCONNECT_CHK, s->lbl_auto_connect);

    wchar_t meterBuf[128];
    int pct = (int)((g_paperUsedM / (g_paperLimitM > 0.01f ? g_paperLimitM : 0.1f)) * 100.0f);
    if (pct > 100) pct = 100;
    swprintf_s(meterBuf, s->lbl_paper_used, g_paperUsedM, g_paperLimitM, pct);
    SetDlgItemTextW(hwnd, IDC_PAPER_METER_LABEL, meterBuf);
    SendDlgItemMessageW(hwnd, IDC_PAPER_METER_PROGRESS, PBM_SETPOS, pct, 0);

    HWND hDither = GetDlgItem(hwnd, IDC_DITHER_COMBO);
    SendMessageW(hDither, CB_RESETCONTENT, 0, 0);
    if (g_bAdvancedMode) {
        SendMessageW(hDither, CB_ADDSTRING, 0, (LPARAM)L"Atkinson");
        SendMessageW(hDither, CB_ADDSTRING, 0, (LPARAM)L"Floyd-Steinberg");
        SendMessageW(hDither, CB_ADDSTRING, 0, (LPARAM)L"Bayer 8x8");
        SendMessageW(hDither, CB_ADDSTRING, 0, (LPARAM)L"Threshold");
    } else {
        SendMessageW(hDither, CB_ADDSTRING, 0, (LPARAM)s->dither_clean);
        SendMessageW(hDither, CB_ADDSTRING, 0, (LPARAM)s->dither_smooth);
        SendMessageW(hDither, CB_ADDSTRING, 0, (LPARAM)s->dither_contrast);
        SendMessageW(hDither, CB_ADDSTRING, 0, (LPARAM)s->dither_threshold);
    }
    SendMessageW(hDither, CB_SETCURSEL, 0, 0);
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

    bool isConnect = (id == IDC_CONNECT_BTN);
    bool isDisconnect = (isConnect && g_bConnected.load());
    bool isPrint = (id == IDC_PRINT_BTN);

    Gdiplus::Color bgNormal, bgHover, borderColor, textColor;
    if (isDisconnect) {
        bgNormal = Gdiplus::Color(255, 220, 38, 38);      // Red #dc2626
        bgHover = Gdiplus::Color(255, 185, 28, 28);       // #b91c1c
        borderColor = Gdiplus::Color(255, 239, 68, 68);
        textColor = Gdiplus::Color(255, 255, 255, 255);
    } else if (isPrint || (isConnect && !g_bConnected.load())) {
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

    // Fill parent background to clean edges
    Gdiplus::Color parentBg = g_bDarkMode ? Gdiplus::Color(255, 19, 21, 31) : Gdiplus::Color(255, 243, 244, 246);
    Gdiplus::SolidBrush brParent(parentBg);
    g.FillRectangle(&brParent, 0, 0, w, h);

    // Rounded rectangle path
    Gdiplus::GraphicsPath path;
    int r = 5;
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

    // Button text
    wchar_t text[128] = { 0 };
    GetWindowTextW(pDIS->hwndItem, text, 128);

    Gdiplus::FontFamily ffSegoe(L"Segoe UI");
    bool isBold = (isPrint || isConnect);
    Gdiplus::Font font(&ffSegoe, isPrint ? 10.5f : 9.0f, isBold ? Gdiplus::FontStyleBold : Gdiplus::FontStyleRegular, Gdiplus::UnitPoint);
    Gdiplus::SolidBrush brText(textColor);

    Gdiplus::StringFormat fmt;
    fmt.SetAlignment(Gdiplus::StringAlignmentCenter);
    fmt.SetLineAlignment(Gdiplus::StringAlignmentCenter);

    Gdiplus::RectF rectF(0, 0, (Gdiplus::REAL)w, (Gdiplus::REAL)h);
    g.DrawString(text, -1, &font, rectF, &fmt, &brText);
}

void CreateMainUI(HWND hwnd) {
    HINSTANCE hInst = (HINSTANCE)GetWindowLongPtrW(hwnd, GWLP_HINSTANCE);

    HWND hLang = CreateWindowExW(0, WC_COMBOBOXW, L"", WS_CHILD | WS_VISIBLE | CBS_DROPDOWNLIST,
        480, 15, 180, 140, hwnd, (HMENU)IDC_LANG_COMBO, hInst, NULL);
    SendMessageW(hLang, CB_ADDSTRING, 0, (LPARAM)L"English");
    SendMessageW(hLang, CB_ADDSTRING, 0, (LPARAM)L"Shqip (Albanian)");
    SendMessageW(hLang, CB_ADDSTRING, 0, (LPARAM)L"Srpski (Serbian)");
    SendMessageW(hLang, CB_SETCURSEL, g_currentLang, 0);

    CreateWindowExW(0, WC_BUTTONW, g_bDarkMode ? L"☀️ Light" : L"🌙 Dark", WS_CHILD | WS_VISIBLE | BS_OWNERDRAW,
        670, 14, 100, 28, hwnd, (HMENU)IDC_THEME_BTN, hInst, NULL);

    CreateWindowExW(0, WC_STATICW, L"Printer:", WS_CHILD | WS_VISIBLE, 20, 60, 80, 20, hwnd, NULL, hInst, NULL);
    CreateWindowExW(0, WC_COMBOBOXW, L"", WS_CHILD | WS_VISIBLE | CBS_DROPDOWNLIST,
        100, 58, 460, 200, hwnd, (HMENU)IDC_DEVICE_COMBO, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"Scan", WS_CHILD | WS_VISIBLE | BS_OWNERDRAW,
        570, 57, 90, 28, hwnd, (HMENU)IDC_SCAN_BTN, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"Connect", WS_CHILD | WS_VISIBLE | BS_OWNERDRAW,
        670, 57, 100, 28, hwnd, (HMENU)IDC_CONNECT_BTN, hInst, NULL);

    CreateWindowExW(0, WC_STATICW, L"File:", WS_CHILD | WS_VISIBLE, 20, 105, 80, 20, hwnd, NULL, hInst, NULL);
    CreateWindowExW(WS_EX_CLIENTEDGE, WC_EDITW, L"", WS_CHILD | WS_VISIBLE | ES_AUTOHSCROLL,
        100, 103, 460, 26, hwnd, (HMENU)IDC_FILE_EDIT, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"Browse...", WS_CHILD | WS_VISIBLE | BS_OWNERDRAW,
        570, 102, 90, 28, hwnd, (HMENU)IDC_BROWSE_BTN, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"PRINT", WS_CHILD | WS_VISIBLE | BS_OWNERDRAW,
        670, 102, 100, 28, hwnd, (HMENU)IDC_PRINT_BTN, hInst, NULL);

    CreateWindowExW(0, WC_STATICW, L"Method:", WS_CHILD | WS_VISIBLE, 20, 150, 75, 20, hwnd, NULL, hInst, NULL);
    HWND hMethod = CreateWindowExW(0, WC_COMBOBOXW, L"", WS_CHILD | WS_VISIBLE | CBS_DROPDOWNLIST,
        100, 148, 200, 120, hwnd, (HMENU)IDC_METHOD_COMBO, hInst, NULL);
    SendMessageW(hMethod, CB_ADDSTRING, 0, (LPARAM)L"Graphical (Best Quality)");
    SendMessageW(hMethod, CB_ADDSTRING, 0, (LPARAM)L"ASCII (Text - Fast)");
    SendMessageW(hMethod, CB_SETCURSEL, 0, 0);

    CreateWindowExW(0, WC_STATICW, L"Contrast:", WS_CHILD | WS_VISIBLE, 320, 150, 75, 20, hwnd, NULL, hInst, NULL);
    HWND hContrast = CreateWindowExW(0, WC_COMBOBOXW, L"", WS_CHILD | WS_VISIBLE | CBS_DROPDOWNLIST,
        400, 148, 160, 120, hwnd, (HMENU)IDC_CONTRAST_COMBO, hInst, NULL);
    SendMessageW(hContrast, CB_ADDSTRING, 0, (LPARAM)L"Default");
    SendMessageW(hContrast, CB_ADDSTRING, 0, (LPARAM)L"High");
    SendMessageW(hContrast, CB_ADDSTRING, 0, (LPARAM)L"Extreme");
    SendMessageW(hContrast, CB_ADDSTRING, 0, (LPARAM)L"Ultra");
    SendMessageW(hContrast, CB_SETCURSEL, 0, 0);

    CreateWindowExW(0, WC_STATICW, L"Dithering:", WS_CHILD | WS_VISIBLE, 20, 195, 75, 20, hwnd, NULL, hInst, NULL);
    CreateWindowExW(0, WC_COMBOBOXW, L"", WS_CHILD | WS_VISIBLE | CBS_DROPDOWNLIST,
        100, 193, 200, 140, hwnd, (HMENU)IDC_DITHER_COMBO, hInst, NULL);

    CreateWindowExW(0, WC_BUTTONW, L"Advanced mode", WS_CHILD | WS_VISIBLE | BS_AUTOCHECKBOX,
        320, 195, 140, 20, hwnd, (HMENU)IDC_ADVANCED_CHK, hInst, NULL);

    CreateWindowExW(0, WC_BUTTONW, L"Auto-reconnect every 30s", WS_CHILD | WS_VISIBLE | BS_AUTOCHECKBOX,
        480, 195, 200, 20, hwnd, (HMENU)IDC_AUTOCONNECT_CHK, hInst, NULL);
    CheckDlgButton(hwnd, IDC_AUTOCONNECT_CHK, g_bAutoConnect ? BST_CHECKED : BST_UNCHECKED);

    CreateWindowExW(0, WC_STATICW, L"Paper Roll Monitor:", WS_CHILD | WS_VISIBLE, 20, 240, 300, 20, hwnd, (HMENU)IDC_PAPER_METER_LABEL, hInst, NULL);
    CreateWindowExW(0, PROGRESS_CLASSW, L"", WS_CHILD | WS_VISIBLE | PBS_SMOOTH,
        20, 265, 450, 18, hwnd, (HMENU)IDC_PAPER_METER_PROGRESS, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"🔄 Roll Refilled (Reset)", WS_CHILD | WS_VISIBLE | BS_OWNERDRAW,
        480, 262, 180, 26, hwnd, (HMENU)IDC_PAPER_RESET_BTN, hInst, NULL);

    CreateWindowExW(0, WC_BUTTONW, L"Feed Paper", WS_CHILD | WS_VISIBLE | BS_OWNERDRAW,
        20, 310, 120, 32, hwnd, (HMENU)IDC_FEED_BTN, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"Retract Paper", WS_CHILD | WS_VISIBLE | BS_OWNERDRAW,
        150, 310, 120, 32, hwnd, (HMENU)IDC_RETRACT_BTN, hInst, NULL);

    CreateWindowExW(0, WC_BUTTONW, L"⚙️ Windows Print Services", WS_CHILD | WS_VISIBLE | BS_OWNERDRAW,
        290, 310, 200, 32, hwnd, (HMENU)IDC_SERVICES_BTN, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"🧙 Setup Wizard", WS_CHILD | WS_VISIBLE | BS_OWNERDRAW,
        500, 310, 140, 32, hwnd, (HMENU)IDC_WIZARD_BTN, hInst, NULL);

    CreateWindowExW(0, WC_STATICW, L"Status: Ready", WS_CHILD | WS_VISIBLE, 20, 365, 400, 20, hwnd, (HMENU)IDC_STATUS_LABEL, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"Licenses", WS_CHILD | WS_VISIBLE | BS_OWNERDRAW,
        600, 362, 80, 26, hwnd, (HMENU)IDC_LICENSES_BTN, hInst, NULL);
    CreateWindowExW(0, WC_BUTTONW, L"History", WS_CHILD | WS_VISIBLE | BS_OWNERDRAW,
        690, 362, 80, 26, hwnd, (HMENU)IDC_HISTORY_BTN, hInst, NULL);

    HWND hChild = GetWindow(hwnd, GW_CHILD);
    while (hChild) {
        SendMessageW(hChild, WM_SETFONT, (WPARAM)g_hFontNormal, TRUE);
        hChild = GetWindow(hChild, GW_HWNDNEXT);
    }

    UpdateUIStrings(hwnd);
}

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

            g_hBgBrush = CreateSolidBrush(g_bDarkMode ? RGB(19, 21, 31) : RGB(243, 244, 246));
            g_hCardBrush = CreateSolidBrush(g_bDarkMode ? RGB(28, 31, 46) : RGB(255, 255, 255));
            g_hInputBrush = CreateSolidBrush(g_bDarkMode ? RGB(35, 39, 56) : RGB(241, 245, 249));

            CreateMainUI(hwnd);

            g_nid.cbSize = sizeof(NOTIFYICONDATAW);
            g_nid.hWnd = hwnd;
            g_nid.uID = 1;
            g_nid.uFlags = NIF_MESSAGE | NIF_ICON | NIF_TIP;
            g_nid.uCallbackMessage = WM_TRAYICON;
            g_nid.hIcon = LoadIconW(NULL, IDI_APPLICATION);
            wcsncpy_s(g_nid.szTip, APP_NAME, 63);
            Shell_NotifyIconW(NIM_ADD, &g_nid);

            SetTimer(hwnd, IDT_AUTOCONNECT, 10000, NULL);

            // Populate combo immediately with saved printer
            PostMessageW(hwnd, WM_USER + 202, 0, 0);

            // Instant connect to saved printer on launch!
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

        case WM_DROPFILES: {
            HDROP hDrop = (HDROP)wParam;
            wchar_t droppedPath[MAX_PATH];
            if (DragQueryFileW(hDrop, 0, droppedPath, MAX_PATH)) {
                SetDlgItemTextW(hwnd, IDC_FILE_EDIT, droppedPath);
            }
            DragFinish(hDrop);
            return 0;
        }

        case WM_CTLCOLORSTATIC:
        case WM_CTLCOLORDLG: {
            HDC hdc = (HDC)wParam;
            if (g_bDarkMode) {
                SetTextColor(hdc, RGB(241, 245, 249));
                SetBkColor(hdc, RGB(19, 21, 31));
                return (LRESULT)g_hBgBrush;
            } else {
                SetTextColor(hdc, RGB(15, 23, 42));
                SetBkColor(hdc, RGB(243, 244, 246));
                return (LRESULT)g_hBgBrush;
            }
            break;
        }

        case WM_CTLCOLOREDIT: {
            HDC hdc = (HDC)wParam;
            if (g_bDarkMode) {
                SetTextColor(hdc, RGB(248, 250, 252));
                SetBkColor(hdc, RGB(35, 39, 56));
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

        case WM_USER + 201: {
            UpdateUIStrings(hwnd);
            return 0;
        }

        case WM_USER + 202: {
            HWND hCombo = GetDlgItem(hwnd, IDC_DEVICE_COMBO);
            SendMessageW(hCombo, CB_RESETCONTENT, 0, 0);
            for (const auto& dev : g_discoveredPrinters) {
                std::wstring item = dev.name + L" [" + dev.addressStr + L"]";
                SendMessageW(hCombo, CB_ADDSTRING, 0, (LPARAM)item.c_str());
            }
            if (!g_discoveredPrinters.empty()) {
                SendMessageW(hCombo, CB_SETCURSEL, 0, 0);
            }
            return 0;
        }

        case WM_USER + 203: {
            UpdateUIStrings(hwnd);
            const Strings* s = GetCurrentStrings();
            SetDlgItemTextW(hwnd, IDC_STATUS_LABEL, g_bConnected ? s->status_connected : s->status_disconnected);
            InvalidateRect(hwnd, NULL, FALSE);
            return 0;
        }

        case WM_COMMAND: {
            int wmId = LOWORD(wParam);
            int wmEvent = HIWORD(wParam);

            if (wmId == IDC_LANG_COMBO && wmEvent == CBN_SELCHANGE) {
                HWND hLang = GetDlgItem(hwnd, IDC_LANG_COMBO);
                g_currentLang = (LanguageCode)SendMessageW(hLang, CB_GETCURSEL, 0, 0);
                SaveSettings();
                UpdateUIStrings(hwnd);
            } else if (wmId == IDC_THEME_BTN) {
                g_bDarkMode = !g_bDarkMode;
                SaveSettings();
                BOOL dark = g_bDarkMode;
                DwmSetWindowAttribute(hwnd, 20, &dark, sizeof(dark));
                DwmSetWindowAttribute(hwnd, 19, &dark, sizeof(dark));
                SetDlgItemTextW(hwnd, IDC_THEME_BTN, g_bDarkMode ? L"☀️ Light" : L"🌙 Dark");

                if (g_hBgBrush) DeleteObject(g_hBgBrush);
                if (g_hCardBrush) DeleteObject(g_hCardBrush);
                if (g_hInputBrush) DeleteObject(g_hInputBrush);
                g_hBgBrush = CreateSolidBrush(g_bDarkMode ? RGB(19, 21, 31) : RGB(243, 244, 246));
                g_hCardBrush = CreateSolidBrush(g_bDarkMode ? RGB(28, 31, 46) : RGB(255, 255, 255));
                g_hInputBrush = CreateSolidBrush(g_bDarkMode ? RGB(35, 39, 56) : RGB(241, 245, 249));

                InvalidateRect(hwnd, NULL, TRUE);
            } else if (wmId == IDC_SCAN_BTN) {
                SetDlgItemTextW(hwnd, IDC_STATUS_LABEL, GetCurrentStrings()->status_scanning);
                std::thread([]() {
                    ScanBluetoothPrinters(true); // Active scan on manual request
                    if (g_hMainWnd) PostMessageW(g_hMainWnd, WM_USER + 202, 0, 0);
                }).detach();
            } else if (wmId == IDC_CONNECT_BTN) {
                if (g_bConnected.load()) {
                    DisconnectPrinter();
                    PostMessageW(hwnd, WM_USER + 203, 0, 0);
                } else {
                    HWND hCombo = GetDlgItem(hwnd, IDC_DEVICE_COMBO);
                    int sel = (int)SendMessageW(hCombo, CB_GETCURSEL, 0, 0);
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
                        SetDlgItemTextW(hwnd, IDC_STATUS_LABEL, GetCurrentStrings()->status_connecting);
                        std::thread([targetAddr, targetName]() {
                            ConnectPrinterByAddress(targetAddr, targetName);
                            if (g_hMainWnd) PostMessageW(g_hMainWnd, WM_USER + 203, 0, 0);
                        }).detach();
                    }
                }
            } else if (wmId == IDC_FEED_BTN) {
                std::thread(FeedPaper).detach();
            } else if (wmId == IDC_RETRACT_BTN) {
                std::thread(RetractPaper).detach();
            } else if (wmId == IDC_PAPER_RESET_BTN) {
                g_paperUsedM = 0.0f;
                SaveSettings();
                UpdateUIStrings(hwnd);
            } else if (wmId == IDC_SERVICES_BTN) {
                ShowServicesWindow(hwnd);
            } else if (wmId == IDC_WIZARD_BTN) {
                ShowWizardWindow(hwnd);
            } else if (wmId == IDC_HISTORY_BTN) {
                ShowHistoryWindow(hwnd);
            } else if (wmId == IDC_ADVANCED_CHK) {
                g_bAdvancedMode = (IsDlgButtonChecked(hwnd, IDC_ADVANCED_CHK) == BST_CHECKED);
                SaveSettings();
                UpdateUIStrings(hwnd);
            } else if (wmId == IDC_AUTOCONNECT_CHK) {
                g_bAutoConnect = (IsDlgButtonChecked(hwnd, IDC_AUTOCONNECT_CHK) == BST_CHECKED);
                SaveSettings();
            } else if (wmId == IDC_BROWSE_BTN) {
                wchar_t fileBuf[MAX_PATH] = { 0 };
                OPENFILENAMEW ofn = { sizeof(OPENFILENAMEW) };
                ofn.hwndOwner = hwnd;
                ofn.lpstrFilter = L"Printable Files (*.png;*.jpg;*.bmp;*.pdf;*.txt)\0*.png;*.jpg;*.jpeg;*.bmp;*.pdf;*.txt\0All Files (*.*)\0*.*\0";
                ofn.lpstrFile = fileBuf;
                ofn.nMaxFile = MAX_PATH;
                ofn.Flags = OFN_FILEMUSTEXIST | OFN_PATHMUSTEXIST;
                if (GetOpenFileNameW(&ofn)) {
                    SetDlgItemTextW(hwnd, IDC_FILE_EDIT, fileBuf);
                }
            } else if (wmId == IDC_PRINT_BTN) {
                wchar_t filePath[MAX_PATH] = { 0 };
                GetDlgItemTextW(hwnd, IDC_FILE_EDIT, filePath, MAX_PATH);
                if (wcslen(filePath) == 0) {
                    MessageBoxW(hwnd, L"Please select a file to print first.", APP_NAME, MB_OK | MB_ICONWARNING);
                    return 0;
                }
                if (!g_bConnected.load()) {
                    const Strings* s = GetCurrentStrings();
                    ShowNotification(s->notify_rejected_title, s->notify_rejected_msg, NIIF_WARNING);
                    MessageBoxW(hwnd, s->notify_rejected_msg, APP_NAME, MB_OK | MB_ICONERROR);
                    return 0;
                }

                SetDlgItemTextW(hwnd, IDC_STATUS_LABEL, GetCurrentStrings()->status_printing);
                std::wstring pathStr = filePath;
                std::thread([pathStr]() {
                    auto raster = RasterizeImageFile(pathStr, g_dither, g_darkness);
                    if (!raster.empty()) {
                        SendPrinterBytes(raster.data(), raster.size());
                        g_paperUsedM += 0.12f;
                        SaveSettings();

                        HistoryRecord rec;
                        rec.filePath = pathStr;
                        size_t slash = pathStr.find_last_of(L"\\/");
                        rec.title = (slash != std::wstring::npos) ? pathStr.substr(slash + 1) : pathStr;
                        rec.dateStr = L"Today";
                        rec.isCopy = false;
                        g_printHistory.push_back(rec);
                    }
                    if (g_hMainWnd) {
                        PostMessageW(g_hMainWnd, WM_USER + 201, 0, 0);
                        PostMessageW(g_hMainWnd, WM_USER + 203, 0, 0);
                    }
                }).detach();
            } else if (wmId == IDC_LICENSES_BTN) {
                ShowLicensesDialog(hwnd);
            }
            return 0;
        }

        case WM_TRAYICON: {
            if (lParam == WM_RBUTTONUP) {
                POINT pt;
                GetCursorPos(&pt);
                HMENU hMenu = CreatePopupMenu();
                InsertMenuW(hMenu, 0, MF_BYPOSITION | MF_STRING, ID_TRAY_OPEN, L"Open rudietaPRINT Lite");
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

    INITCOMMONCONTROLSEX icex = { sizeof(INITCOMMONCONTROLSEX), ICC_STANDARD_CLASSES | ICC_PROGRESS_CLASS };
    InitCommonControlsEx(&icex);

    LoadSettings();
    StartMultiServiceServer();

    WNDCLASSEXW wc = { sizeof(WNDCLASSEXW) };
    wc.lpfnWndProc = MainWndProc;
    wc.hInstance = hInstance;
    wc.lpszClassName = L"rudietaPRINT_Lite_NativeClass";
    wc.hCursor = LoadCursorW(NULL, IDC_ARROW);
    wc.hIcon = LoadIconW(NULL, IDI_APPLICATION);
    wc.hbrBackground = (HBRUSH)(COLOR_WINDOW + 1);
    RegisterClassExW(&wc);

    HWND hwnd = CreateWindowExW(
        WS_EX_APPWINDOW,
        wc.lpszClassName,
        APP_NAME,
        WS_OVERLAPPED | WS_CAPTION | WS_SYSMENU | WS_MINIMIZEBOX | WS_CLIPCHILDREN,
        CW_USEDEFAULT, CW_USEDEFAULT, 800, 440,
        NULL, NULL, hInstance, NULL);

    if (!hwnd) return 1;

    ShowWindow(hwnd, nShowCmd);
    UpdateWindow(hwnd);

    MSG msg;
    while (GetMessageW(&msg, NULL, 0, 0)) {
        TranslateMessage(&msg);
        DispatchMessageW(&msg);
    }

    Gdiplus::GdiplusShutdown(gdiplusToken);
    WSACleanup();
    return (int)msg.wParam;
}
