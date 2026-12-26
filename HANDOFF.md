Workspace /home/anes/DriveFlow. Source in src, scripts in sql and scripts, report in docs. The packaged Linux application is build/final/DriveFlow. The runnable JAR and dependencies are in target/bundle. The submission is GroupX_TopicY_DB.zip. The temporary single-user test clusters are under /tmp and contain no required production data.

For a new acceptance run, use a fresh PostgreSQL cluster and follow README.md. Run python3 scripts/verify.py, then ./mvnw test with the manager test password supplied locally. Verify all four native logins, keyboard shortcuts, dialog operations and actual window resizing on a desktop with a listener. Build on Windows using scripts/package.ps1. Replace group and topic identifiers before submission.

Use Open-DriveFlow.sh for the local demo. It contains the Java runtime, application and SQL. It uses a private PostgreSQL cluster and signs in automatically as manager. Test the native startup on an unrestricted Linux desktop.
