[Setup]
AppName=rudietaPRINT
AppVersion=1.0
DefaultDirName={autopf}\rudietaPRINT
DefaultGroupName=rudietaPRINT
OutputBaseFilename=rudietaPRINT-Installer
Compression=lzma2
SolidCompression=yes
OutputDir=dist
PrivilegesRequired=lowest

[Files]
Source: "dist\rudietaPRINT-Windows-x86_64.exe"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{group}\rudietaPRINT"; Filename: "{app}\rudietaPRINT-Windows-x86_64.exe"
Name: "{autodesktop}\rudietaPRINT"; Filename: "{app}\rudietaPRINT-Windows-x86_64.exe"; Tasks: desktopicon

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"; Flags: unchecked
