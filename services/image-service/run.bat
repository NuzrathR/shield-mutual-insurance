@echo off
setlocal EnableExtensions EnableDelayedExpansion
title Shield Mutual - image-service

REM ============================================================
REM  image-service - standalone local runner (Docker)
REM  Each member can run only this service on their own PC.
REM  Full details: MANUAL_RUN.txt in this folder.
REM ============================================================

set "SERVICE_NAME=image-service"
set "SERVICE_LABEL=Image Management Service"
set "CONTAINER_NAME=shield-image-local"
set "IMAGE_NAME=shield-image-service:local"
set "DB_CONTAINER=shield-image-db"
set "DB_VOLUME=shield-image-pgdata"
set "NETWORK_NAME=shield-image-net"
set "APP_PORT=8080"
set "DEFAULT_HOST_PORT=8083"
set "HEALTH_PATH=/api/images/health"
set "INIT_POLICY_TABLE=0"

set "ROOT=%~dp0"
cd /d "%ROOT%"
set "ENV_FILE=%ROOT%.env"
set "ENV_EXAMPLE=%ROOT%.env.example"
set "MANUAL_FILE=%ROOT%MANUAL_RUN.txt"

if "%~1"=="" goto :MENU
if /i "%~1"=="start" goto :DO_START
if /i "%~1"=="stop" goto :DO_STOP
if /i "%~1"=="restart" goto :DO_RESTART
if /i "%~1"=="status" goto :DO_STATUS
if /i "%~1"=="logs" goto :DO_LOGS
if /i "%~1"=="env" goto :DO_ENV
if /i "%~1"=="manual" goto :DO_MANUAL
if /i "%~1"=="test" goto :DO_TEST
if /i "%~1"=="check" goto :DO_CHECK
if /i "%~1"=="help" goto :USAGE
if /i "%~1"=="--help" goto :USAGE
if /i "%~1"=="-h" goto :USAGE
echo [ERROR] Unknown command: %~1
call :USAGE
exit /b 1

REM ============================================================
REM  Interactive menu (double-click run.bat)
REM ============================================================
:MENU
cls
echo ============================================================
echo   Shield Mutual - %SERVICE_LABEL%
echo   Standalone local runner (%SERVICE_NAME%)
echo ============================================================
echo.
echo   1. Start / rebuild this service  (Docker)
echo   2. Stop this service
echo   3. Restart
echo   4. Status + health URL
echo   5. Logs
echo   6. Edit .env
echo   7. Open MANUAL_RUN.txt
echo   8. Run Maven tests (needs Java 21 + Maven)
echo   0. Exit
echo.
set "MENU_CHOICE="
set /p "MENU_CHOICE=Choose an option: "
if "%MENU_CHOICE%"=="1" goto :MENU_START
if "%MENU_CHOICE%"=="2" goto :MENU_STOP
if "%MENU_CHOICE%"=="3" goto :MENU_RESTART
if "%MENU_CHOICE%"=="4" goto :MENU_STATUS
if "%MENU_CHOICE%"=="5" goto :MENU_LOGS
if "%MENU_CHOICE%"=="6" goto :MENU_ENV
if "%MENU_CHOICE%"=="7" goto :MENU_MANUAL
if "%MENU_CHOICE%"=="8" goto :MENU_TEST
if "%MENU_CHOICE%"=="0" exit /b 0
goto :MENU

:MENU_START
call :DO_START
pause
goto :MENU

:MENU_STOP
call :DO_STOP
pause
goto :MENU

:MENU_RESTART
call :DO_STOP
call :DO_START
pause
goto :MENU

:MENU_STATUS
call :DO_STATUS
pause
goto :MENU

:MENU_LOGS
call :DO_LOGS
pause
goto :MENU

:MENU_ENV
call :DO_ENV
goto :MENU

:MENU_MANUAL
call :DO_MANUAL
goto :MENU

:MENU_TEST
call :DO_TEST
pause
goto :MENU

REM ============================================================
REM  Commands
REM ============================================================
:DO_START
echo.
echo ============================================================
echo   Starting %SERVICE_NAME% (standalone local container)
echo ============================================================
call :CHECK_DOCKER
if errorlevel 1 exit /b 1
call :ENSURE_ENV
if errorlevel 1 exit /b 1
call :LOAD_ENV
if errorlevel 1 exit /b 1
call :START_DB
if errorlevel 1 exit /b 1
call :BUILD_IMAGE
if errorlevel 1 exit /b 1
call :START_APP
if errorlevel 1 exit /b 1
call :WAIT_HEALTHY
if errorlevel 1 exit /b 1
call :SHOW_STATUS
exit /b 0

