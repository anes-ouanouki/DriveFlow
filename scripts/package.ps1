$ErrorActionPreference = "Stop"
Set-Location "$PSScriptRoot/.."
.\mvnw.cmd test
if ($LASTEXITCODE) { exit $LASTEXITCODE }
.\mvnw.cmd resources:resources compiler:compile compiler:testCompile dependency:copy-dependencies "-DincludeScope=runtime" "-DoutputDirectory=target/lib"
if ($LASTEXITCODE) { exit $LASTEXITCODE }
python scripts/assemble.py
if ($LASTEXITCODE) { exit $LASTEXITCODE }
jpackage --type app-image --input target/bundle --name DriveFlow --main-jar DriveFlow.jar --main-class flow.Main --dest build --java-options '--enable-native-access=ALL-UNNAMED' --add-modules java.desktop,java.sql,java.naming,java.logging,java.prefs,java.management,jdk.unsupported,java.xml,jdk.crypto.ec
exit $LASTEXITCODE
