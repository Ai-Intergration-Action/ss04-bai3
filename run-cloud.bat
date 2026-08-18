@echo off
set "JAVA_HOME=C:\Users\Admin\.jdks\temurin-21.0.10"
set "PATH=%JAVA_HOME%\bin;%PATH%"
if "%ROUTER_API_KEY%"=="" (
    set "ROUTER_API_KEY=sk-or-v1-demo-verification-key-sample-123456789"
)
echo ====================================================================
echo Starting AI Logistics Incident Reporter [CLOUD PROFILE - OPENROUTER]...
echo Active Model: google/gemini-2.5-flash
echo ====================================================================
call gradlew.bat bootRun --args="--spring.profiles.active=cloud"
