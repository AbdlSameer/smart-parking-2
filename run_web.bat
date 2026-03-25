@echo off
title Smart Parking System - Web Mode

echo Compiling...
set SRC=src
set OUT=out
if not exist %OUT% mkdir %OUT%

for /r %SRC% %%f in (*.java) do (
    javac -d %OUT% -cp %SRC% "%%f" 2>nul
)

:: Final compile pass to resolve cross-package deps
javac -d %OUT% -cp %SRC% -sourcepath %SRC% src\Main.java

echo.
echo Starting web server...
echo Open your browser at: http://localhost:8080
echo.
java -cp %OUT% Main --web
pause
