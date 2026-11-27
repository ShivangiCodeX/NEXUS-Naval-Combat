
@echo off
title NEXUS Multiplayer Server

cd /d "%~dp0"

REM Set Java JDK path
set "JAVA_HOME=C:\Program Files\Java\jdk-17"
set "PATH=%JAVA_HOME%\bin;%PATH%"

echo.
echo =====================================
echo       NEXUS MULTIPLAYER SERVER
echo =====================================
echo.

if not exist "%JAVA_HOME%\bin\javac.exe" (
    echo ERROR: Java JDK 17 was not found.
    echo Please check your Java installation.
    pause
    exit /b 1
)

if not exist out mkdir out

echo Compiling multiplayer server...
javac -encoding UTF-8 -d out src\network\NetworkGameServer.java

if errorlevel 1 (
    echo.
    echo Compilation failed!
    pause
    exit /b 1
)

echo.
echo Server starting on port 5000...
echo Keep this window open while playing.
echo.

java -cp out network.NetworkGameServer

echo.
echo Server stopped.
pause
