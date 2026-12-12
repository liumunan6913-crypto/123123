@echo off
cd /d "%~dp0"
java -jar RecruitmentApp.jar
if errorlevel 1 pause
