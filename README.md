# DriveFlow

JavaFX staff desktop for one car rental agency in Algiers. The home screen uses the pictured Business Overview composition, the striped D and wordmark, and a floating indigo navigation rail. All figures come from PostgreSQL. The supplied file named concept_B shows the overview and concept_C shows the D. The written brief determines the combination.

## One-file Linux demo

Open `Open-DriveFlow.sh` from the project directory or run `./Open-DriveFlow.sh`. The separate launcher bundles Java, JavaFX, the app and installation SQL. It requires a Linux x86-64 desktop with GTK 3 and PostgreSQL server tools and contrib extensions. The first run creates a private cluster under `~/.local/share/driveflow-demo` or the XDG data directory. The app signs in as manager. Sign out to switch demo roles. The private server stops when the window closes. Reopening uses the same data. Use `./Open-DriveFlow.sh --check` to verify the four logins without opening the app.

To rebuild the standalone launcher, run `./scripts/build.sh`, `DRIVE_PACKAGE_DIR=build/demo ./scripts/package.sh`, then `python3 scripts/make-demo.py`. The launcher is distributed separately from the source ZIP.

## Prerequisites

Use a JDK 21 distribution with jpackage, Python 3.10+, PostgreSQL 16–18 with btree_gist and pgcrypto, psql, and a graphical desktop. Linux needs GTK 3. Windows requires a Windows JDK and Python on PATH. The Maven wrapper downloads Maven and dependencies on first use. A local Maven cache can support offline builds.

## New database

Use a dedicated PostgreSQL instance with a fresh database. The installer account must own the database, create roles with administrative options, and install the two extensions. Use an isolated cluster for coursework. The role names are cluster-wide. The security script revokes public CREATE in the database's public schema.

```sh
createdb -U postgres driveflow
psql -X -U postgres -d driveflow -v ON_ERROR_STOP=1 -f sql/schema.sql
psql -X -U postgres -d driveflow -v ON_ERROR_STOP=1 -f sql/seed.sql
psql -X -U postgres -d driveflow -v ON_ERROR_STOP=1 -f sql/security_roles.sql
```

Replace postgres with the installation owner. Each script runs in a transaction. Stop on any error and inspect the database before retrying. The default fixture date is the database's current Algiers date. To choose a different reference day, use `psql -X -U postgres -d driveflow -v ON_ERROR_STOP=1 -c "SET drive.reference_day='2026-12-26'" -f sql/seed.sql` in place of the second command. Live warnings use the actual clock.

No script drops or resets an existing database. Rebuild a demo in a new isolated cluster. Back up the database and local photo directory together if retaining the data. Use pg_dump and a separate cluster role backup for recovery.

## Build and run

```sh
export DRIVE_URL=jdbc:postgresql://localhost:5432/driveflow
./scripts/build.sh
./run.sh setup
./run.sh
```

The URL defaults to the one shown. Set it in the environment. The example file is documentation. For the first setup, enter the database owner login and password at the terminal. Choose a different 10–72 byte password for each demo account. Keep the credentials private. Setup provisions PostgreSQL logins and bcrypt hashes in one transaction. Re-running setup rotates the four passwords. The other seeded staff are fictional examples with randomly generated hashes. Use Staff to provision them individually.

On Windows use `scripts\build.cmd`, `run.cmd setup`, then `run.cmd`. The executable jar needs its adjacent lib directory. Run `java --enable-native-access=ALL-UNNAMED -jar target/bundle/DriveFlow.jar`. The bundle uses platform-specific JavaFX binaries. Build it on the target OS.

## Demo accounts

| Username | Capabilities |
| --- | --- |
| admin | All screens, account provisioning and access controls |
| manager | Fleet, insurance, blacklist, maintenance, rentals, finance and analytics |
| agent | Customer and licence records, bookings, return, damage and settlement |
| mechanic | Workshop projection and assigned service records |

The client authenticates as df_ plus the entered username. PostgreSQL checks its password and group membership. The login function verifies the bcrypt hash and employee status. The session retains the password in memory to reconnect for each unit of work. Use SCRAM authentication and TLS for remote databases. Disable parameter logging for credential operations. Use the staff directory to create accounts, reset passwords and toggle login. A password reset on a seeded account provisions its database login.

## Operations

Double-click a table row or press Enter to open it. A single click opens a vehicle card or a booking on the calendar. Ctrl+K focuses global search, Enter searches, Ctrl+N opens a booking and Ctrl+R reloads. Choose the language and theme in the toolbar. The menu icon expands the rail. Preferences persist per OS user.

1. Customers → Add. Enter name, phone, email and birth date. Open the customer and add a licence.
2. New reservation → choose a specific vehicle and customer. Use yyyy-MM-dd HH:mm in local time. Walk-in now uses the server clock for the start. Bookings use half-open intervals.
3. Reservations → Table → Booked. Open the entry and choose Pickup. A licence and policy must cover the planned return. An overdue vehicle blocks a second handover. Use At risk to find bookings to reassign.
4. Open the active booking. Add damage as needed. Return with the final reading and optional damage. Open the unpaid record to review the breakdown and settle once.
5. Reports → select a query and Run query. Availability accepts two dates with an exclusive end. Test overlap uses a savepoint. A conflict returns 23P01 and rolls back the attempted changes.

The SQL view balances calculates the amount. Booked days and late days round up separately in 24-hour units. The daily rate applies to each. Only booked days earn included km. The customer charge is added once per report. Edit current rates in Fleet. Change policy logic in the view and update its tests together. See DEFENSE.md for the worked calculation.

## Verification and packaging

```sh
./mvnw test
python3 scripts/verify.py
psql -X -U postgres -d driveflow -v ON_ERROR_STOP=1 -f sql/queries.sql
./scripts/package.sh
```

The Python script creates a disposable PostgreSQL cluster using pg_config, initdb and single-user postgres. Run it as an ordinary user. The SQL checks require seed data and provisioned accounts. The service tests use SET SESSION AUTHORIZATION and rollback. Run sql/checks.sql only as the installation superuser on a disposable demo. The optional concurrent JDBC test requires a live isolated database and the manager password in DRIVE_TEST_MANAGER. Set it using a private prompt, run Maven tests, then unset it. It creates and removes a test booking.

The supplied Linux image is under build/final/DriveFlow. The default packaging script writes to build/DriveFlow. Windows packaging uses scripts/package.ps1. The native image includes a runtime. The setup command uses the ordinary JAR and a terminal. See docs/VERIFICATION.md for tested boundaries.

## Troubleshooting

- Connection failure. Check the URL, schema owner, pg_hba.conf and created df_ logins. Check that the demo accounts were provisioned.
- Availability or pickup rejected. Check the vehicle's state, dates, licence, insurance and any overdue handover.
- JavaFX startup failure. Confirm a graphical session, GTK and target-platform JavaFX jars. Use a writable user directory for the JavaFX native cache.
- Missing photos. Restore ~/.driveflow/photos or choose a replacement from the fleet editor. Other machines require a copy of the local store.
- Offline Maven failure. Reconnect to download missing plugins. With the local build dependencies cached, use `DRIVE_MAVEN_ARGS=-o ./scripts/build.sh`.

The report source is docs/report.tex. Run pdflatex from docs after regenerating erd.pdf with Graphviz. See docs/ASSETS.md for provenance and ISSUES.md for assignment differences. Replace Group X and Topic Y before submitting the archive.


