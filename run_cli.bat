@echo off
title Smart Parking System - CLI Mode

echo Compiling...
set SRC=src
set OUT=out
if not exist %OUT% mkdir %OUT%

javac -d %OUT% -cp %SRC% -sourcepath %SRC% src\Main.java

echo.
java -cp %OUT% Main
pause
