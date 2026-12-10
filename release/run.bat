@echo off
cd /d "%~dp0"
java -jar RentTracker.jar
if errorlevel 1 (
    echo.
    echo Could not start Rent Tracker. Please install Java 11 or newer.
    pause
)