@REM Crea la base de datos y el usuario del microservicio en el MySQL de Laragon.
@REM Necesitas saber la contraseña de root (usuario con el que entras a phpMyAdmin).
@echo off
setlocal
set "MYSQL=C:\laragon\bin\mysql\mysql-8.4.3-winx64\bin\mysql.exe"
if not exist "%MYSQL%" set "MYSQL=mysql.exe"

echo.
echo Creando base de datos panalsuite en MySQL de Laragon...
set /p "ROOTPWD=Contraseña de root de MySQL: "
if defined ROOTPWD (
    "%MYSQL%" -u root -p%ROOTPWD% < "%~dp0setup-db.sql"
) else (
    "%MYSQL%" -u root < "%~dp0setup-db.sql"
)
if errorlevel 1 (
    echo.
    echo ERROR: no se pudo conectar. Revisa la contraseña o que MySQL este corriendo en Laragon.
) else (
    echo.
    echo Listo. Usuario: panalsuite / contraseña: panalsuite
)
echo.
pause
