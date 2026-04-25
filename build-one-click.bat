@echo off
setlocal
cd /d "%~dp0"

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\build.ps1"
set "BUILD_EXIT_CODE=%ERRORLEVEL%"

echo.
if "%BUILD_EXIT_CODE%"=="0" (
	echo Build finished successfully.
	echo Output: %~dp0build\libs\dynamic-island-1.0.0.jar
) else (
	echo Build failed with exit code %BUILD_EXIT_CODE%.
)

echo.
pause
exit /b %BUILD_EXIT_CODE%
