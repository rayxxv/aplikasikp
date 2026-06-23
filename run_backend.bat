@echo off
:: Menggunakan JDK bawaan Android Studio1 yang berfungsi dengan baik
set "JAVA_HOME=C:\Program Files\Android\Android Studio1\jbr"
set "PATH=%JAVA_HOME%\bin;%PATH%"

cmd /k "gradlew.bat :backend:run"
