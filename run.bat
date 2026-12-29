@echo off
cd /d "%~dp0"
java -jar CampusConnect.jar
if errorlevel 1 pause