:DO_STOP
call :CHECK_DOCKER
if errorlevel 1 exit /b 1
echo [INFO] Stopping and removing %CONTAINER_NAME%...
docker rm -f "%CONTAINER_NAME%" >nul 2>&1
echo [INFO] Stopping local PostgreSQL container %DB_CONTAINER% (data volume is kept)...
docker stop "%DB_CONTAINER%" >nul 2>&1
echo [OK] %SERVICE_NAME% stopped. Data in volume %DB_VOLUME% is preserved.
exit /b 0

:DO_RESTART
call :DO_STOP
if errorlevel 1 exit /b 1
call :DO_START
exit /b !errorlevel!

:DO_STATUS
call :CHECK_DOCKER
if errorlevel 1 exit /b 1
call :ENSURE_ENV
if errorlevel 1 exit /b 1
call :LOAD_ENV
call :SHOW_STATUS
exit /b 0

:DO_LOGS
call :CHECK_DOCKER
if errorlevel 1 exit /b 1
docker logs --tail 120 "%CONTAINER_NAME%" 2>&1
exit /b 0

:DO_ENV
call :ENSURE_ENV
if errorlevel 1 exit /b 1
echo [INFO] Opening .env in Notepad. Save and close Notepad when done.
start "" /wait notepad "%ENV_FILE%"
exit /b 0

:DO_MANUAL
if exist "%MANUAL_FILE%" (
    start "" notepad "%MANUAL_FILE%"
) else (
    echo [WARN] MANUAL_RUN.txt was not found in: %ROOT%
)
exit /b 0

:DO_TEST
echo [INFO] Running Maven tests for %SERVICE_NAME%...
call :ENSURE_ENV
if errorlevel 1 exit /b 1
call :LOAD_ENV
if not defined SQS_QUEUE_URL (
    echo [ERROR] SQS_QUEUE_URL is required by image-service tests. Add it to .env.
    exit /b 1
)
if exist "%ROOT%mvnw.cmd" (
    call "%ROOT%mvnw.cmd" -B test
    exit /b !errorlevel!
)
where mvn >nul 2>&1
if errorlevel 1 (
    echo [WARN] Maven is not installed. Install Java 21 + Maven, or run tests in GitHub Actions.
    exit /b 1
)
call mvn -B test
exit /b !errorlevel!

:DO_CHECK
call :CHECK_DOCKER
if errorlevel 1 exit /b 1
call :ENSURE_ENV
if errorlevel 1 exit /b 1
call :LOAD_ENV
echo [OK] Docker and .env checks passed.
echo      Service  : %SERVICE_NAME%
echo      Image    : %IMAGE_NAME%
echo      App URL  : http://localhost:%HOST_PORT%%HEALTH_PATH%
echo      Local DB : %DB_CONTAINER% (postgres:17-alpine)
exit /b 0

REM ============================================================
REM  Preflight checks
REM ============================================================
:CHECK_DOCKER
where docker >nul 2>&1
if errorlevel 1 (
    echo.
    echo [ERROR] Docker CLI not found. Install Docker Desktop and reopen this window.
    exit /b 1
)
docker info >nul 2>&1
if errorlevel 1 (
    echo.
    echo [ERROR] Docker is not running. Start Docker Desktop, wait until it is ready,
    echo         then try again.
    exit /b 1
)
exit /b 0

:ENSURE_ENV
if not exist "%ENV_FILE%" (
    if not exist "%ENV_EXAMPLE%" (
        echo [ERROR] .env.example not found in: %ROOT%
        exit /b 1
    )
    copy /y "%ENV_EXAMPLE%" "%ENV_FILE%" >nul
    echo [INFO] .env was missing - created it from .env.example
)
findstr /r /i /c:"^DB_URL=." "%ENV_FILE%" >nul
if errorlevel 1 (
    echo [ERROR] DB_URL is missing or empty in .env
    exit /b 1
)
findstr /r /i /c:"^DB_USERNAME=." "%ENV_FILE%" >nul
if errorlevel 1 (
    echo [ERROR] DB_USERNAME is missing or empty in .env
    exit /b 1
)
findstr /r /i /c:"^DB_PASSWORD=." "%ENV_FILE%" >nul
if errorlevel 1 (
    echo [ERROR] DB_PASSWORD is missing or empty in .env
    exit /b 1
)
exit /b 0

