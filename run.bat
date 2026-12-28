@echo off
setlocal
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0dependencies.ps1"
if errorlevel 1 exit /b 1
set "deps=lib\flatlaf-3.5.4.jar;lib\mysql-connector-j-8.4.0.jar"
if not exist out mkdir out
javac --release 17 -encoding UTF-8 -cp "%deps%" -d out src\*.java
if errorlevel 1 exit /b 1
if /I "%~1"=="test" (
    javac --release 17 -encoding UTF-8 -cp "out;%deps%" -d out test\*.java && java -cp "out;%deps%" ClinicTest
) else (
    java -cp "out;%deps%" MainFrame
)
exit /b %errorlevel%
