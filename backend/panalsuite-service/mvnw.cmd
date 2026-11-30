@REM Maven Wrapper para Windows.
@REM No requiere Maven instalado: descarga la version indicada en maven-wrapper.properties.
@echo off
setlocal

@REM El backend necesita JDK 21. Si JAVA_HOME no esta definido, se busca la
@REM instalacion tipica de Oracle JDK. Esto evita que el comando use un "java"
@REM roto del PATH (por ejemplo el acceso directo de Oracle).
if not defined JAVA_HOME (
    if exist "C:\Program Files\Java\jdk-21\bin\java.exe" set "JAVA_HOME=C:\Program Files\Java\jdk-21"
)

if not defined JAVA_HOME (
    echo ERROR: No se encontro JDK 21. Instala JDK 21 o define JAVA_HOME.
    exit /b 1
)

set "JAVACMD=%JAVA_HOME%\bin\java.exe"
if not exist "%JAVACMD%" (
    echo ERROR: JAVA_HOME no apunta a un JDK valido: %JAVA_HOME%
    exit /b 1
)

set "MAVEN_PROJECTBASEDIR=%~dp0"
if "%MAVEN_PROJECTBASEDIR:~-1%"=="\" set "MAVEN_PROJECTBASEDIR=%MAVEN_PROJECTBASEDIR:~0,-1%"
"%JAVACMD%" -Dmaven.multiModuleProjectDirectory="%MAVEN_PROJECTBASEDIR%" -cp "%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.jar" org.apache.maven.wrapper.MavenWrapperMain %*
exit /b %ERRORLEVEL%
