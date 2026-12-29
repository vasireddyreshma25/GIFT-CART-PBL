@echo off
setlocal enabledelayedexpansion
title GIFT CART - All-in-One Launcher
pushd "%~dp0" || (
    echo [ERROR] Could not switch to project directory: "%~dp0"
    pause
    exit /b 1
)

echo ============================================================================
echo   GIFT CART - SMART COUPON MANAGEMENT FOR ONLINE SHOPPING
echo ============================================================================
echo.

REM ----------------------------------------------------------------------------
REM 1. Verify Project Root
REM ----------------------------------------------------------------------------
if not exist "pom.xml" (
    echo [ERROR] pom.xml not found in "%CD%".
    echo Keep GIFT_CART.bat inside the Gift Cart project root folder.
    pause
    exit /b 1
)

REM ----------------------------------------------------------------------------
REM 2. Locate and Verify Java (JDK 17+)
REM ----------------------------------------------------------------------------
if exist "C:\Users\phani\.jdks\jdk-21.0.13.1+2\bin\java.exe" (
    set "JAVA_HOME=C:\Users\phani\.jdks\jdk-21.0.13.1+2"
    set "PATH=!JAVA_HOME!\bin;!PATH!"
) else (
    for /d %%D in ("C:\Users\phani\.jdks\jdk-*") do (
        if exist "%%~fD\bin\java.exe" (
            set "JAVA_HOME=%%~fD"
            set "PATH=!JAVA_HOME!\bin;!PATH!"
        )
    )
)

where java >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Java was not found on this PC.
    echo Install JDK 17+ or set JAVA_HOME, then try again.
    pause
    exit /b 1
)

java -version >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Java was found but failed to execute.
    pause
    exit /b 1
)

REM ----------------------------------------------------------------------------
REM 3. Locate Maven
REM ----------------------------------------------------------------------------
set "MVN_CMD="
if exist "C:\Users\phani\.m2\apache-maven-3.9.9\bin\mvn.cmd" (
    set "MVN_CMD=C:\Users\phani\.m2\apache-maven-3.9.9\bin\mvn.cmd"
) else (
    where mvn >nul 2>&1
    if not errorlevel 1 set "MVN_CMD=mvn"
)

REM ----------------------------------------------------------------------------
REM 4. Mode Selection (Auto-starts Instant Website in 4 seconds)
REM ----------------------------------------------------------------------------
set "MODE=1"
if /i "%~1"=="mysql" set "MODE=2"
if /i "%~1"=="test" set "MODE=3"
if /i "%~1"=="build" set "MODE=4"

if "%~1"=="" (
    echo   [1] Start Website - Instant Mode ^(No DB password needed, Default in 4s^)
    echo   [2] Start Website - MySQL Mode   ^(Connects to MySQL on 127.0.0.1:3306^)
    echo   [3] Run Automated Tests          ^(mvn test^)
    echo   [4] Clean ^& Rebuild Package      ^(mvn clean package^)
    echo.
    choice /C 1234 /T 4 /D 1 /N /M "Press 1, 2, 3, or 4 (auto-starting [1] in 4 seconds): "
    set "MODE=!ERRORLEVEL!"
)

echo.
if "!MODE!"=="3" goto :RUN_TESTS
if "!MODE!"=="4" goto :REBUILD_JAR

set "SPRING_ARGS=--spring.profiles.active=h2"
if "!MODE!"=="2" (
    echo [MODE] MySQL Database Mode selected.
    powershell -NoProfile -ExecutionPolicy Bypass -Command "$t = Test-NetConnection -ComputerName 127.0.0.1 -Port 3306 -WarningAction SilentlyContinue; if (-not $t.TcpTestSucceeded) { exit 1 }"
    if errorlevel 1 (
        echo [ERROR] MySQL is not reachable on 127.0.0.1:3306.
        echo Please start the MySQL service or use Option [1] Instant Mode.
        pause
        exit /b 1
    )
    if "!DB_PASSWORD!"=="" (
        set /p DB_PASSWORD="Enter your MySQL root password: "
    )
    if "!DB_PASSWORD!"=="" (
        echo [ERROR] MySQL password cannot be empty.
        pause
        exit /b 1
    )
    set "SPRING_ARGS=--spring.datasource.password=!DB_PASSWORD!"
) else (
    echo [MODE] Instant Website Mode selected ^(H2 Embedded Database^).
)

REM ----------------------------------------------------------------------------
REM 5. Ensure JAR Exists
REM ----------------------------------------------------------------------------
if not exist "target\gift-cart-1.0.0.jar" (
    echo [1/4] Packaged JAR not found. Building application...
    if "!MVN_CMD!"=="" (
        echo [ERROR] target\gift-cart-1.0.0.jar is missing and Maven was not found.
        pause
        exit /b 1
    )
    call "!MVN_CMD!" package -DskipTests
    if errorlevel 1 (
        echo.
        echo [ERROR] Maven build failed. Please check the errors above.
        pause
        exit /b 1
    )
) else (
    echo [1/4] Found application package: target\gift-cart-1.0.0.jar
)

