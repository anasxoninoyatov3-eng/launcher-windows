@echo off
setlocal
set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"

if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" goto :build

for %%D in (
    "C:\Program Files\Android\Android Studio\jbr"
    "C:\Program Files\Microsoft\jdk-17*"
    "C:\Program Files\Eclipse Adoptium\jdk-17*"
    "C:\Program Files\Java\jdk-17*"
    "C:\Program Files\Java\jdk-21*"
) do (
    for /d %%P in (%%~D) do (
        if exist "%%P\bin\javac.exe" (
            set "JAVA_HOME=%%P"
            goto :build
        )
    )
)

echo [XATO] JDK 17+ (javac.exe) topilmadi.
echo Iltimos, Android Studio yoki JDK 17 o'rnatib, ushbu faylni qayta ishga tushiring.
pause
exit /b 1

:build
echo JAVA_HOME=%JAVA_HOME%
echo ANDROID_HOME=%ANDROID_HOME%
set "GRADLE_BAT=%USERPROFILE%\.gradle\wrapper\dists\gradle-9.4.1-bin\arn2x92ynaizyzdaamcbpbhtj\gradle-9.4.1\bin\gradle.bat"
if exist "%GRADLE_BAT%" (
    call "%GRADLE_BAT%" assembleDebug --offline --no-daemon
) else (
    echo Gradle topilmadi, iltimos Android Studio orqali ochib Build qiling.
    pause
    exit /b 1
)

if %errorlevel% equ 0 (
    echo.
    echo [TAYYOR] APK muvaffaqiyatli yig'ildi:
    echo %~dp0app\build\outputs\apk\debug\app-debug.apk
    if exist "%ANDROID_HOME%\platform-tools\adb.exe" (
        echo.
        echo Planshet USB orqali ulangan bo'lsa, o'rnatish uchun:
        echo "%ANDROID_HOME%\platform-tools\adb.exe" install -r "%~dp0app\build\outputs\apk\debug\app-debug.apk"
    )
)
pause
