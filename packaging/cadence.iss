; Inno Setup Script for GROOV Music Player (Roll No. 296)
[Setup]
AppId={{8F54A3E9-4B2C-4E12-9F80-296CA0D1E002}
AppName=GROOV Music Player
AppVersion=1.0.0
AppPublisher=GROOV Audio
DefaultDirName={autopf}\GROOV
DefaultGroupName=GROOV
AllowNoIcons=yes
OutputDir=..\target\installer
OutputBaseFilename=GROOV-Setup-1.0.0
SetupIconFile=groov.ico
UninstallDisplayIcon={app}\GROOV.exe
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
PrivilegesRequired=lowest

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"; Flags: unchecked

[Files]
Source: "..\target\dist\GROOV\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\GROOV"; Filename: "{app}\GROOV.exe"; IconFilename: "{app}\groov.ico"
Name: "{group}\{cm:UninstallProgram,GROOV}"; Filename: "{uninstallexe}"
Name: "{autodesktop}\GROOV"; Filename: "{app}\GROOV.exe"; IconFilename: "{app}\groov.ico"; Tasks: desktopicon

[Run]
Filename: "{app}\GROOV.exe"; Description: "{cm:LaunchProgram,GROOV}"; Flags: nowait postinstall skipifsilent
