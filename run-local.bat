@echo off
cd /d "%~dp0"
where java >nul 2>&1
if errorlevel 1 (
  echo Java 17 or newer is required. Install Temurin JDK 21 first.
  pause
  exit /b 1
)
if exist "dist\cinenook.jar" (
  java -jar "dist\cinenook.jar"
) else (
  call mvnw.cmd spring-boot:run
)
pause
