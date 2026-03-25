#!/bin/bash
echo "Compiling..."
mkdir -p out
find src -name "*.java" > sources.txt
javac -d out -cp src @sources.txt
rm sources.txt
echo "Starting web server..."
echo "Open your browser at: http://localhost:8080"
echo
java -cp out Main --web
