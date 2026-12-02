<#
.SYNOPSIS
    Install KongdooTV (กรองดู) APK to an Android TV / Google TV over Wi-Fi ADB.
    ติดตั้งแอป KongdooTV (กรองดู) ลงบน Android TV / Google TV ผ่าน Wi-Fi ADB

.DESCRIPTION
    Connects to the target TV via `adb connect` and installs the built APK with `adb install -r`.
    Before running, enable Developer Options & USB/Network Debugging on your Android TV:
      Settings -> System -> About -> Android TV OS build (click 7 times)
      Settings -> System -> Developer options -> USB debugging (ON)
    Find your TV IP address in Settings -> Network & Internet -> [Your Wi-Fi].

.PARAMETER TvIp
    IP address of your Android TV (e.g., 192.168.1.50).

.PARAMETER Port
    ADB TCP port on the TV (default: 5555).

.PARAMETER ApkPath
    Path to the APK file. If omitted, automatically picks release APK if present, otherwise debug APK.

.EXAMPLE
    .\install-tv.ps1 -TvIp 192.168.1.50
    .\install-tv.ps1 -TvIp 192.168.1.50 -Port 5555 -ApkPath .\app\build\outputs\apk\release\app-release.apk
#>

[CmdletBinding()]
param(
    [Parameter(Mandatory = $true, HelpMessage = "IP address of your Android TV (e.g. 192.168.1.50)")]
    [string]$TvIp,

    [Parameter(Mandatory = $false)]
    [int]$Port = 5555,

    [Parameter(Mandatory = $false)]
    [string]$ApkPath = ""
)

$ErrorActionPreference = "Stop"

Write-Host "=== KongdooTV (กรองดู) Wi-Fi ADB Installer / ตัวติดตั้งแอป KongdooTV ผ่าน Wi-Fi ===" -ForegroundColor Cyan

# 1. Locate adb.exe
$adb = $null
$adbCmd = Get-Command adb -ErrorAction SilentlyContinue
if ($adbCmd) {
    $adb = $adbCmd.Source
} else {
    $candidates = @(
        (Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"),
        (Join-Path $env:ANDROID_HOME "platform-tools\adb.exe"),
        (Join-Path $env:ANDROID_SDK_ROOT "platform-tools\adb.exe")
    ) | Where-Object { $_ -and (Test-Path $_) }

    if ($candidates.Count -gt 0) {
        $adb = $candidates[0]
    }
}

if (-not $adb) {
    Write-Error @"
Could not find adb.exe.
ไม่พบ adb.exe กรุณาติดตั้ง Android SDK platform-tools หรือเพิ่มลงใน PATH
Expected location: $env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe
"@
    exit 1
}
Write-Host "[1/3] Using ADB: $adb" -ForegroundColor Gray

# 2. Locate APK
if (-not $ApkPath) {
    $releaseApk = Join-Path $PSScriptRoot "app\build\outputs\apk\release\app-release.apk"
    $releaseUnsigned = Join-Path $PSScriptRoot "app\build\outputs\apk\release\app-release-unsigned.apk"
    $debugApk = Join-Path $PSScriptRoot "app\build\outputs\apk\debug\app-debug.apk"

    if (Test-Path $releaseApk) {
        $ApkPath = $releaseApk
    } elseif (Test-Path $releaseUnsigned) {
        $ApkPath = $releaseUnsigned
    } elseif (Test-Path $debugApk) {
        $ApkPath = $debugApk
    } else {
        Write-Error @"
No APK found. Build the app first with:
  .\gradlew.bat assembleRelease
  (or .\gradlew.bat assembleDebug)
ไม่พบไฟล์ APK กรุณาบิลด์แอปก่อนด้วยคำสั่ง .\gradlew.bat assembleRelease
"@
        exit 1
    }
}

if (-not (Test-Path $ApkPath)) {
    Write-Error "APK file not found at: $ApkPath"
    exit 1
}
Write-Host "[2/3] Installing APK: $ApkPath" -ForegroundColor Gray

# 3. Connect and install
$target = "${TvIp}:${Port}"
Write-Host "[3/3] Connecting to Android TV at $target ..." -ForegroundColor Yellow
Write-Host "      (If a prompt appears on your TV screen, select 'Allow' / หากมีหน้าต่างเด้งบนทีวี กรุณากด 'อนุญาต')" -ForegroundColor Yellow

& $adb connect $target
if ($LASTEXITCODE -ne 0) {
    Write-Error "adb connect failed. Verify TV IP ($TvIp), Wi-Fi network, and USB/Network Debugging."
    exit 1
}

Write-Host "Installing APK onto $target ..." -ForegroundColor Yellow
& $adb -s $target install -r $ApkPath
if ($LASTEXITCODE -ne 0) {
    Write-Error "adb install failed. Ensure you accepted the debugging prompt on your TV."
    exit 1
}

Write-Host ""
Write-Host "SUCCESS! KongdooTV (กรองดู) has been installed on $target." -ForegroundColor Green
Write-Host "ติดตั้งสำเร็จ! สามารถเปิดแอป KongdooTV (กรองดู) บนหน้าจอ Android TV ได้เลย" -ForegroundColor Green
