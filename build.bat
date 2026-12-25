@echo off
rem Compiles Clappy Bird and packages it as ClappyBird.jar (needs JDK 17+).
setlocal
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > out\sources.txt
javac --release 17 -encoding UTF-8 -d out @out\sources.txt
if errorlevel 1 (
  echo Build failed.
  exit /b 1
)
del out\sources.txt
echo Main-Class: clappybird.Main> out\manifest.txt
jar cfm ClappyBird.jar out\manifest.txt -C out clappybird -C . assets
del out\manifest.txt
echo Built ClappyBird.jar
