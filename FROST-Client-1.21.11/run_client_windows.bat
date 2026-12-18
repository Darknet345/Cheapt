@echo off
setlocal
where gradle >nul 2>nul
if errorlevel 1 (
  echo Gradle 9.2.1 is not installed or is not in PATH.
  echo Open this folder in IntelliJ IDEA and run the Gradle task: runClient.
  exit /b 1
)
gradle runClient
endlocal
