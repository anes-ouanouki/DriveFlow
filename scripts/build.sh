#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
./mvnw ${DRIVE_MAVEN_ARGS:-} resources:resources compiler:compile compiler:testCompile dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lib
python3 scripts/assemble.py


