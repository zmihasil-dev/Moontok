@echo off
cd /d "%~dp0"
if exist "..\tools\node.exe" (
  "..\tools\node.exe" server.mjs --open
) else (
  node server.mjs --open
)
if errorlevel 1 pause
