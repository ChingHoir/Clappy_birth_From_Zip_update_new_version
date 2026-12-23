@echo off
rem Runs Clappy Bird. Pass --windowed to start in a window instead of full screen.
cd /d "%~dp0"
if not exist ClappyBird.jar call build.bat || exit /b 1
java -jar ClappyBird.jar %*
