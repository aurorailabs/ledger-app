@echo off
if not "%1"=="min" start /min cmd /c "%~f0" min & exit
setlocal enabledelayedexpansion
REM Ledger App Launcher
REM This batch file launches the Ledger App Launcher GUI from the JAR file
REM Window is minimized automatically

REM Get the directory where this batch file is located
set SCRIPT_DIR=%~dp0
cd /d "%SCRIPT_DIR%"

REM Find the JAR file (should be in the same directory)
set JAR_FILE=ledger-app-0.0.1-SNAPSHOT.jar

REM Check if JAR file exists
if not exist "%JAR_FILE%" (
    echo.
    echo ERROR: JAR file not found: %JAR_FILE%
    echo.
    echo Please ensure the JAR file is in the same directory as this batch file.
    echo.
    pause
    exit /b 1
)

REM Try to find Java
set JAVA_EXE=java
where %JAVA_EXE% >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    REM Verify it works
    %JAVA_EXE% -version >nul 2>&1
    if %ERRORLEVEL% EQU 0 goto :found_java
)

REM Try JAVA_HOME
if defined JAVA_HOME (
    set JAVA_EXE=%JAVA_HOME%\bin\java.exe
    if exist "%JAVA_EXE%" (
        "%JAVA_EXE%" -version >nul 2>&1
        if %ERRORLEVEL% EQU 0 goto :found_java
    )
)

REM Search in C:\Program Files\Java (any version)
if exist "C:\Program Files\Java" (
    for /d %%D in ("C:\Program Files\Java\*") do (
        if exist "%%D\bin\java.exe" (
            set "JAVA_EXE=%%D\bin\java.exe"
            "!JAVA_EXE!" -version >nul 2>&1
            if !ERRORLEVEL! EQU 0 (
                goto :found_java
            )
        )
    )
)

REM Search in C:\Program Files (x86)\Java (any version)
if exist "C:\Program Files (x86)\Java" (
    for /d %%D in ("C:\Program Files (x86)\Java\*") do (
        if exist "%%D\bin\java.exe" (
            set "JAVA_EXE=%%D\bin\java.exe"
            "!JAVA_EXE!" -version >nul 2>&1
            if !ERRORLEVEL! EQU 0 (
                goto :found_java
            )
        )
    )
)

REM Try specific common paths as fallback (prioritize jdk-21 since user has it)
if exist "C:\Program Files\Java\jdk-21\bin\java.exe" (
    set JAVA_EXE=C:\Program Files\Java\jdk-21\bin\java.exe
    goto :found_java
)
if exist "C:\Program Files\Java\jre-21\bin\java.exe" (
    set JAVA_EXE=C:\Program Files\Java\jre-21\bin\java.exe
    goto :found_java
)
if exist "C:\Program Files\Java\jdk-17\bin\java.exe" (
    set JAVA_EXE=C:\Program Files\Java\jdk-17\bin\java.exe
    goto :found_java
)
if exist "C:\Program Files\Java\jre-17\bin\java.exe" (
    set JAVA_EXE=C:\Program Files\Java\jre-17\bin\java.exe
    goto :found_java
)
if exist "C:\Program Files (x86)\Java\jre-17\bin\java.exe" (
    set JAVA_EXE=C:\Program Files (x86)\Java\jre-17\bin\java.exe
    goto :found_java
)

echo.
echo ERROR: Java not found!
echo.
echo Please ensure Java 17 or later is installed.
echo Java should be in: C:\Program Files\Java
echo.
echo To verify, run: dir "C:\Program Files\Java"
echo.
pause
exit /b 1

:found_java

:found_java

REM Launch the Launcher
REM For Spring Boot executable JARs, we need to use -jar with loader.main property
REM Method 1: Use jar launcher with custom main class
"%JAVA_EXE%" -Dloader.main=com.ledger.Launcher -jar "%JAR_FILE%"
if %ERRORLEVEL% EQU 0 goto :end

REM Method 2: Try using PropertiesLauncher directly (if loader is accessible)
"%JAVA_EXE%" -cp "%JAR_FILE%" org.springframework.boot.loader.PropertiesLauncher --loader.main=com.ledger.Launcher
if %ERRORLEVEL% EQU 0 goto :end

REM Method 3: Try JarLauncher with custom main
"%JAVA_EXE%" -cp "%JAR_FILE%" org.springframework.boot.loader.JarLauncher --loader.main=com.ledger.Launcher
if %ERRORLEVEL% EQU 0 goto :end

REM If all methods failed, show error
echo.
echo ========================================
echo ERROR: Could not launch the application
echo ========================================
echo.
echo Java found at: %JAVA_EXE%
echo JAR file: %JAR_FILE%
echo.
echo Possible issues:
echo 1. Java version might be incompatible
echo 2. JAR file might be corrupted
echo 3. Launcher class might not be in JAR
echo.
echo To diagnose the issue, run: test-launcher.bat
echo.
pause
exit /b 1

:end
endlocal

