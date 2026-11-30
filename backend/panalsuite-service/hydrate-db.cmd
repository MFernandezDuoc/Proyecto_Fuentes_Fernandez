@REM Hidrata la BD panalsuite con datos aleatorios (por defecto 100 tickets y 20 usuarios).
@REM Uso: hydrate-db.cmd [cantidad_tickets] [cantidad_usuarios]
@REM Ejemplo: hydrate-db.cmd 60 12
@REM
@REM Credenciales: se usan las mismas variables del backend, con valores por defecto.
@REM   PANALSUIT_DB_HOST, PANALSUIT_DB_PORT, PANALSUIT_DB_USER, PANALSUIT_DB_PASSWORD
@echo off
setlocal

set "MYSQL=C:\laragon\bin\mysql\mysql-8.4.3-winx64\bin\mysql.exe"
if not exist "%MYSQL%" set "MYSQL=mysql.exe"

set "DBHOST=localhost"
if defined PANALSUIT_DB_HOST set "DBHOST=%PANALSUIT_DB_HOST%"
set "DBPORT=3306"
if defined PANALSUIT_DB_PORT set "DBPORT=%PANALSUIT_DB_PORT%"
set "DBUSER=panalsuite"
if defined PANALSUIT_DB_USER set "DBUSER=%PANALSUIT_DB_USER%"
set "DBPASS=panalsuite"
if defined PANALSUIT_DB_PASSWORD set "DBPASS=%PANALSUIT_DB_PASSWORD%"
set "DBNAME=panalsuite"

set "TICKETS=%~1"
if "%TICKETS%"=="" set "TICKETS=100"
set "USERS=%~2"
if "%USERS%"=="" set "USERS=20"

set "TMP=%TEMP%\panalsuite-hydrate-%RANDOM%.sql"
> "%TMP%" (
    echo SET @hyd_tickets = %TICKETS%;
    echo SET @hyd_users = %USERS%;
    type "%~dp0hydrate-db.sql"
)

echo Hidrando %DBNAME% con %TICKETS% tickets y %USERS% usuarios...
"%MYSQL%" -h %DBHOST% -P %DBPORT% -u %DBUSER% -p%DBPASS% %DBNAME% < "%TMP%"
if errorlevel 1 (
    echo ERROR: no se pudo hidratar. Revisa host, puerto, usuario y contraseña.
) else (
    echo Base de datos hidratada correctamente.
)
del "%TMP%" >nul 2>&1
echo.
