param(
    [string]$Serial = "",
    [string]$ApkPath = "app\build\outputs\apk\debug\app-debug.apk",
    [switch]$Install,
)

# Post-install smoke test for Void Launcher. Text/XML/log evidence only:
# no screenshots or test images are produced or kept.

$ErrorActionPreference = "Stop"
$repo = Split-Path -Parent $PSScriptRoot

$adbArgs = @()
if ($Serial) { $adbArgs = @("-s", $Serial) }
function Invoke-Adb([string[]]$arguments) {
    & adb @adbArgs @arguments 2>&1
}

if (-not $Serial) {
    $devices = & adb devices | Select-String 'device$'
    if (-not $devices) { throw "No ADB device connected." }
    $lines = @($devices)
    if ($lines.Count -gt 1) { throw "Multiple devices; pass -Serial <id>." }
    $Serial = ($lines[0].ToString() -split '\s+')[0]
    $adbArgs = @("-s", $Serial)
}
Write-Output "DEVICE: $Serial"

$wake = Invoke-Adb @("shell", "dumpsys", "power") | Select-String 'mWakefulness=' | Select-Object -First 1
Write-Output $wake.ToString().Trim()
if ($wake -match 'mWakefulness=Asleep') {
    Write-Output "Waking device..."
    Invoke-Adb @("shell", "input", "keyevent", "26") | Out-Null
    Start-Sleep -Seconds 2
}
$focus = Invoke-Adb @("shell", "dumpsys", "window") | Select-String 'mCurrentFocus' | Select-Object -First 1
if ($focus -match 'Keyguard|NotificationShade') {
    Write-Output "WARNING: screen is locked or shade is open; hand off to user."
    exit 2
}

if ($Install) {
    Write-Output "INSTALL: $ApkPath"
    Invoke-Adb @("install", "-r", $ApkPath) | Select-Object -Last 1
    Invoke-Adb @("shell", "am", "force-stop", "com.ark.voidlauncher") | Out-Null
}
Invoke-Adb @("shell", "am", "start", "-n", "com.ark.voidlauncher/.MainActivity") | Out-Null
Start-Sleep -Seconds 2

$resumed = Invoke-Adb @("shell", "dumpsys", "activity", "activities") |
    Select-String 'mResumedActivity' | Select-Object -First 1
Write-Output $resumed.ToString().Trim()
if ($resumed -notmatch 'com\.ark\.voidlauncher') {
    Write-Output "FAIL: launcher is not the resumed activity."
    exit 3
}

$remote = "/sdcard/void_ui.xml"
Invoke-Adb @("shell", "uiautomator", "dump", $remote) | Out-Null
$xml = (Invoke-Adb @("shell", "cat", $remote)) -join "`n"
Invoke-Adb @("shell", "rm", "-f", $remote) | Out-Null

$items = [regex]::Matches($xml, 'content-desc="(GRID ITEM[^"]+)"') |
    ForEach-Object { $_.Groups[1].Value }
Write-Output "GRID ITEMS: $($items.Count)"
$items | ForEach-Object { Write-Output "  $_" }

$log = (Invoke-Adb @("shell", "logcat", "-d", "-t", "200")) -join "`n"
$appErrors = $log -split "`n" |
    Select-String -Pattern 'com\.ark\.voidlauncher' |
    Select-String -Pattern ' E | W |Exception|FATAL'
Write-Output "APP LOG ERRORS: $(@($appErrors).Count)"
$appErrors | Select-Object -Last 5 | ForEach-Object { Write-Output "  $_" }

if ($items.Count -eq 0) { Write-Output "WARN: no grid items found in UI dump." }
Write-Output "SMOKE TEST DONE"
