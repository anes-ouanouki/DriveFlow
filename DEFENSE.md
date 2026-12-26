# DriveFlow oral defense

## Twelve-minute shared demonstration

Use a fresh seeded database. All four presenters should be able to run every step. Assign the speaking order and describe actual contributions during preparation.

| Time | Speaker | Demonstration |
| --- | --- | --- |
| 0:00–2:30 | 1 | Open the ER diagram. Trace a customer through a booking, allocation, contract and settlement. Explain the keys, 3NF and agreed terms. |
| 2:30–5:30 | 2 | Open Reports as manager. Run availability and monthly revenue. Test overlap. Show the GiST rule and the rollback example. |
| 5:30–8:15 | 3 | Show the role script and test evidence. Log in as mechanic and show assigned tasks. Explain bcrypt and role membership. Demonstrate an agent denial using the disposable database. |
| 8:15–12:00 | 4 | Sign in as manager. Click an available vehicle, reserve a walk-in for customer 1, pick up, return with damage and settle. Show the balance, new mileage and history. Switch to French and dark mode. |

Rehearse with an available vehicle and a valid customer licence. Use the calendar's Table switch and Booked filter to find a new walk-in. If the time is short, use a seeded active rental and show an unpaid record separately.

## Modeling and integrity

A single agency has one fleet. A model belongs to one brand and category. The unique brand and name pair prevents duplicate models. Vehicle and model facts are separated because model_id determines category and brand. A licence belongs to a customer and may serve several contracts. A booking can become one contract. The reservation's agreed price and allowance survive rate changes.

An allocation stores planned dates for a rental or service. Its subtype is checked at commit. The parent insert can precede the subtype within one transaction. The allocation and reservation foreign keys restrict deletion of historical data. A replacement links back to its predecessor.

The exclusion rule covers one vehicle and intersecting half-open intervals. If one customer returns at 10:00, a booking beginning at 10:00 is compatible. A second booking beginning at 09:59 conflicts. PostgreSQL rechecks concurrent insertions. A separate partial unique index permits only one active allocation per vehicle. A row lock serializes pickup and service. This matters when an overdue car still has a customer holding the keys.

## Worked settlement

Two days at 5,000 DZD give 10,000. One late hour starts a new 24-hour block, adding 5,000. The allowance is 2 × 200 km. The driver covered 460 km, so 60 × 20 adds 1,200. A scratch and mirror add 300 and 500. Total 17,000 DZD. Repair estimates are separate. The SQL view aggregates damage once per contract. The payment function locks the contract and reads that view. A partial unique index rejects a second success.

## Code tour

Main starts JavaFX or interactive provisioning. Drive contains the login and navigation controller. Overview builds live cards and a Canvas chart. Style draws SVG paths, loads local vehicle photos and translates common labels. Forms collects field values and selects actions. Operations converts dates and money and sends fixed prepared statements through Store. Store owns transaction boundaries and converts timestamps to Algiers local time. Reports uses the labeled SQL resource. A virtual thread handles a request and the JavaFX task callback updates the scene.

## Examiner questions

**How do two simultaneous bookings behave?** The vehicle lock serializes the function. The exclusion constraint protects all inserts, including direct database changes. A committed competing interval causes 23P01. The JDBC test uses two connections and a barrier. Its live run remains pending.

**What happens if rescheduling fails?** The old cancellation and new allocation are one transaction. A conflict rolls back both. The original booking remains booked.

**Why keep actual dates separate?** Overwriting the planned end would create a conflict with the next booking. The actual return is a fact and belongs to the contract. Staff can reassign the affected future reservation.

**Why use bcrypt?** Each password has a salt and a configurable work factor. PostgreSQL login uses its own credential verifier. The application also verifies bcrypt and checks enabled status. The database grants enforce read and execution rights independently of buttons.

**What can a mechanic see?** The workshop view excludes prices and customers. Assigned jobs are filtered using the authenticated employee. The service function checks assignment before making changes.

**Why does revenue use payment time?** A booking may be cancelled or unpaid. The report sums successful payments by their actual settlement month. Joining multiple damage rows to a payment would multiply the revenue.

**What is the utilization denominator?** Thirty days of capacity for each non-archived vehicle in a category. The numerator clips actual occupied time to the same window.

**Which parts still require verification?** A full interactive native run, real concurrent JDBC test, Maven Surefire and Windows build. The SQL suites executed on PostgreSQL 18 and the JavaFX screenshots used exported rows.

## Cross-training

Each presenter should explain the relationship between allocation and contract, demonstrate a failed reservation, identify the exact SQL grant that protects customer data, calculate a late return, and locate the Java class responsible for rollback. Swap roles and repeat the demo with another speaker driving.
