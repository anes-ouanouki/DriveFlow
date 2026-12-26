# Verification record

26 December 2026, Linux, PostgreSQL 18.4, Java 21 target, JavaFX 21.0.13.1, Maven wrapper 3.9.16.

- Fresh single-user SQL cluster and installation passed. The Python verifier checked bcrypt login, account toggling, the rental lifecycle and access policies. All 12 reports ran under the manager role.
- Counts were 120 vehicles, 320 customers, 1,315 bookings, 1,168 successful payments. The report row counts in query order were 72, 8, 12, 4, 300, 8, 2, 32, 4, 5, 40 and 30.
- The 17,000 DZD case included two damage rows and a rate change. Cancellation, failed rescheduling, prohibited intervals, mileage and time failures, licence mismatch, customer blocks, insurance expiry, second pickup and duplicate settlement were exercised. A late return preserved the subsequent slot.
- Maven compilation and runtime dependency copying passed. Direct Java test runner passed four tests. One two-connection test was skipped. The Maven test lifecycle failed dependency resolution because the offline cache lacked Surefire API, extensions and common libraries.
- The native JavaFX launch, Xvfb and a listening PostgreSQL server were blocked by the sandbox's socket restrictions. The JAR and Linux image loaded JavaFX up to the native display check.
- JavaFX scene snapshots used Prism software rendering and an offscreen Glass adapter in a temporary test harness. PostgreSQL exported rows supplied the screen data. The login, overview, fleet, calendar and workshop scenes were inspected at 1366×768 and 1920×1080. The scenes used all four role identities and both languages and themes. The offscreen harness fired the Fleet and Reservations table-switch buttons and checked the resulting view modes. Native interaction, live JDBC, keyboard shortcuts and window resizing still need a desktop session.
- The Windows scripts were prepared without a Windows host. Neither an installer nor a Windows executable was tested.
- Standalone Open-DriveFlow.sh --check succeeded on a fresh and existing demo directory. All four role credentials passed. A test customer survived the second launch. The normal launcher reached PostgreSQL startup, where the sandbox denied IPv4 binding.
- The first launcher included a newline in provisioned passwords. The database-only check initially included that newline too. The revised launcher trims line endings and repairs only matching old demo credentials. The four login checks passed for a fresh installation, a migrated installation and a repeat launch. Live JDBC is still unavailable inside the sandbox.
