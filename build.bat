@echo off
rem Gradle 9 + Loom 1.19 нужен запуск на JDK 25, байткод собирается под Java 21.
setlocal
if not defined JAVA_HOME (
    for /d %%D in ("%ProgramFiles%\Java\jdk-25*") do if exist "%%D\bin\java.exe" set "JAVA_HOME=%%D"
)
if not defined JAVA_HOME (
    for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\jdk-25*") do if exist "%%D\bin\java.exe" set "JAVA_HOME=%%D"
)
if not defined JAVA_HOME (
    for /d %%D in ("%ProgramFiles%\JetBrains\IntelliJ IDEA*") do if exist "%%D\jbr\bin\java.exe" set "JAVA_HOME=%%D\jbr"
)
if not defined JAVA_HOME (
    echo [KillSound] JAVA_HOME is not set. Install JDK 25 and set JAVA_HOME.
    exit /b 1
)
call "%~dp0gradlew.bat" %*
