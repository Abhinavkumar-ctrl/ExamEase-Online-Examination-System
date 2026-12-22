@echo off
setlocal

where mvn >nul 2>nul
if %ERRORLEVEL% EQU 0 (
    mvn %*
    exit /b %ERRORLEVEL%
)

set "MVN_VERSION=3.9.9"
set "MVN_HOME=%USERPROFILE%\.m2\wrapper\dists\apache-maven-%MVN_VERSION%"
set "MVN_CMD=%MVN_HOME%\bin\mvn.cmd"
set "ZIP_FILE=%MVN_HOME%\maven.zip"
set "MVN_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MVN_VERSION%/apache-maven-%MVN_VERSION%-bin.zip"

if not exist "%MVN_CMD%" goto :download
goto :run

:download
echo Downloading Apache Maven %MVN_VERSION%...
if not exist "%MVN_HOME%" mkdir "%MVN_HOME%"
powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -Uri '%MVN_URL%' -OutFile '%ZIP_FILE%'; Expand-Archive -Path '%ZIP_FILE%' -DestinationPath '%MVN_HOME%' -Force; Remove-Item '%ZIP_FILE%' -Force"
if %ERRORLEVEL% NEQ 0 (
    echo Failed to download Maven %MVN_VERSION%.
    exit /b 1
)
if exist "%MVN_HOME%\apache-maven-%MVN_VERSION%\bin\mvn.cmd" (
    xcopy /E /I /Y "%MVN_HOME%\apache-maven-%MVN_VERSION%\*" "%MVN_HOME%\" >nul
    rmdir /S /Q "%MVN_HOME%\apache-maven-%MVN_VERSION%"
)

:run
call "%MVN_CMD%" %*
exit /b %ERRORLEVEL%
