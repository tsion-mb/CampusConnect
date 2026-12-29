#!/bin/sh
# Compile, test and package. Needs JDK 17 or newer.
set -e
cd "$(dirname "$0")"
rm -rf out && mkdir -p out/classes out/tests
javac --release 17 -encoding UTF-8 -Xlint:all,-serial,-this-escape -cp "lib/*" -d out/classes $(find src -name '*.java')
cp -r resources/schema.sql resources/i18n resources/fonts resources/logo out/classes/
javac --release 17 -encoding UTF-8 -cp "out/classes:lib/*" -d out/tests $(find tests -name '*.java')
java -cp "out/classes:out/tests:lib/*" org.junit.runner.JUnitCore campusconnect.CampusConnectTest
java -Djava.awt.headless=true -cp "out/classes:lib/*" campusconnect.ui.MapAsset out/map.db resources/map/sit_campus_map.png
mkdir -p out/classes/map && cp resources/map/sit_campus_map.png out/classes/map/
printf 'Main-Class: campusconnect.app.Main\nClass-Path: lib/sqlite-jdbc.jar lib/slf4j-api.jar lib/slf4j-nop.jar\n' > out/manifest.txt
jar --create --file CampusConnect.jar --manifest out/manifest.txt -C out/classes .
