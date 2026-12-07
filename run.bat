@echo off
cd /d "%~dp0"
if not exist build mkdir build
if not exist build\classes mkdir build\classes
dir /s /b src\main\java\*.java > build\sources.txt
javac --release 17 -encoding UTF-8 -d build\classes @build\sources.txt
if errorlevel 1 exit /b 1
java -cp build\classes hotelhub.Main %*
