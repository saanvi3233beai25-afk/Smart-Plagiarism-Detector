
@echo off
cd /d "%~dp0"

if not exist out mkdir out

javac -cp "lib/*" -d out src\*.java test\*.java
if errorlevel 1 (
    pause
    exit /b 1
)

if "%1"=="test" (
    java -cp "out;lib/*" TestRunner
) else if "%1"=="console" (
    java -cp "out;lib/*" Main
) else (
    start "" http://localhost:8080
    java -cp "out;lib/*" WebServer
)

pause
