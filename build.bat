@echo off
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out\classes out\tests
dir /s /b src\*.java > out\src.txt
javac --release 17 -encoding UTF-8 -cp "lib/*" -d out\classes @out\src.txt || exit /b 1
copy resources\schema.sql out\classes >nul
for %%d in (i18n fonts logo) do xcopy /e /i /q resources\%%d out\classes\%%d >nul
dir /s /b tests\*.java > out\tests.txt
javac --release 17 -encoding UTF-8 -cp "out/classes;lib/*" -d out\tests @out\tests.txt || exit /b 1
java -cp "out/classes;out/tests;lib/*" org.junit.runner.JUnitCore campusconnect.CampusConnectTest || exit /b 1
java -Djava.awt.headless=true -cp "out/classes;lib/*" campusconnect.ui.MapAsset out\map.db resources\map\sit_campus_map.png
mkdir out\classes\map
copy resources\map\sit_campus_map.png out\classes\map >nul
(echo Main-Class: campusconnect.app.Main& echo Class-Path: lib/sqlite-jdbc.jar lib/slf4j-api.jar lib/slf4j-nop.jar) > out\manifest.txt
jar --create --file CampusConnect.jar --manifest out\manifest.txt -C out\classes .
