@echo off
setlocal

set "SCRIPT_DIR=%~dp0"
set "JAR=%SCRIPT_DIR%app\target\jenroth-app-0.1.0-SNAPSHOT.jar"

if not exist "%JAR%" (
    echo Error: "%JAR%" not found.
    echo Build the project first with: mvn package
    exit /b 1
)

if defined JAVA_HOME (
    set "JAVA_BIN=%JAVA_HOME%\bin\java.exe"
) else (
    set "JAVA_BIN=java"
)

"%JAVA_BIN%" -ea --enable-native-access=ALL-UNNAMED -jar "%JAR%" %*
exit /b %ERRORLEVEL%
