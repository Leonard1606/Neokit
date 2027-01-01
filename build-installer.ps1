# NeoKit Launcher - Build + Installer Script
# Baut die Shaded-JAR, erzeugt das Icon aus dem Logo-PNG und packt:
#   1. target\installer\NeoKit Launcher\     -> jpackage App-Image (exe + gebÃ¼ndeltes Java)
#   2. target\NeoKit-Launcher-<version>-portable.zip -> portable Verteilung
#   3. target\installer\NeoKit Launcher-<version>.exe -> Windows-Setup-Installer (benÃ¶tigt WiX)
param(
    [string]$Logo = "C:\Users\Wincent\Pictures\kitlerlauncher\neokit_laucherlogo.png",
    [switch]$SkipMaven,
    [switch]$SkipInstaller
)

$ErrorActionPreference = "Stop"

$root   = $PSScriptRoot
$module = Join-Path $root "minecraft-launcher"
$target = Join-Path $module "target"
$resources = Join-Path $module "src\main\resources"
$appName   = "NeoKit Launcher"
$appVersion = if ($env:NEOKIT_VERSION) { $env:NEOKIT_VERSION } else { "1.0.0" }
$jarName   = "minecraft-launcher-$appVersion.jar"

function Get-JPackage {
    $jp = Get-Command jpackage -ErrorAction SilentlyContinue
    if ($jp) { return $jp.Source }
    $javaHome = $env:JAVA_HOME
    if (-not $javaHome) {
        $java = (Get-Command java -ErrorAction SilentlyContinue).Source
        if ($java) { $javaHome = Split-Path -Parent (Split-Path -Parent $java) }
    }
    if ($javaHome -and (Test-Path -LiteralPath (Join-Path $javaHome "bin\jpackage.exe"))) {
        return Join-Path $javaHome "bin\jpackage.exe"
    }
    $found = Get-ChildItem "C:\Program Files\Java" -Directory -ErrorAction SilentlyContinue |
        ForEach-Object { Join-Path $_.FullName "bin\jpackage.exe" } |
        Where-Object { Test-Path -LiteralPath $_ } |
        Select-Object -First 1
    return $found
}

