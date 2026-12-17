@echo off
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
echo Compiling Blood Donor Management System...
javac -cp "lib\mysql-connector-j-9.7.0.jar" -d out @sources.txt
if errorlevel 1 (
    del sources.txt
    echo Compilation failed!
    pause
    exit /b 1
)
del sources.txt
echo Running Blood Donor Management System...
java -cp "out;lib\mysql-connector-j-9.7.0.jar" main.BloodDonorApplication
