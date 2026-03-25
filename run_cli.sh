#!/bin/bash
echo "Compiling..."
mkdir -p out
javac -d out -cp src -sourcepath src src/Main.java
echo
java -cp out Main
