
@echo off
title NEXUS: Naval Combat
cd /d "%~dp0"

if not exist out mkdir out

where javac >nul 2>nul
if errorlevel 1 (
    echo Java JDK not found.
    echo Install JDK 17 or newer, then run this file again.
    pause
    exit /b 1
)

echo.
echo ========================================
echo       NEXUS: NAVAL COMBAT
echo          BUILDING PROJECT
echo ========================================
echo.

javac -encoding UTF-8 -d out src\Main.java src\network\*.java

if errorlevel 1 (
    echo.
    echo Build failed. Please check the error above.
    pause
    exit /b 1
)

echo.
echo Build successful. Launching NEXUS...
echo.

java -cp out Main

if errorlevel 1 (
    echo.
    echo NEXUS closed with an error.
    pause
)
