#!/bin/sh
set -eu
cd "$(dirname "$0")"
exec java --enable-native-access=ALL-UNNAMED -jar target/bundle/DriveFlow.jar "$@"
