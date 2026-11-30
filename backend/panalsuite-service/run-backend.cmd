@REM Arranca el microservicio Spring Boot (puerto 8080, base /api).
@echo off
cd /d "%~dp0"
call mvnw.cmd spring-boot:run
pause
