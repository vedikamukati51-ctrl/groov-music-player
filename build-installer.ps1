# Builds GROOV Music Player JAR, self-contained Windows app-image, and GROOV-Setup-1.0.0.exe
$ErrorActionPreference = "Stop"
$proj = Split-Path -Parent $MyInvocation.MyCommand.Path

Write-Host "[1/4] Building Maven project and running tests..."
mvn -f "$proj\pom.xml" "-Dmaven.repo.local=$proj\.m2" test package

Write-Host "[2/4] Generating brand icons..."
java -cp "$proj\target\classes" com.cadence.player.ui.BrandAssets "$proj\packaging"

Write-Host "[3/4] Creating self-contained Windows app-image with jpackage..."
if (Test-Path "$proj\target\dist") {
    Get-ChildItem "$proj\target\dist" -Recurse -Force -ErrorAction SilentlyContinue | ForEach-Object { $_.Attributes = 'Normal' }
    Remove-Item "$proj\target\dist" -Recurse -Force
}
if (Test-Path "$proj\target\jpackage-input") { Remove-Item "$proj\target\jpackage-input" -Recurse -Force }
New-Item -ItemType Directory -Force "$proj\target\jpackage-input\libs" | Out-Null
Copy-Item "$proj\target\cadence-music-player-1.0.0.jar" "$proj\target\jpackage-input\" -Force
Copy-Item "$proj\target\libs\*.jar" "$proj\target\jpackage-input\libs\" -Force

jpackage --type app-image --name "GROOV" --app-version "1.0.0" --vendor "GROOV Audio" `
    --description "GROOV Desktop Music Player" --icon "$proj\packaging\groov.ico" `
    --input "$proj\target\jpackage-input" --main-jar cadence-music-player-1.0.0.jar `
    --main-class com.cadence.player.Main --dest "$proj\target\dist"

Write-Host "[4/4] Building GROOV-Setup-1.0.0.exe Windows installer..."
New-Item -ItemType Directory -Force "$proj\target\installer" | Out-Null
if (Test-Path "$proj\target\installer\GROOVPayload.zip") {
    Remove-Item "$proj\target\installer\GROOVPayload.zip" -Force
}

$sevenZip = "C:\Program Files\7-Zip\7z.exe"
if (Test-Path $sevenZip) {
    & $sevenZip a -tzip -mx=5 "$proj\target\installer\GROOVPayload.zip" "$proj\target\dist\GROOV\*" | Out-Null
} else {
    Compress-Archive -Path "$proj\target\dist\GROOV\*" -DestinationPath "$proj\target\installer\GROOVPayload.zip" -Force
}

$csc = "C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe"
& $csc /nologo /target:winexe /optimize+ `
    "/win32icon:$proj\packaging\groov.ico" `
    "/out:$proj\target\installer\GROOV-Setup-1.0.0.exe" `
    /reference:System.Windows.Forms.dll /reference:System.Drawing.dll `
    /reference:System.IO.Compression.dll /reference:System.IO.Compression.FileSystem.dll `
    "/resource:$proj\target\installer\GROOVPayload.zip,GROOVPayload.zip" `
    "/resource:$proj\packaging\groov.ico,groov.ico" `
    "/resource:$proj\packaging\groov-logo.png,groov-logo.png" `
    "$proj\packaging\CadenceInstaller.cs"

Write-Host "Done! Installer ready at: $proj\target\installer\GROOV-Setup-1.0.0.exe"
