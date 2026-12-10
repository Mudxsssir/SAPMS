@echo off
cd /d "%~dp0"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" (
  "%JAVA_HOME%\bin\java.exe" -jar "target\SAPMS.jar" --desktop
) else (
  java -jar "target\SAPMS.jar" --desktop
)

