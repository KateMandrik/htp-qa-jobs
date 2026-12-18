@echo off
setlocal
cd /d "%~dp0"

if "%TELEGRAM_BOT_TOKEN%"=="" (
  echo Set TELEGRAM_BOT_TOKEN and TELEGRAM_CHAT_ID before running.
  exit /b 1
)
if "%TELEGRAM_CHAT_ID%"=="" (
  echo Set TELEGRAM_BOT_TOKEN and TELEGRAM_CHAT_ID before running.
  exit /b 1
)

REM Long-running loop every 3 days (see application.properties):
java -jar "target\qa-vacancy-finder-1.0.0.jar"

REM Or one-shot for Windows Task Scheduler (every 3 days):
REM java -jar "target\qa-vacancy-finder-1.0.0.jar" --once