@echo off
where gradle >nul 2>nul
if errorlevel 1 (
  echo Gradle is not installed. Open this project in IntelliJ IDEA and import the Gradle project,
  echo or install Gradle 9.2.1 and run: gradle clean build
  exit /b 1
)
gradle %*
