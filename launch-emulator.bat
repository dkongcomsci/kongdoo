@echo off
setlocal
set "SDK=%LOCALAPPDATA%\Android\Sdk"
set "EMU=%SDK%\emulator\emulator.exe"
set "ADB=%SDK%\platform-tools\adb.exe"

echo Starting Kongdoo Android TV Emulator (dooraidee_tv)...
start "" "%EMU%" -avd dooraidee_tv -no-audio

echo Waiting for Android TV to finish booting...
"%ADB%" wait-for-device
:waitboot
for /f "delims=" %%i in ('"%ADB%" shell getprop sys.boot_completed 2^>nul') do set "BOOT=%%i"
if not "%BOOT%"=="1" (
    timeout /t 2 /nobreak >nul
    goto waitboot
)

echo Installing latest Kongdoo TV APK...
"%ADB%" install -r "%~dp0app\build\outputs\apk\release\app-release.apk"

echo Launching Kongdoo TV app...
"%ADB%" shell am start -n com.dooraidee.tv/.ui.MainActivity
echo Done! Use Arrow keys = D-pad, Enter = OK, Esc = Back.
pause
