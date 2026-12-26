#!/bin/sh
set -e
cd "$(dirname "$0")"
rm -rf data out
CP=lib/h2-2.4.240.jar
javac -d out -cp "$CP" src/warehouse/*.java test/ValidationRunner.java
echo "--- First run ---"; java -cp "out:$CP" warehouse.Main
echo "--- Second run: data is already saved ---"; java -cp "out:$CP" warehouse.Main
echo "--- Tests ---"; java -cp "out:$CP" ValidationRunner
