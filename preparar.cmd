@echo off
rem Confere a pasta e procura um Java 21, inclusive o que vem com o launcher do Minecraft.
if not exist "%~dp0gradlew.bat" (
  echo.
  echo Voce abriu o arquivo de dentro do ZIP. Feche esta janela, clique com o botao direito
  echo no ZIP, escolha "Extrair tudo" e abra o arquivo de novo na pasta extraida.
  exit /b 1
)
set "ACHOU="
if defined JAVA_HOME call :testar "%JAVA_HOME%"
if not defined ACHOU for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\*" "%ProgramFiles%\Java\*" "%ProgramFiles%\Microsoft\jdk*" "%ProgramFiles%\Zulu\*" "%ProgramFiles%\BellSoft\*" "%LOCALAPPDATA%\Programs\Eclipse Adoptium\*") do if not defined ACHOU call :testar "%%~D"
if not defined ACHOU call :testar "%APPDATA%\.minecraft\runtime\java-runtime-delta\windows-x64\java-runtime-delta"
if not defined ACHOU call :testar "%ProgramFiles(x86)%\Minecraft Launcher\runtime\java-runtime-delta\windows-x64\java-runtime-delta"
if not defined ACHOU call :testar "%LOCALAPPDATA%\Packages\Microsoft.4297127D64EC6_8wekyb3d8bbwe\LocalCache\Local\runtime\java-runtime-delta\windows-x64\java-runtime-delta"
if defined ACHOU (
  set "JAVA_HOME=%ACHOU%"
  echo Java 21 encontrado.
  exit /b 0
)
echo.
echo Nao encontrei o Java 21 neste computador.
echo Vou abrir a pagina de download. Instale a versao 21 (LTS) e abra este arquivo de novo.
start "" "https://adoptium.net/temurin/releases/?version=21"
exit /b 1

:testar
if not exist "%~1\bin\java.exe" exit /b 0
"%~1\bin\java.exe" -version 2>&1 | findstr /c:"version \"21" >nul && set "ACHOU=%~1"
exit /b 0
