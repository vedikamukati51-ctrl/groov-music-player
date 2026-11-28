# Builds GROOV Executable JAR, self-contained Windows GROOV.exe, and installers
$ErrorActionPreference = "Stop"
$proj = Split-Path -Parent $MyInvocation.MyCommand.Path

Write-Host "[1/4] Building Maven project and running tests..."
mvn -f "$proj\pom.xml" "-Dmaven.repo.local=$proj\.m2" test package

Write-Host "[2/4] Generating GROOV brand icons..."
java -cp "$proj\target\classes" com.groov.player.ui.AppIcon "$proj\packaging"

Write-Host "[3/4] Creating self-contained Windows app-image with jpackage..."
if (Test-Path "$proj\target\dist") {
    Get-ChildItem "$proj\target\dist" -Recurse -Force -ErrorAction SilentlyContinue | ForEach-Object { $_.Attributes = 'Normal' }
    Remove-Item "$proj\target\dist" -Recurse -Force
}
if (Test-Path "$proj\target\jpackage-input") { Remove-Item "$proj\target\jpackage-input" -Recurse -Force }
New-Item -ItemType Directory -Force "$proj\target\jpackage-input\libs" | Out-Null
Copy-Item "$proj\target\groov-music-player-1.0.0.jar" "$proj\target\jpackage-input\" -Force
Copy-Item "$proj\target\libs\*.jar" "$proj\target\jpackage-input\libs\" -Force

jpackage --type app-image --name "GROOV" --app-version "1.0.0" --vendor "GROOV Audio" `
    --description "GROOV Desktop Music Player" --icon "$proj\packaging\groov.ico" `
    --input "$proj\target\jpackage-input" --main-jar groov-music-player-1.0.0.jar `
    --main-class com.groov.player.Main --dest "$proj\target\dist"

Write-Host "[4/4] Building GROOV-Setup-1.0.0.exe and GROOV-Lite-Setup-1.0.0.exe..."
New-Item -ItemType Directory -Force "$proj\target\installer" | Out-Null
Remove-Item "$proj\target\installer\GROOVPayload.zip", "$proj\target\installer\GROOVLitePayload.zip" -Force -ErrorAction SilentlyContinue

$sevenZip = "C:\Program Files\7-Zip\7z.exe"
$csc = "C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe"

& $sevenZip a -tzip -mx=5 "$proj\target\installer\GROOVPayload.zip" "$proj\target\dist\GROOV\*" | Out-Null
& $csc /nologo /target:winexe /optimize+ `
    "/win32icon:$proj\packaging\groov.ico" `
    "/out:$proj\target\installer\GROOV-Setup-1.0.0.exe" `
    /reference:System.Windows.Forms.dll /reference:System.Drawing.dll `
    /reference:System.IO.Compression.dll /reference:System.IO.Compression.FileSystem.dll `
    "/resource:$proj\target\installer\GROOVPayload.zip,GROOVPayload.zip" `
    "/resource:$proj\packaging\groov.ico,groov.ico" `
    "/resource:$proj\packaging\groov-logo.png,groov-logo.png" `
    "$proj\packaging\CadenceInstaller.cs"

$lite = "$proj\target\dist-lite"
Remove-Item $lite -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force "$lite\app\libs" | Out-Null
Copy-Item "$proj\target\groov-music-player-1.0.0.jar" "$lite\app\" -Force
Copy-Item "$proj\target\libs\*.jar" "$lite\app\libs\" -Force
& $csc /nologo /target:winexe /optimize+ "/win32icon:$proj\packaging\groov.ico" "/out:$lite\GROOV.exe" /reference:System.Windows.Forms.dll "$proj\packaging\GroovLauncher.cs"
& $sevenZip a -tzip -mx=9 "$proj\target\installer\GROOVLitePayload.zip" "$lite\*" | Out-Null
& $csc /nologo /target:winexe /optimize+ `
    "/win32icon:$proj\packaging\groov.ico" `
    "/out:$proj\target\installer\GROOV-Lite-Setup-1.0.0.exe" `
    /reference:System.Windows.Forms.dll /reference:System.Drawing.dll `
    /reference:System.IO.Compression.dll /reference:System.IO.Compression.FileSystem.dll `
    "/resource:$proj\target\installer\GROOVLitePayload.zip,GROOVPayload.zip" `
    "/resource:$proj\packaging\groov.ico,groov.ico" `
    "/resource:$proj\packaging\groov-logo.png,groov-logo.png" `
    "$proj\packaging\CadenceInstaller.cs"

Write-Host "Done!"
