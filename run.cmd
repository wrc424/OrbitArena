@echo off
setlocal
cd /d "%~dp0"
set "JAR=target\OrbitArena.jar"
if not exist "%JAR%" (
  call mvn -q package
  if errorlevel 1 goto fail
)
if /i "%~1"=="client" (
  java -cp "%JAR%" orbitarena.Client
  goto end
)
start "OrbitArena server" java -jar "%JAR%"
timeout /t 2 /nobreak >nul
start "OrbitArena A" java -cp "%JAR%" orbitarena.Client
start "OrbitArena B" java -cp "%JAR%" orbitarena.Client
exit /b 0
:fail
echo Build failed. Check JDK 21 and Maven 3.9.
:end
pause
