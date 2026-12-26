# Build DriveFlow in one continuous run

Design choice = C. Use Business Overview as the home screen. Follow references/concept_C.png for the dashboard and references/concept_B.png exclusively for sidebar and branding. The written brief below is sufficient if the image is missing. Apply this design consistently to every screen.

You are the implementation agent for a four-student ENSCS Introduction to Databases project continuing into Java OOP next semester. Build the complete working project in this workspace. Keep it understandable for second-year students. Inspect the repository, instructions, existing work and any supplied assignment PDF first. Preserve unrelated work and data. Car rental is our chosen custom topic. Use the general grading requirements below and flag any conflict with supplied instructions. Never switch to a different topic or claim professor approval.

Work continuously from design through testing, documentation and packaging. Do not stop for routine design approvals, a plan, or phase boundaries. Make small reversible decisions and document them. Maintain concise AGENTS.md, DEVELOPMENT_PLAN.md, PROGRESS.md, HANDOFF.md and ISSUES.md without overwriting existing guidance. If resumed, reconcile these with actual files and tests. If a tool is unavailable, try a reasonable fallback, finish independent work and report exactly what remains unverified.

## Product and visual direction

DriveFlow is a staff desktop application for one agency in Algiers, Algeria. Use DZD, kilometres, Africa/Algiers local display, English and French with persistent language and theme preferences. Light theme by default. Use live database results throughout. Never hardcode mockup figures, dates or identities.

- Use B’s floating, rounded midnight-indigo sidebar with a subtle vertical gradient, white line icons, a violet active tile and white speed-stripe D monogram. Start collapsed like B, expand to labeled navigation, show icon tooltips and remember the preference. Use B’s matching violet D and DriveFlow wordmark in the toolbar. Recreate the logo as a scalable asset. Keep C’s dashboard layout and typography. Do not use the car silhouette logo or the rental timeline as the home screen. Keep the main workspace white in light mode. Place global search, date, language, theme and New reservation in the toolbar.
- Business Overview opens with four clickable pastel counters for total vehicles, available, rented and in service. Below, use a wide violet monthly revenue line chart beside a fleet breakdown donut with text legend. Use a consistent reporting period and clear units.
- Below the charts, show the three most rented vehicles as photo cards beside a Needs attention list for overdue returns, maintenance and insurance expiry. Link each alert to filtered records. Keep financial data restricted to authorized roles, substituting today's authorized tasks for restricted widgets.
- Keep the interactive calendar and list switch on Reservations, with date navigation and clickable booking entries. Retain grid/table switching on Fleet. Use the same sidebar, palette and typography everywhere.

Use JavaFX layouts and CSS. Start with indigo #4F46E5, violet #7C3AED, ink #211C3D and soft lavender, mint, peach and sky surfaces. Use readable dark-mode equivalents. Choose a bundled licensed sans-serif font and coherent vector icons. Use a floating collapsible sidebar, global search, primary New reservation action, and language and theme switches. Keep labels readable at 1366×768 and 1920×1080, including longer French text. Allow scrolling and reflow. No screenshots as interfaces. Implement progressive polish after core flows work, including short transitions, hover states, interactive chart details, filters, sorting, toasts, loading skeletons for slow requests, confirmations, keyboard shortcuts, visible focus and reservation calendar. Provide empty, error and retry states. Avoid dead controls.

## Implementation

Use Java 17 or a compatible newer LTS, JavaFX with CSS, Maven and PostgreSQL via JDBC. Pin compatible dependencies. Use a straightforward layered MVC structure with models, controllers/views, services, DAOs and DTOs where useful. Use JDBC prepared statements for values and allowlists for dynamic sort fields. Keep SQL out of controllers. Share a connection within each transaction, roll back failures and close resources. Run blocking work off the JavaFX UI thread. Use BigDecimal and NUMERIC for money. Keep config outside source control and provide a safe example. Avoid microservices, an ORM, web frontend and unnecessary infrastructure.

## Data model

Begin with these 15 relations. Adapt only where needed for integrity or clarity. Document final keys, types, nullability, dependencies and cardinalities. Use snake_case and consistent generated primary keys. Prefer a small normalized 3NF design.

