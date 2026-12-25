#!/bin/sh
# Compiles Clappy Bird and packages it as ClappyBird.jar (needs JDK 17+).
set -e
cd "$(dirname "$0")"
rm -rf out
mkdir out
javac --release 17 -encoding UTF-8 -d out $(find src -name '*.java')
echo "Main-Class: clappybird.Main" > out/manifest.txt
jar cfm ClappyBird.jar out/manifest.txt -C out clappybird -C . assets
rm out/manifest.txt
echo "Built ClappyBird.jar  (run: java -jar ClappyBird.jar [--windowed])"
