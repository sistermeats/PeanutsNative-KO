@echo off
setlocal
chcp 65001 >nul
py -3 -X utf8 "%~dp0bulk_backup.py" --push
if errorlevel 1 echo Backup was not completed. Read the message above; the original app is unchanged.
pause