1. customers — identity and contact details, birth date, blacklist reason and timestamp, archive marker.
2. driving_licenses — customer FK, unique number, issue and expiry dates.
3. employees — name, work contact, active flag.
4. users — unique employee FK and username, password hash, role and enabled flag.
5. brands — unique name.
6. categories — unique name, description.
7. models — brand and category FKs, model name unique within brand.
8. vehicles — model FK, unique plate and VIN, year, colour, transmission, fuel type, odometer, operational state, daily rate, included km per day, excess km rate and primary photo reference. Support local photo selection, managed storage, replacement and fallback. Bundle permitted sample photos with source/license notes. Never rely on remote hotlinks.
9. vehicle_allocations — vehicle FK, start and end timestamps, state and purpose. Shared schedule for bookings and maintenance.
10. reservations — unique allocation FK, customer and staff FKs, creation time and agreed pricing and mileage terms frozen at booking.
11. rental_contracts — unique reservation FK, license FK, pickup and return timestamps and odometer readings, processing staff and lifecycle state.
12. payments — contract FK, amount, date, method, status. One successful settlement per contract. No deposits or installment workflow.
13. insurance_policies — vehicle FK, provider, policy number and coverage dates.
14. maintenance — unique allocation FK, mechanic FK, service type, notes, cost and actual completion.
15. damage_reports — contract FK, recording employee, date, description, repair estimate and customer charge.

A separate branch table is unnecessary. Pickup and return readings belong on the contract. No full inspection module, fuel billing, promotions, customer portal, PDF invoices or customer-facing contract generation. Keep the academic PDF report. Preserve historical prices, payments and rentals. Archive referenced entities and restrict destructive deletes. Provide genuine delete for unused records where appropriate. Specify ON UPDATE and ON DELETE actions explicitly, plus UNIQUE, NOT NULL, CHECK and indexes with reasons. Explain 3NF with actual functional dependencies and distinguish agreed terms from current rates.

## Workflows and main database challenge

- Implement login, logout, role-sensitive navigation, staff administration, full CRUD for customers, vehicles and reservations, fleet grid/table toggle preserving filters, customer and vehicle history, insurance, maintenance, blacklist management, booking calendar, pickup, return, damage recording, settlement and reporting.
- Reserve a specific vehicle. Walk-ins create an immediate reservation. Prevent overlapping blocking intervals for the same car across reservations and maintenance, including concurrent writes. Prefer PostgreSQL btree_gist and an exclusion constraint on vehicle equality and a half-open tstzrange [start,end). Require end > start. Adjacent bookings are allowed. Explain installation privileges. Enforce one matching reservation or maintenance subtype per allocation at commit using a small, documented mechanism. Avoid duplicate sources of truth for availability.
- Cancel atomically and release the slot. Reschedule atomically. Reject blacklisted customers at booking and pickup. Verify license ownership and validity and insurance through planned return at pickup. Reject out-of-service vehicles. Lock the vehicle row for pickup and service transitions. Prevent a second active handover or service start while a car is out, even overdue. Flag affected upcoming bookings and enable staff reassignment without losing history. Never erase the next reservation or reject recording a real late return due to a schedule conflict. Keep actual use separate from planned dates.
- Return atomically, validate time and nondecreasing odometer, update mileage, record damage and compute an itemized balance. Use one authoritative SQL calculation shared with Java. Default demo policy, editable and documented, is minimum one booked day, round booked duration up in 24-hour units, each started late 24 hours adds one agreed daily rate, no separate extra time fee. Mileage allowance uses booked days. Excess km = max(0, return km − pickup km − included km/day × booked days). Add excess × agreed km price and sum customer damage charges once. Distinguish repair cost from customer charge. Protect against duplicate settlement. Example test: two booked days at 5,000 DZD, 200 km/day, 460 km driven, 20 DZD/excess km, one hour late, 800 DZD damage gives 17,000 DZD. Treat rates as illustrative business choices.
- Use simple constraints first. Reserve triggers and functions for cross-table rules, calculations and transactions that merit them. Document the tradeoffs for oral defense.