# ---------------------------------------------------------------
# 1. Icon aus dem Logo erzeugen (Multi-Size .ico + .png)
# ---------------------------------------------------------------
function New-NeoKitIcon {
    param([string]$Source, [string]$IcoOut, [string]$PngOut)

    if (-not (Test-Path -LiteralPath $Source)) {
        Write-Host "  Logo nicht gefunden: $Source - verwende vorhandenes Icon." -ForegroundColor Yellow
        return
    }

    Add-Type -AssemblyName System.Drawing
    $src = [System.Drawing.Image]::FromFile($Source)
    try {
        $sizes = @(16, 24, 32, 48, 64, 128, 256)
        $images = New-Object 'System.Collections.Generic.List[byte[]]'

        foreach ($sz in $sizes) {
            $side  = [Math]::Min($src.Width, $src.Height)
            $cropX = [int](($src.Width  - $side) / 2)
            $cropY = [int](($src.Height - $side) / 2)

            $bmp = New-Object System.Drawing.Bitmap($sz, $sz, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
            $g   = [System.Drawing.Graphics]::FromImage($bmp)
            $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
            $g.SmoothingMode     = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
            $g.Clear([System.Drawing.Color]::Transparent)
            $srcRect = New-Object System.Drawing.Rectangle($cropX, $cropY, $side, $side)
            $dstRect = New-Object System.Drawing.Rectangle(0, 0, $sz, $sz)
            $g.DrawImage($src, $dstRect, $srcRect, [System.Drawing.GraphicsUnit]::Pixel)
            $g.Dispose()

            $ms = New-Object System.IO.MemoryStream
            $bmp.Save($ms, [System.Drawing.Imaging.ImageFormat]::Png)
            $bmp.Dispose()
            $images.Add($ms.ToArray())
            $ms.Dispose()
        }

        # ICO-Container schreiben (PNG-kodierte Bilder, von Windows Vista+ unterstÃ¼tzt)
        $fs = [System.IO.File]::Open($IcoOut, [System.IO.FileMode]::Create)
        $bw = New-Object System.IO.BinaryWriter($fs)
        try {
            $bw.Write([uint16]0)                 # reserved
            $bw.Write([uint16]1)                 # type: icon
            $bw.Write([uint16]$images.Count)     # number of images
            $offset = 6 + 16 * $images.Count
            for ($i = 0; $i -lt $images.Count; $i++) {
                $size = [int]$sizes[$i]
                $w = if ($size -ge 256) { 0 } else { $size }
                $bw.Write([byte]$w)              # width
                $bw.Write([byte]$w)              # height
                $bw.Write([byte]0)               # colors
                $bw.Write([byte]0)               # reserved
                $bw.Write([uint16]1)             # planes
                $bw.Write([uint16]32)            # bpp
                $bw.Write([uint32]$images[$i].Length)
                $bw.Write([uint32]$offset)
                $offset += $images[$i].Length
            }
            foreach ($data in $images) { $bw.Write($data) }
            $bw.Flush()
        } finally {
            $bw.Close()
            $fs.Dispose()
        }
        Write-Host "  Icon geschrieben: $IcoOut ($($images.Count) GrÃ¶ÃŸen)"

        # PNG (256x256) fÃ¼r UI-Zwecke
        $bmp256 = New-Object System.Drawing.Bitmap(256, 256, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
        $g256 = [System.Drawing.Graphics]::FromImage($bmp256)
        $g256.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $side  = [Math]::Min($src.Width, $src.Height)
        $cropX = [int](($src.Width  - $side) / 2)
        $cropY = [int](($src.Height - $side) / 2)
        $srcRect = New-Object System.Drawing.Rectangle($cropX, $cropY, $side, $side)
        $dstRect = New-Object System.Drawing.Rectangle(0, 0, 256, 256)
        $g256.DrawImage($src, $dstRect, $srcRect, [System.Drawing.GraphicsUnit]::Pixel)
        $g256.Dispose()
        $bmp256.Save($PngOut, [System.Drawing.Imaging.ImageFormat]::Png)
        $bmp256.Dispose()
        Write-Host "  PNG geschrieben: $PngOut"
    } finally {
        $src.Dispose()
    }
}

# ---------------------------------------------------------------
# 2. Icon erzeugen (vor dem Build, damit die JAR das aktuelle Icon enthÃ¤lt)
# ---------------------------------------------------------------
Write-Host "== Icon erzeugen ==" -ForegroundColor Cyan
New-NeoKitIcon -Source $Logo -IcoOut (Join-Path $resources "icon.ico") -PngOut (Join-Path $resources "icon.png")

# ---------------------------------------------------------------
# 3. Shaded-JAR bauen
# ---------------------------------------------------------------
if (-not $SkipMaven) {
    Write-Host "== Maven-Build ==" -ForegroundColor Cyan
    # jpackage-exe kurz nach dem Erzeugen ist evtl. von Defender/AV gesperrt;
    # vorher manuell mit Retry lÃ¶schen, sonst schlÃ¤gt `mvn clean` fehl.
    foreach ($pre in @((Join-Path $target "installer"), (Join-Path $target "app-input"))) {
        for ($i = 0; $i -lt 6 -and (Test-Path -LiteralPath $pre); $i++) {
            try { Remove-Item -LiteralPath $pre -Recurse -Force -ErrorAction Stop } catch { Start-Sleep -Seconds 2 }
        }
    }
    Push-Location $module
    try {
        & mvn "-Drevision=$appVersion" "-DskipTests" "-Dmaven.clean.failOnError=false" clean package
        if ($LASTEXITCODE -ne 0) { throw "Maven-Build fehlgeschlagen (Exit $LASTEXITCODE)" }
    } finally { Pop-Location }
} else {
    Write-Host "== Maven-Build Ã¼bersprungen ==" -ForegroundColor Yellow
}

if (-not (Test-Path -LiteralPath (Join-Path $target $jarName))) {
    throw "JAR nicht gefunden: $jarName in $target"
}

# ---------------------------------------------------------------
# 4. App-Image per jpackage bauen
# ---------------------------------------------------------------
$appInput = Join-Path $target "app-input"
$dest     = Join-Path $target "installer"

Write-Host "== jpackage App-Image ==" -ForegroundColor Cyan
Remove-Item -LiteralPath $appInput -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Path $appInput -Force | Out-Null
Copy-Item -LiteralPath (Join-Path $target $jarName) -Destination $appInput

Remove-Item -LiteralPath (Join-Path $dest $appName) -Recurse -Force -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Path $dest -Force | Out-Null
if (Test-Path -LiteralPath (Join-Path $dest $appName)) {
    throw "Zielordner existiert noch (gesperrt?): $(Join-Path $dest $appName). Bitte Explorer/Launcher/AV schließen und Ordner loeschen."
}

$jpackageExe = Get-JPackage
if (-not $jpackageExe) { throw "jpackage nicht gefunden. JDK 25+ (mit jpackage) wird benoetigt. JAVA_HOME auf ein JDK 25 setzen oder jpackage in den PATH legen." }

& $jpackageExe `
    --type app-image `
    --name $appName `
    --app-version $appVersion `
    --vendor "NeoKit" `
    --main-class de.neokit.launcher.Main `
    --main-jar $jarName `
    --input $appInput `
    --icon (Join-Path $resources "icon.ico") `
    --java-options "-Dfile.encoding=UTF-8" `
    --dest $dest
if ($LASTEXITCODE -ne 0) { throw "jpackage app-image fehlgeschlagen (Exit $LASTEXITCODE)" }

$appImage = Join-Path $dest $appName
if (-not (Test-Path -LiteralPath $appImage)) {
    $appImage = Get-ChildItem -LiteralPath $dest -Directory | Select-Object -First 1 -ExpandProperty FullName
}

# Loaders / Custom-Versions / Lizenz ins App-Verzeichnis legen (der Launcher
# sucht sie relativ zum Arbeitsverzeichnis -> muss neben der exe liegen)
foreach ($extra in @("loaders", "custom_versions")) {
    $srcDir = Join-Path $module $extra
    if (Test-Path -LiteralPath $srcDir) {
        Copy-Item -LiteralPath $srcDir -Destination $appImage -Recurse -Force
    }
}
Copy-Item -LiteralPath (Join-Path $module "LICENSE.txt") -Destination $appImage -Force -ErrorAction SilentlyContinue

# ---------------------------------------------------------------
# 5. Portable ZIP
# ---------------------------------------------------------------
$zip = Join-Path $target "NeoKit-Launcher-$appVersion-portable.zip"
Write-Host "== Portable ZIP ==" -ForegroundColor Cyan
Remove-Item -LiteralPath $zip -Force -ErrorAction SilentlyContinue
Compress-Archive -LiteralPath $appImage -DestinationPath $zip -CompressionLevel Optimal
Write-Host "  ZIP: $zip"

# ---------------------------------------------------------------
# 6. Setup.exe-Installer (WiX)
# ---------------------------------------------------------------
if (-not $SkipInstaller) {
    # jpackage (JDK 25+) findet WiX nur Ã¼ber den PATH (candle.exe/light.exe).
    # Gesucht wird in bekannten Ordnern; hier eigenes WiX 3.11-Toolkit bevorzugen.
    $wixBinDir = $null
    foreach ($wixDir in @(
        (Join-Path $root "tools\wix311\bin"),
        (Join-Path $module "tools\wix311\bin"),
        (Join-Path $root "tools\wix311"),
        (Join-Path $module "tools\wix311")
    )) {
        if ((Test-Path -LiteralPath (Join-Path $wixDir "candle.exe")) -and
            (Test-Path -LiteralPath (Join-Path $wixDir "light.exe"))) {
            $wixBinDir = $wixDir
            break
        }
    }
    if (-not $wixBinDir) {
        $installed = Get-ChildItem "$env:ProgramFiles","${env:ProgramFiles(x86)}" -Directory -Filter "WiX Toolset v*" -ErrorAction SilentlyContinue |
            ForEach-Object { Join-Path $_.FullName "bin" } |
            Where-Object { (Test-Path -LiteralPath (Join-Path $_ "candle.exe")) -and (Test-Path -LiteralPath (Join-Path $_ "light.exe")) } |
            Select-Object -First 1
        if ($installed) { $wixBinDir = $installed }
    }

    if ($wixBinDir) {
        Write-Host "== Setup.exe-Installer (WiX aus $wixBinDir) ==" -ForegroundColor Cyan
        $env:PATH = "$wixBinDir;$env:PATH"
        & $jpackageExe `
            --type exe `
            --name $appName `
            --app-version $appVersion `
            --vendor "NeoKit" `
            --main-class de.neokit.launcher.Main `
            --main-jar $jarName `
            --input $appInput `
            --icon (Join-Path $resources "icon.ico") `
            --java-options "-Dfile.encoding=UTF-8" `
            --win-menu `
            --win-shortcut `
            --win-dir-chooser `
            --dest $dest
        if ($LASTEXITCODE -ne 0) { throw "jpackage exe-Installer fehlgeschlagen (Exit $LASTEXITCODE)" }
        $setup = Get-ChildItem -LiteralPath $dest -Filter "*.exe" | Where-Object { $_.Name -ne "$appName.exe" } | Select-Object -First 1
        if ($setup) {
            Write-Host "  SETUP: $($setup.FullName)" -ForegroundColor Green
        }
    } else {
        Write-Host "  WiX nicht gefunden - Setup.exe Ã¼bersprungen (portable ZIP ist verfÃ¼gbar)." -ForegroundColor Yellow
    }
}

Write-Host ""
Write-Host "Fertig! Ablageort: $dest" -ForegroundColor Green
