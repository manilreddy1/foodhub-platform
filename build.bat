@echo off
setlocal
python "%~dp0scripts\build_apps.py" %*
exit /b %ERRORLEVEL%