## Permissions and demo data

Admin manages all functions including users. Manager manages fleet, blacklist, insurance, maintenance, rental operations and finance. Agent handles customers, bookings, pickups, returns, damage and settlement without user management, blacklist overrides or agency-wide financial reports. Mechanic sees necessary vehicle and maintenance details and updates assigned service records, without customer or financial access. Enforce privileges beyond hidden buttons. Implement PostgreSQL GRANT/REVOKE with at least two distinct least-privilege database roles, preferably mapping all four staff roles. Document how authenticated sessions obtain only their authorized rights. Separate schema owner and runtime accounts. No shared superuser connection. Use bcrypt or Argon2id for application passwords, local setup for demo credentials, no plaintext secrets in scripts or logs.

Seed reproducible fictional Algerian records with 120 vehicles, at least 300 customers and at least 1,000 historical reservations plus current and future scenarios. Aim for at least 20 rows per main table. Keep natural lookup tables realistic. Include active rentals, overdue cases, cancelled bookings, maintenance, insurance nearing expiry, blocked customers and payments. Use a controllable reference date defaulting to today. Respect all constraints and consistent mileage. Never reset an existing database automatically.

## Analytics and evaluation

Provide schema.sql, seed.sql, queries.sql and security_roles.sql with reproducible installation order and failure handling. Include at least ten meaningful labeled queries using multi-table joins, GROUP BY, HAVING, aggregates and subqueries. Cover date-range availability, popular models, monthly collected revenue, revenue by category, repeat customers, maintenance costs, overdue rentals, unsettled balances, utilization and expiring insurance. Avoid multiplying sums through joins. Define each denominator and date range. Count successful payments by payment date.

Distribute total, available, rented and in-service counts, revenue and trend, availability chart, popular vehicles, recent reservations, expected returns, overdue rentals, maintenance and insurance warnings across overview and drill-downs. Compare vehicle categories in place of branches. Provide a dedicated query dashboard with at least five runnable analytical queries and a safe conflict demonstration with rollback. Show understandable validation messages in both languages.

## Verify and deliver

1. Run Maven tests and real PostgreSQL integration tests in an isolated database. Verify clean setup, seed counts and queries. Test simultaneous overlapping bookings with two independent connections, adjacent slots, cancellation, maintenance overlap, failed rescheduling rollback, late return with next booking, license mismatch, blacklist, insurance expiry, mileage, exact time boundaries, several damage rows, price changes, duplicate payment and forbidden operations. Record actual outcomes.
2. Launch the GUI where possible. Exercise the main rental flow, all four roles, both languages and themes, keyboard navigation and resize behavior. Capture real screenshots. Never substitute design mockups for evidence.
3. Provide Maven wrapper, executable JAR with tested JavaFX runtime instructions, Linux and Windows launch scripts and native packaging using jpackage on each target OS where supported. Supply platform-specific build scripts or CI for unavailable targets. State exactly which artifacts were built and tested. Do not claim an untested installer works.
4. Produce README.md with prerequisites, setup, demo access, commands, troubleshooting, reset safeguards and packaging. Generate a legible ER diagram with cardinalities, editable source and export. Write a 6–10 page technical report in English with problem analysis, diagram, 3NF schema, compact data dictionary, challenge, security, genuine GUI screenshots and verification. Provide editable source and rendered PDF. If blocked, identify missing evidence honestly.
5. Write a separate DEFENSE.md explaining design decisions, important Java classes and SQL techniques with worked examples, likely examiner questions and answers, and a timed 10–15 minute demo for four people covering modeling, SQL, security/testing and GUI. Include cross-training questions. Do not invent names or contributions.
6. Create a clean submission ZIP with report, SQL, source, assets, docs and setup instructions. Use placeholders for unknown group/topic identifiers, exclude secrets, caches and build clutter, inspect the archive and test from a clean extraction where possible. Keep large installers separately.
7. Finish with exact paths, commands to run, tests passed/failed/skipped, design assumptions, remaining blockers and shortest live-demo sequence. A plan alone is incomplete. Start now and carry through all feasible work.
