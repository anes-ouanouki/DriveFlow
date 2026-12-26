#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
jpackage --type app-image --input target/bundle --name DriveFlow --main-jar DriveFlow.jar --main-class flow.Main --dest "${DRIVE_PACKAGE_DIR:-build}" --java-options '--enable-native-access=ALL-UNNAMED' --add-modules java.desktop,java.sql,java.naming,java.logging,java.prefs,java.management,jdk.unsupported,java.xml,jdk.crypto.ec

