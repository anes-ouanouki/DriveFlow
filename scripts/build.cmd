@echo off
cd /d "%~dp0.."
call mvnw.cmd resources:resources compiler:compile compiler:testCompile dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lib
if errorlevel 1 exit /b 1
python scripts/assemble.py
