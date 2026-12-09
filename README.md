# HotelHub

Repository: [TAH-code/advancedsolutioncopy](https://github.com/TAH-code/advancedsolutioncopy)

Advanced Software Engineering - Java console project for the supplied HotelHub assignment.

This is an **AI-assisted implementation and study baseline**. The team should understand, review and adapt it before submission. The design PDF includes an honest AI usage draft. It does not claim that three students authored this code or completed the instructor checkpoint.

## Build and run

Install a **JDK 17 or newer** (not only a JRE). No database, web server, API account or external Java dependency is needed.

Open a terminal in this folder:

```sh
chmod +x run.sh test.sh
./run.sh
```

Windows:

```bat
run.bat
```

For a repeatable live demo, set today's date. This affects date checks and refunds; summer pricing always uses the booking's check-in date.

```sh
./run.sh --date 2026-03-10
```

Run the required 24 scenarios or the full regression checks:

```sh
./run.sh --acceptance
./test.sh
```

On Windows use `run.bat --acceptance` and `test.bat`.

The scripts compile with `javac --release 17`, then run `hotelhub.Main`. They work without Maven or an internet connection. An optional Maven configuration is included:

```sh
mvn package
java -jar target/hotelhub-1.0.0.jar --date 2026-03-10
```

Run the JAR from the project folder so it can find `hotelhub.properties` and `rooms.txt`. The executable scripts and regression suite were verified with JDK 21 compiling to Java 17; Maven and the Windows scripts were not executed in this environment. Maven's default test phase does not run the plain Java regression runner: use `./test.sh` or `test.bat` for the required checks.

## Menu

- **Receptionist:** list rooms/bookings; create, pay, check in, check out, cancel and mark no-show; undo, redo and view booking details.
- **Housekeeping:** list tasks, mark a dirty room cleaned, list rooms.
- **Manager:** select Standard/Ramadan Offer, select PayFast/GlobalPay, print and export a monthly report, view audit log and current settings.
- **Run acceptance scenarios:** uses separate hotels with fixed dates in 2026; prints expected and actual results for P1-P5, Y1-Y3, R1-R5, L1-L8 and U1-U3. U1/U2 run before L6 because cleaning would make that undo invalid.

Dates use `YYYY-MM-DD`. Membership values are `REGULAR`, `SILVER`, `GOLD`. Enter a room number, not a room type. All prices are USD.

## Quick demonstration

1. Run `./run.sh --date 2026-03-10`, select Receptionist, then Create.
2. Use Ahmad, `ahmad@mail.com`, a blank phone, REGULAR, room 101, `2026-03-10` to `2026-03-13`, no extras. Total: **174.00**.
3. Pay booking 1, check in, then check out. The room is DIRTY and a housekeeping task exists.
4. Undo the check-out: the booking returns to CHECKED_IN, the room to OCCUPIED, and the task is removed. Redo recreates the task.
5. Go to Housekeeping and clean room 101. It becomes AVAILABLE; the task is completed. Undoing this check-out is now refused.
6. Run acceptance scenarios from the main menu for pricing, declined payments and refunds.

Use `--date 2026-03-01` in a new session to demonstrate a full refund for a booking starting March 10. The clock is fixed for the session; restart with another date for a different date-dependent demo.

## Files and design

`docs/HotelHub_Design.pdf` contains the legacy diagnosis, full package diagrams, all eight pattern justifications, assumptions, test evidence, proposed team division, contribution form and AI usage statement. Editable diagrams are in `docs/uml/`; PDF text can be edited in `docs/Design_Notes.md`.

| Package | What to read first |
| --- | --- |
| `model` | `DateRange`, `Guest`, `Room`, `BookingBuilder`, `Booking` |
| `factory` | `RoomFactory` and its three creators |
| `pricing` | `PriceCalculator`, decorators, pricing and refund strategies |
| `state` | `BookingState`, default rejections, concrete states |
| `payment` | `PaymentGateway`, adapters and the original-provider receipt |
| `repository` | storage interfaces and in-memory implementations |
| `service` | `BookingService`, room loading, payments, housekeeping |
| `notification` | publisher, observer and console notification listeners |
| `command` | receptionist actions and the two history stacks |
| `report` | monthly calculations and text export |
| `ui` | role menus and the acceptance runner |
| root | `Main` constructs infrastructure and injects dependencies |

The two `com.thirdparty` sources and `rooms.txt` are unchanged copies from the starter. The old legacy system has not been edited; `docs/legacy-run.txt` records its observed console output.

## Rules and explicit interpretations

- Check-out dates are exclusive. March 10-13 and March 13-15 do not overlap. Pending reservations also block overlapping dates.
- A room may be reserved while DIRTY or currently OCCUPIED, provided the reservation dates do not overlap. Check-in requires the room to be AVAILABLE and clean. MAINTENANCE blocks booking.
- Pricing uses exact `BigDecimal` intermediate values and rounds once at the end with HALF_UP. Each booking stores its final total and policy name. Switching policy never reprices it.
- Payment failure keeps the booking pending. A successful payment stores the original adapter for any later refund.
- Email, SMS, payments and audit output are classroom console simulations; no actual messages or payments are sent. SMS only runs for a nonblank phone number.
- Undo can never reverse an already-paid refund. Undo cannot remove a paid booking or undo a check-out after cleaning. Refused undo/redo leaves the history stacks intact. A new successful command clears redo history.
- Reports count confirmed, checked-in and checked-out room-nights clipped to the month. The denominator includes all rooms, including maintenance rooms, as the formula states. Full totals and refunds are assigned to the check-in month (the assignment does not specify a revenue allocation rule).
- **Revenue follows the literal supplied formula:** totals of CONFIRMED, CHECKED_IN and CHECKED_OUT bookings, minus refunds. Cancelled/no-show totals are excluded. This can produce negative revenue after cancellations. The implementation and tests make this visible rather than silently changing the requested rule. Ask the instructor whether retained cancellation/no-show income should instead be included.
- Data, tasks and audit entries last for the current process only. Text reports are saved under `reports/`.
- No checkout-date restriction is added: the assignment restricts the check-in date but does not require checkout to occur on the scheduled checkout date. The reserved date range remains unchanged by an early checkout.

## Before the team submits

Part D cannot be completed until the instructor supplies the day-five change request. `docs/Change_Impact_Report.md` is a clearly marked template, not a fictional implementation report.

The local repository contains one clearly labelled AI-assisted baseline commit and a `v1.0` tag. The project is hosted in the repository linked above. Its history does not claim completed student contributions or team reviews. Each member must do real work on a feature branch, open a PR and get another member's review. See `docs/Team_Plan.md` for the suggested division, review rotation, seven-day plan and Git commands. Review the baseline and its existing `v1.0` tag before implementing the actual change; create `v1.1` only after that change is completed and reviewed. Fill in actual names and contributions only after that work has happened.