REM ----------------------------------------------------------------------------
REM 6. Port & Duplicate-Instance Check (8080-8090)
REM ----------------------------------------------------------------------------
set "APP_PORT=8080"
for /f "usebackq delims=" %%R in (`powershell -NoProfile -ExecutionPolicy Bypass -Command "$ports = 8080..8090; foreach ($p in $ports) { try { $resp = Invoke-WebRequest -Uri ('http://localhost:' + $p) -UseBasicParsing -TimeoutSec 2; if ($resp.Content -match 'GIFT CART') { Write-Output ('ALREADY_RUNNING:' + $p); exit 0 } } catch {} }; foreach ($p in $ports) { $busy = Get-NetTCPConnection -LocalPort $p -State Listen -ErrorAction SilentlyContinue; if (-not $busy) { Write-Output $p; exit 0 } }; Write-Output 'NO_PORT'"`) do set "PORT_CHECK=%%R"

if "!PORT_CHECK:~0,16!"=="ALREADY_RUNNING:" (
    set "RUNNING_PORT=!PORT_CHECK:~16!"
    echo [INFO] GIFT CART is already running on http://localhost:!RUNNING_PORT!
    echo Opening your browser...
    start "" "http://localhost:!RUNNING_PORT!"
    pause
    exit /b 0
)

if "!PORT_CHECK!"=="NO_PORT" (
    echo [ERROR] Ports 8080 through 8090 are all occupied by other apps.
    echo Close another server and try again.
    pause
    exit /b 1
)

if not "!PORT_CHECK!"=="" set "APP_PORT=!PORT_CHECK!"
if not "!APP_PORT!"=="8080" (
    echo [WARN] Port 8080 is busy. Automatically switching to port !APP_PORT!.
)

REM ----------------------------------------------------------------------------
REM 7. Ready-Wait Browser Launch & Server Startup
REM ----------------------------------------------------------------------------
echo [2/4] Waiting for http://localhost:!APP_PORT! to open browser automatically...
start "" /b powershell -NoProfile -ExecutionPolicy Bypass -Command "$url='http://localhost:!APP_PORT!'; for ($i=0; $i -lt 60; $i++) { try { $r = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 2; if ($r.StatusCode -eq 200) { Start-Process $url; exit 0 } } catch {}; Start-Sleep -Seconds 1 }; Write-Host '[WARN] Timed out waiting to auto-open browser. Visit' $url 'manually.'"

if not exist "logs" mkdir "logs"
set "LOG_FILE=logs\gift-cart-server.log"

echo [3/4] Starting GIFT CART Web Server on port !APP_PORT!...
echo [4/4] Log file: "%CD%\!LOG_FILE!"
echo.
echo   Website URL         : http://localhost:!APP_PORT!
echo   Demo Customer Login : customer@giftcart.com / Customer@123
echo   Demo Admin Login    : admin@giftcart.com    / Admin@123
echo.
echo   Keep this window open while using the website. Press Ctrl+C to stop.
echo ============================================================================
echo.

java -jar "target\gift-cart-1.0.0.jar" !SPRING_ARGS! --server.port=!APP_PORT! --logging.file.name="!LOG_FILE!"
set "APP_EXIT=!ERRORLEVEL!"

echo.
if not "!APP_EXIT!"=="0" (
    echo ============================================================================
    echo [ERROR] GIFT CART stopped with error exit code !APP_EXIT!.
    echo Troubleshooting:
    echo   1. Check "%CD%\!LOG_FILE!" for full details.
    echo   2. If using MySQL mode, verify your MySQL password and service status.
    echo   3. If using Instant mode, ensure no other process locked .\data\gift_cart_db.mv.db.
    echo ============================================================================
    pause
    exit /b !APP_EXIT!
)

echo Server stopped cleanly.
pause
exit /b 0

:RUN_TESTS
echo [MODE] Running Maven Test Suite...
if "!MVN_CMD!"=="" (
    echo [ERROR] Maven was not found on this PC.
    pause
    exit /b 1
)
call "!MVN_CMD!" test
if errorlevel 1 (
    echo.
    echo [ERROR] One or more tests failed.
    pause
    exit /b 1
)
echo.
echo [SUCCESS] All tests passed!
pause
exit /b 0

:REBUILD_JAR
echo [MODE] Cleaning and Rebuilding Application Package...
if "!MVN_CMD!"=="" (
    echo [ERROR] Maven was not found on this PC.
    pause
    exit /b 1
)
call "!MVN_CMD!" clean package -DskipTests
if errorlevel 1 (
    echo.
    echo [ERROR] Build failed.
    pause
    exit /b 1
)
echo.
echo [SUCCESS] Package rebuilt at target\gift-cart-1.0.0.jar
pause
exit /b 0
