@echo off
set "JAVA_HOME=C:\Users\Admin\.jdks\temurin-21.0.10"
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo ====================================================================
echo Starting AI Logistics Incident Reporter [LOCAL PROFILE - OLLAMA]...
echo ====================================================================
call gradlew.bat bootRun --args="--spring.profiles.active=local"
