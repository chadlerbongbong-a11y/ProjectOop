@echo off
chcp 65001 >nul
pushd "%~dp0"
if not exist out mkdir out
javac -encoding UTF-8 -d out board/*.java card/*.java dice/*.java player/*.java square/*.java trade/*.java GameController.java ui/*.java ui/modals/*.java
if errorlevel 1 (
    echo [LOI] Bien dich that bai. Vui long kiem tra lai JDK.
    pause
    popd
    exit /b 1
)
java -cp out ProjectOop.ui.GameUI
popd