:LOAD_ENV
set "HOST_PORT="
set "DB_USER="
set "DB_PASS="
set "SQS_QUEUE_URL="
for /f "usebackq eol=# tokens=1,* delims==" %%A in ("%ENV_FILE%") do (
    if /i "%%A"=="HOST_PORT" set "HOST_PORT=%%B"
    if /i "%%A"=="DB_USERNAME" set "DB_USER=%%B"
    if /i "%%A"=="DB_PASSWORD" set "DB_PASS=%%B"
    if /i "%%A"=="SQS_QUEUE_URL" set "SQS_QUEUE_URL=%%B"
)
if not defined HOST_PORT set "HOST_PORT=%DEFAULT_HOST_PORT%"
if not defined DB_USER set "DB_USER=shieldadmin"
if not defined DB_PASS set "DB_PASS=shieldlocal"
exit /b 0

:START_DB
echo [INFO] Ensuring local PostgreSQL container (%DB_CONTAINER%)...
docker network inspect "%NETWORK_NAME%" >nul 2>&1
if errorlevel 1 docker network create "%NETWORK_NAME%" >nul
set "DB_RUNNING="
for /f "delims=" %%S in ('docker inspect --format "{{.State.Running}}" "%DB_CONTAINER%" 2^>nul') do set "DB_RUNNING=%%S"
if /i "!DB_RUNNING!"=="true" (
    echo [INFO] Local PostgreSQL is already running.
) else (
    if /i "!DB_RUNNING!"=="false" (
        echo [INFO] Starting existing local PostgreSQL container...
        docker start "%DB_CONTAINER%" >nul
        if errorlevel 1 (
            echo [ERROR] Could not start %DB_CONTAINER%.
            exit /b 1
        )
    ) else (
        echo [INFO] Creating local PostgreSQL container...
        docker run -d --name "%DB_CONTAINER%" --restart unless-stopped ^
            --network "%NETWORK_NAME%" ^
            -e POSTGRES_DB=shieldmutualdb ^
            -e "POSTGRES_USER=%DB_USER%" ^
            -e "POSTGRES_PASSWORD=%DB_PASS%" ^
            -v "%DB_VOLUME%:/var/lib/postgresql/data" ^
            postgres:17-alpine >nul
        if errorlevel 1 (
            echo [ERROR] Could not create local PostgreSQL container %DB_CONTAINER%.
            exit /b 1
        )
    )
)
echo [INFO] Waiting for PostgreSQL to accept connections...
set /a DB_WAIT=0
:DB_WAIT_LOOP
docker exec "%DB_CONTAINER%" pg_isready -U %DB_USER% -d shieldmutualdb >nul 2>&1
if not errorlevel 1 goto :DB_READY
set /a DB_WAIT+=1
if !DB_WAIT! geq 60 (
    echo [ERROR] Local PostgreSQL did not become ready in time.
    docker logs --tail 40 "%DB_CONTAINER%"
    exit /b 1
)
ping -n 2 127.0.0.1 >nul
goto :DB_WAIT_LOOP
:DB_READY
if /i "%INIT_POLICY_TABLE%"=="1" call :INIT_POLICY
exit /b !errorlevel!

:INIT_POLICY
docker exec -i "%DB_CONTAINER%" psql -U %DB_USER% -d shieldmutualdb -v ON_ERROR_STOP=1 -c "CREATE TABLE IF NOT EXISTS policies (id BIGSERIAL PRIMARY KEY, policy_number VARCHAR(50) NOT NULL UNIQUE, customer_id BIGINT NOT NULL, policy_type VARCHAR(100) NOT NULL, premium_amount NUMERIC(12,2) NOT NULL, coverage_amount NUMERIC(12,2) NOT NULL, start_date DATE NOT NULL, end_date DATE NOT NULL, status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE', created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP);" >nul
if errorlevel 1 (
    echo [ERROR] Could not initialize the policies table in %DB_CONTAINER%.
    exit /b 1
)
echo [INFO] policies table is ready.
exit /b 0

