@echo off
rem Doble clic para compilar y abrir la aplicacion.
rem Pasa argumentos igual que run.ps1, por ejemplo:  run.bat -Demo
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0run.ps1" %*
if errorlevel 1 pause
