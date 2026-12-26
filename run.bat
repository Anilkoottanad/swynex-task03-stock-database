@echo off
cd /d "%~dp0"
if exist data rmdir /s /q data
if exist out rmdir /s /q out
javac -d out -cp "lib\h2-2.4.240.jar" src\warehouse\*.java test\ValidationRunner.java || goto end
echo --- First run ---
java -cp "out;lib\h2-2.4.240.jar" warehouse.Main || goto end
echo --- Second run: data is already saved ---
java -cp "out;lib\h2-2.4.240.jar" warehouse.Main || goto end
echo --- Tests ---
java -cp "out;lib\h2-2.4.240.jar" ValidationRunner
:end
pause
