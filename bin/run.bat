@echo off
chcp 65001 >nul
rem iot-hmi startup script for Windows
rem Usage: run.bat [profile]   default dev, use prod for production

cd /d %~dp0..
set APP_DIR=iot-admin\target
set APP_FILE=
for %%f in (%APP_DIR%\iot-admin*.jar) do set APP_FILE=%%f

if "%APP_FILE%"=="" (
    echo [ERROR] Build output not found. Run: mvn -DskipTests clean package
    pause
    exit /b 1
)

if "%~1"=="" (set PROFILE=dev) else (set PROFILE=%~1)
set JAVA_OPTS=-Xms256m -Xmx1024m -XX:MetaspaceSize=128m -XX:MaxMetaspaceSize=512m

echo [INFO] Starting iot-hmi, profile=%PROFILE%
java %JAVA_OPTS% -jar %APP_FILE% --spring.profiles.active=%PROFILE%
