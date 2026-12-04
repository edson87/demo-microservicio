@echo off
setlocal EnableExtensions EnableDelayedExpansion
title Microservices Demo - arranque

rem ---------------------------------------------------------------------------
rem  Arranca Login (8081), Microservice A (8082) y API Gateway (8080)
rem  usando un JDK 17 o superior, aunque JAVA_HOME apunte a un JDK viejo.
rem
rem  Uso:  start-all.cmd
rem        start-all.cmd --no-pause
rem ---------------------------------------------------------------------------

set "ROOT=%~dp0"
if "%ROOT:~-1%"=="\" set "ROOT=%ROOT:~0,-1%"
set "JDK="

rem 1) JAVA_HOME actual, si es 17 o superior
if defined JAVA_HOME call :check_jdk "%JAVA_HOME%"

rem 2) El java que este en el PATH
if not defined JDK (
    for /f "delims=" %%J in ('where java 2^>nul') do (
        if not defined JDK call :check_java "%%J" ""
    )
)

rem 3) Directorios de instalacion habituales
if not defined JDK (
    for %%B in (
        "C:\Program Files\Microsoft"
        "C:\Program Files\Eclipse Adoptium"
        "C:\Program Files\Java"
        "C:\Program Files\Amazon Corretto"
        "C:\Program Files\Zulu"
    ) do (
        if exist "%%~B" (
            for /d %%D in ("%%~B\jdk*") do (
                if not defined JDK call :check_jdk "%%~D"
            )
        )
    )
)

if not defined JDK (
    echo.
    echo [ERROR] No se encontro un JDK 17 o superior.
    echo Instala un JDK 17+ o define JAVA_HOME apuntando a su carpeta.
    echo.
    pause
    exit /b 1
)

echo.
echo JDK seleccionado: !JDK!
echo.

rem Aviso si los puertos ya estan ocupados
for %%P in (8080 8081 8082) do (
    for /f "tokens=*" %%L in ('netstat -ano ^| findstr /c:":%%P " ^| findstr /c:"LISTENING"') do (
        echo [AVISO] El puerto %%P ya esta en uso. Cierra ese proceso antes de continuar.
    )
)

echo Abriendo las tres ventanas...
set "JAVA_HOME=!JDK!"
start "Login 8081" /d "%ROOT%\Login\Login" cmd /k mvnw.cmd spring-boot:run
ping -n 3 127.0.0.1 >nul 2>&1
start "Microservice A 8082" /d "%ROOT%\microserviceA\microserviceA" cmd /k mvnw.cmd spring-boot:run
ping -n 3 127.0.0.1 >nul 2>&1
start "API Gateway 8080" /d "%ROOT%\api-gatewat\api-gatewat" cmd /k mvnw.cmd spring-boot:run

echo.
echo Espera a que los tres servicios terminen de arrancar y abre:
echo    http://localhost:8080
echo.
echo Para detenerlos: pulsa Ctrl+C en cada ventana.
echo.

if /i not "%~1"=="--no-pause" pause
exit /b 0

rem ---------------------------------------------------------------------------
rem  :check_jdk  ruta del JDK  -> valida bin\java.exe y la version
rem  :check_java ruta del java.exe [ruta del JAVA_HOME]
rem ---------------------------------------------------------------------------
:check_jdk
set "CAND=%~1"
if "%CAND%"=="" exit /b 1
if not exist "%CAND%\bin\java.exe" exit /b 1
call :check_java "%CAND%\bin\java.exe" "%CAND%"
exit /b %errorlevel%

:check_java
set "EXE=%~1"
set "HOME=%~2"
if not exist "%EXE%" exit /b 1
"%EXE%" -version > "%TEMP%\msdemo-jdkver.txt" 2>&1
set "VER="
for /f "tokens=3" %%V in ('findstr /i "version" "%TEMP%\msdemo-jdkver.txt"') do (
    if not defined VER set "VER=%%~V"
)
if not defined VER exit /b 1
for /f "tokens=1 delims=." %%M in ("!VER!") do set "MAJOR=%%M"
if "!MAJOR!"=="1" for /f "tokens=2 delims=." %%M in ("!VER!") do set "MAJOR=%%M"
if not defined MAJOR exit /b 1
if !MAJOR! LSS 17 exit /b 1
if "%HOME%"=="" (
    for %%H in ("%EXE%") do set "HOME=%%~dpH.."
    for %%H in ("!HOME!") do set "HOME=%%~fH"
)
if "%HOME%"=="" exit /b 1
set "JDK=%HOME%"
exit /b 0
