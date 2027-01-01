@echo off
cd /d "%~dp0"
call gradlew.bat build
if errorlevel 1 (echo. & echo BUILD FAILED - screenshot this window & pause & exit /b 1)
echo.
echo DONE - copy zzmk-giveaway-mod-1.0.0.jar into your mods folder
start "" "%~dp0build\libs"
pause
