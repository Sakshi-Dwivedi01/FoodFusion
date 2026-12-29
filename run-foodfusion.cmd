@echo off
setlocal
if exist "%USERPROFILE%\.tools\jdk\jdk-21.0.13.1+2\bin\java.exe" set "JAVA_HOME=%USERPROFILE%\.tools\jdk\jdk-21.0.13.1+2"
if exist "%USERPROFILE%\.tools\jdk\jdk-21.0.13.1+2\bin\java.exe" set "PATH=%USERPROFILE%\.tools\jdk\jdk-21.0.13.1+2\bin;%PATH%"
if exist "%USERPROFILE%\.tools\maven\apache-maven-3.9.9\bin\mvn.cmd" set "M2_HOME=%USERPROFILE%\.tools\maven\apache-maven-3.9.9"
if exist "%USERPROFILE%\.tools\maven\apache-maven-3.9.9\bin\mvn.cmd" set "PATH=%USERPROFILE%\.tools\maven\apache-maven-3.9.9\bin;%PATH%"
cd /d "%~dp0"
echo Starting FoodFusion Food Ordering Server on http://localhost:8080 ...
if exist "target\foodfusion-1.0.0.jar" (
    java -jar "target\foodfusion-1.0.0.jar"
) else (
    call mvn spring-boot:run
)
if errorlevel 1 pause
