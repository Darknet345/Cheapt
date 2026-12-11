@echo off
setlocal
where gradle >nul 2>nul
if errorlevel 1 (
  echo Gradle 9.2.1 is not installed or is not in PATH.
  echo Open this folder in IntelliJ IDEA and run Tasks ^> build ^> build,
  echo or install Gradle 9.2.1 and retry.
  exit /b 1
)
call gradle clean build
if errorlevel 1 exit /b 1
if not exist mods mkdir mods
copy /Y "build\libs\frost-client-1.0.0.jar" "mods\frost-client-1.0.0.jar"
if errorlevel 1 exit /b 1
echo.
echo FROST Client JAR copied to mods\
endlocal
