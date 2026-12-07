@echo off
cd /d "%~dp0"
call run.bat --acceptance
if errorlevel 1 exit /b 1
dir /s /b src\test\java\*.java > build\tests.txt
javac --release 17 -encoding UTF-8 -cp build\classes -d build\classes @build\tests.txt
if errorlevel 1 exit /b 1
java -cp build\classes hotelhub.BusinessRulesTest
