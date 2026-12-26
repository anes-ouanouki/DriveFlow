@echo off
cd /d "%~dp0"
java --enable-native-access=ALL-UNNAMED -jar target\bundle\DriveFlow.jar %*
