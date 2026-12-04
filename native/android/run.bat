@echo off
cd /d "%~dp0"
if not exist local.properties (
  echo sdk.dir=%LOCALAPPDATA%\Android\Sdk> local.properties
)
call gradlew.bat assembleGithubDebug --quiet
if errorlevel 1 exit /b 1
echo Built app\build\outputs\apk\github\debug\app-github-debug.apk
exit /b 0
