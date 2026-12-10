@echo off
cd /d "%~dp0"
if not exist "target\SAPMS.jar" (
  echo SAPMS app files are missing. Download the full project folder from GitHub.
  pause
  exit /b 1
)
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" (
  "%JAVA_HOME%\bin\java.exe" -jar "target\SAPMS.jar"
  if errorlevel 1 pause
  exit /b
)
java -jar "target\SAPMS.jar"
if errorlevel 1 pause

