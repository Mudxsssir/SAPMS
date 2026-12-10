@echo off
cd /d "%~dp0"
call mvn exec:java
