@echo off
setlocal
cd /d "%~dp0"

rem Use a JDK from PATH if available; otherwise use the JDK bundled with PyCharm.
where javac >nul 2>nul
if not errorlevel 1 goto compile

set "JBR=E:\pythonstu\pycharm\PyCharm 2022.3.3\jbr"
if not exist "%JBR%\bin\javac.exe" goto no_jdk
set "JAVAC=%JBR%\bin\javac.exe"
set "JAVA=%JBR%\bin\java.exe"
goto compile

:no_jdk
echo [ERROR] No JDK found. Install JDK 17 or edit run_game.bat.
pause
exit /b 1

:compile
if not exist out mkdir out
"%JAVAC%" -encoding UTF-8 -sourcepath src -d out src\snake\Main.java
if errorlevel 1 goto failed

"%JAVA%" -Dfile.encoding=UTF-8 -cp out snake.Main
if errorlevel 1 pause
exit /b 0

:failed
echo [ERROR] Compilation failed.
pause
exit /b 1