:BUILD_IMAGE
echo [INFO] Building %IMAGE_NAME% from %ROOT%...
docker build -t "%IMAGE_NAME%" .
if errorlevel 1 (
    echo [ERROR] Docker build failed for %SERVICE_NAME%.
    exit /b 1
)
exit /b 0

:START_APP
echo [INFO] Starting %CONTAINER_NAME% on http://localhost:%HOST_PORT% ...
docker rm -f "%CONTAINER_NAME%" >nul 2>&1
docker run -d --name "%CONTAINER_NAME%" --restart unless-stopped ^
    --network "%NETWORK_NAME%" ^
    --add-host=host.docker.internal:host-gateway ^
    -p "%HOST_PORT%:%APP_PORT%" ^
    --env-file "%ENV_FILE%" ^
    --health-cmd "wget -qO- http://localhost:%APP_PORT%%HEALTH_PATH% >/dev/null 2>&1 || exit 1" ^
    --health-interval 15s --health-timeout 5s --health-retries 8 --health-start-period 30s ^
    "%IMAGE_NAME%" >nul
if errorlevel 1 (
    echo [ERROR] Could not start container %CONTAINER_NAME%.
    echo         Is host port %HOST_PORT% already in use? Stop the full stack ^(root run.bat stop^)
    echo         or change HOST_PORT in .env and try again.
    exit /b 1
)
exit /b 0

:WAIT_HEALTHY
echo.
echo [INFO] Waiting for %SERVICE_NAME% to become healthy ^(up to ~2 minutes^)...
set "WAIT_I=0"
:WAIT_LOOP
set "HSTATUS="
set "RUNNING="
for /f "delims=" %%H in ('docker inspect --format "{{.State.Health.Status}}" "%CONTAINER_NAME%" 2^>nul') do set "HSTATUS=%%H"
for /f "delims=" %%R in ('docker inspect --format "{{.State.Running}}" "%CONTAINER_NAME%" 2^>nul') do set "RUNNING=%%R"
if /i "!HSTATUS!"=="healthy" goto :WAIT_OK
if /i "!HSTATUS!"=="unhealthy" goto :WAIT_BAD
if /i "!RUNNING!"=="false" goto :WAIT_BAD
set /a WAIT_I+=1
if !WAIT_I! geq 24 goto :WAIT_BAD
echo    ... waiting ^(!WAIT_I!/24^)
ping -n 6 127.0.0.1 >nul
goto :WAIT_LOOP
:WAIT_OK
echo [OK] %SERVICE_NAME% is healthy.
exit /b 0
:WAIT_BAD
echo.
echo [ERROR] %SERVICE_NAME% did not become healthy.
echo --- Last 60 log lines ---------------------------------------
docker logs --tail 60 "%CONTAINER_NAME%" 2>&1
exit /b 1

:SHOW_STATUS
echo.
echo --- Container status ------------------------------------------
docker ps -a --filter "name=^/%CONTAINER_NAME%$" --format "table {{.Names}}\t{{.Image}}\t{{.Status}}\t{{.Ports}}"
echo.
echo --- Local PostgreSQL ------------------------------------------
docker ps -a --filter "name=^/%DB_CONTAINER%$" --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}"
echo.
echo   Service : %SERVICE_NAME%
echo   Health  : http://localhost:%HOST_PORT%%HEALTH_PATH%
echo   Logs    : run.bat logs
echo   Stop    : run.bat stop
echo.
echo   If a request needs another service, start it and set its URL in .env
echo   (for example CLAIM_SERVICE_URL=http://^<other-device-ip^>:8081^).
echo   See MANUAL_RUN.txt for details.
echo.
exit /b 0

:USAGE
echo Usage: run.bat [command]
echo.
echo   run.bat                  Open the interactive menu (double-click)
echo   run.bat start            Build and start only %SERVICE_NAME% (local Docker DB)
echo   run.bat stop             Stop this service and its local DB container
echo   run.bat restart          Stop, rebuild and start this service
echo   run.bat status           Show container status + health URL
echo   run.bat logs             Show last 120 log lines
echo   run.bat env              Open service .env in Notepad
echo   run.bat manual           Open MANUAL_RUN.txt
echo   run.bat test             Run Maven tests for this service (needs Maven)
echo   run.bat check            Check Docker + .env (does not start anything)
echo.
exit /b 0
