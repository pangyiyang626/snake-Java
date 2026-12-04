@echo off
setlocal
cd /d "%~dp0"
chcp 65001 >nul

where javac >nul 2>nul
if not errorlevel 1 goto compile

set "JBR=E:\pythonstu\pycharm\PyCharm 2022.3.3\jbr"
if not exist "%JBR%\bin\javac.exe" goto no_jdk
set "JAVAC=%JBR%\bin\javac.exe"
set "JAVA=%JBR%\bin\java.exe"
goto compile

:no_jdk
echo [ERROR] No JDK found. Install JDK 17 or edit run_tests.bat.
pause
exit /b 1

:compile
if not exist out-test mkdir out-test
"%JAVAC%" -encoding UTF-8 -sourcepath "src;test" -d out-test src\snake\Main.java test\snake\core\SnakeTests.java
if errorlevel 1 goto failed

"%JAVA%" -Dfile.encoding=UTF-8 -cp out-test snake.core.SnakeTests
if errorlevel 1 pause
exit /b 0

:failed
echo [ERROR] Test compilation failed.
pause
exit /b 1
