@echo off
title Aqui Ainda Cresce
cd /d "%~dp0"
call "%~dp0preparar.cmd" || goto fim
rem Com espaco no caminho, como em "pasta (1)", o NeoForge nao acha o mod. Nesse caso roda de uma copia em C:.
set "ORIGEM=%~dp0"
set "SEMESPACO=%ORIGEM: =%"
if "%SEMESPACO%"=="%ORIGEM%" goto pronto
set "DESTINO=%SystemDrive%\aquiaindacresce"
echo A pasta tem espaco no nome. Usando uma copia em %DESTINO%
robocopy "%ORIGEM:~0,-1%" "%DESTINO%" /E /XD build .gradle run .git /NFL /NDL /NJH /NJS /NP >nul
if errorlevel 8 goto erro
cd /d "%DESTINO%"
:pronto
echo Abrindo o Minecraft de teste com o mod. Deixe esta janela aberta.
echo A primeira vez pode levar de 5 a 20 minutos, porque baixa o Minecraft e o NeoForge.
call gradlew.bat runClient > registro.txt 2>&1
if errorlevel 1 goto erro
echo Jogo fechado.
goto fim
:erro
echo.
echo Deu erro. Mande para o Claude o arquivo registro.txt que esta nesta pasta.
start "" notepad registro.txt
:fim
echo.
pause
