@echo off
set "GRADLE_VERSION=8.13"
set "GRADLE_ZIP=gradle-%GRADLE_VERSION%-bin.zip"
set "GRADLE_URL=https://services.gradle.org/distributions/%GRADLE_ZIP%"
set "TEMP_DIR=temp_gradle_install"

echo Creating temp directory...
if not exist "%TEMP_DIR%" mkdir "%TEMP_DIR%"

echo Downloading Gradle %GRADLE_VERSION%...
curl -L -o "%TEMP_DIR%\%GRADLE_ZIP%" "%GRADLE_URL%"

echo Unzipping Gradle...
powershell -Command "Expand-Archive -Path '%TEMP_DIR%\%GRADLE_ZIP%' -DestinationPath '%TEMP_DIR%'"

echo Generating wrapper...
"%TEMP_DIR%\gradle-%GRADLE_VERSION%\bin\gradle" wrapper

echo Cleaning up...
rmdir /s /q "%TEMP_DIR%"

echo Gradle wrapper restored.
