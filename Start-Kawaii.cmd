@echo off
title Kawaii - RuneLite development client
echo Starting RuneLite with Kawaii and Jagex Account sign-in support...
echo Building Kawaii with its embedded renderer and artwork...
echo Enable Kawaii to apply the theme. Disable it to restore the default renderer and interface.
echo Keep this window open while playing.
echo In RuneLite, use the Jagex Accounts sidebar button, then Add Jagex Account.
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Start-Kawaii.ps1"
if errorlevel 1 (
    echo.
    echo Kawaii could not start. The error is shown above.
    pause
)
