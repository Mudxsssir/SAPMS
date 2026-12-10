@echo off
cd /d "%~dp0"
if not exist "target\SAPMS.jar" (
  echo SAPMS is not built yet. Please open README.md and build it with Maven first.
  pause
  exit /b 1
)
java -jar "target\SAPMS.jar"
if errorlevel 1 pause
