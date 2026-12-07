# HotelHub - design notes

Advanced Software Engineering, An-Najah National University. Java 17+, console UI, in-memory repositories. Prepared from the supplied HotelHub_Final_Project.pdf and HotelHub_Starter sources. Student names / IDs: to be completed by the team.

This is an AI-assisted baseline and study project, not a claim of unaided student authorship. The provided requirements are implemented for Parts A-C. Part D remains pending because the actual instructor change request was not supplied. No instructor checkpoint, student contribution, peer review or remote Git history is claimed.

## How to run

Use `./run.sh --date 2026-03-10` for a repeatable live demo, `./run.sh --acceptance` for Appendix A, and `./test.sh` for all checks. On Windows use run.bat and test.bat. The scripts need JDK 17+ and no external Java libraries. See README.md for optional Maven commands and the role menus.

## Part A - legacy diagnosis

The unmodified Java sources were copied into a temporary run folder, compiled, and executed. docs/legacy-run.txt records the output. The diagnosis refers to the supplied legacy code, not the rebuilt project.

| # | File / method | Problem | Principle / smell | Consequence |
| --- | --- | --- | --- | --- |
| 1 | HotelManager.bookRoom | Booking, price calculation, persistence, email and printing are in one method. | SRP / God method | Changing any one concern risks breaking all the others. |
| 2 | HotelManager.bookRoom | Room-specific charge rules live in a switch. | OCP | A new room type requires editing an already large method. |
| 3 | MaintenanceRoom.getPrice / setPrice | A Room subtype throws for operations the base Room supports. | LSP | A caller cannot safely use every Room in the same way. |
| 4 | HotelService / HousekeepingStaff | Housekeeping must implement booking, reporting and promotional methods. | ISP | It throws or silently does nothing for unrelated work. |
| 5 | HotelManager fields | It directly constructs MySqlDatabase and EmailSender. | DIP / hidden dependencies | Storage and delivery cannot be replaced independently for tests. |
| 6 | HotelManager.bookings | Each booking is stored as a comma-separated string. | Primitive obsession | Comma-containing names and changed field positions break parsing. |
| 7 | Room.price / HotelManager pricing | Money is stored and calculated as double. | Floating-point money | Observed values include 1300.0409999999997; rounding is inconsistent. |
| 8 | HotelManager.isBooked | It tracks room numbers without arrival and departure dates. | Missing domain rule | It cannot support adjacent stays or distinguish date overlaps. |
| 9 | HotelManager.cancelBooking | Refunds depend on VIP name prefixes and nights. | Magic rules / data clump | Changing a name changes entitlement; the required date rules are absent. |
| 10 | HotelManager.bookRoom | It calls LocalDate.now() within pricing. | Hidden time dependency | The result changes by machine date and cannot be reproduced easily. |
| 11 | Room.clean | A public boolean can be edited by any caller. | Broken encapsulation | Dirty, occupied and maintenance states are not properly represented. |
| 12 | HotelManager.bookRoom | It checks instanceof MaintenanceRoom before using a Room. | LSP workaround / type checking | Every client must remember the exceptional subclass. |
| 13 | HotelManager.bookRoom / cancelBooking | Errors are printed or encoded as -1 rather than meaningful exceptions. | Poor error handling | The caller cannot distinguish validation, availability and other failures reliably. |
| 14 | MySqlDatabase.selectAll | It returns the mutable backing list; storage is static. | Representation exposure / shared state | Callers can modify storage and unrelated instances share data. |
| 15 | HotelManager.generateMonthlyReport | It sums current bookings without filtering dates or calculating occupancy. | Incorrect report / SRP | The monthly name is misleading and historical cancellations disappear. |
| 16 | HotelManager.bookRoom | Guest email is not validated and VIP is embedded in the name. | Invalid domain model | Invalid contacts are accepted and identity is mixed with membership. |

### Three examples and fixes

**1. Dependency inversion.** Legacy code constructs its own storage and delivery:

```java
private MySqlDatabase db = new MySqlDatabase();
private EmailSender email = new EmailSender();
```

The new BookingService constructor receives BookingRepository, EventPublisher and the other dependencies. Main chooses InMemoryBookingRepository and the concrete observers. Domain work no longer requires a database client or email sender.

**2. Liskov substitution.** The legacy subtype cannot satisfy the base room's pricing contract:

```java
@Override
public double getPrice() {
    throw new IllegalStateException("Room " + number + " is under maintenance");
}
```

Maintenance is now a RoomStatus, not a room subtype. SingleRoom, DoubleRoom and SuiteRoom always calculate their charge. The availability rule rejects MAINTENANCE before creating a reservation, and callers do not need instanceof.

**3. Interface segregation.** The legacy HousekeepingStaff is forced to implement booking:

```java
@Override
public int bookRoom(String name, String email, String type, int nights) {
    throw new UnsupportedOperationException("Housekeeping cannot book rooms");
}
```

The new HousekeepingService exposes tasks() and clean() and implements BookingObserver for checkout events. It has no booking, reporting or promotional methods. Booking and report responsibilities live in separate focused services.

## Part B - design and rules

Main is the composition root. It reads configuration, creates concrete infrastructure, registers room factories and states, and supplies dependencies through constructors. HotelApplication holds the wired objects for the console. The domain uses ordinary Java classes; there is no framework or database.

The value objects Money, Email and DateRange are immutable. Guest and PaymentReceipt are records. Room type is expressed by polymorphic room products. Current room condition is independent of type. Collections are returned as immutable snapshots; mutable fields are private.

DateRange uses half-open intervals: [checkIn, checkOut). Pending, confirmed, checked-in and checked-out reservations block their saved date ranges; cancelled and no-show bookings release them. A reservation may be made for a dirty room, but check-in requires AVAILABLE. Check-in is possible only on the check-in date. The assignment does not impose an exact checkout date, so no extra restriction is added.

BookingBuilder constructs the base price calculator and selected extra decorators. Standard pricing applies summer, long-stay, membership, then VAT. Ramadan replaces all three adjustments with 0.85, then VAT. Intermediate values remain exact BigDecimal; Money rounds the final amount to scale 2 using HALF_UP. A booking stores its final price and policy name.

P3: 150*8 + 30*8 + 25 + 20 + 25 = 1510.00. Then 1510 * 1.20 * 0.90 * 0.90 * 1.16 = 1702.5552, rounded once to 1702.56.

State classes decide permitted actions. BookingService coordinates availability, dates, payment and room updates. Payment must succeed before CONFIRMED is set. A cancelled confirmed booking is refunded through its saved original gateway; a pending booking has no payment to refund. Gold uses a full-refund strategy; other guests use the days-before-check-in thresholds.

Every state change is published as an event for email, optional SMS, housekeeping and audit listeners. A checkout sets DIRTY and creates a task; undoing it restores OCCUPIED and removes that task. Cleaning sets AVAILABLE and completes the task. Audit entries also include command execute, undo, redo and refusals.

Undo does not reverse irreversible payment effects. A refunded cancellation cannot be undone. Paid creation cannot be removed with undo. A checkout cannot be undone after cleaning, and restoring a cancelled reservation rechecks availability. Multiple create/check-in/check-out commands can be undone and redone in sequence.

### Report interpretation

Occupancy counts CONFIRMED, CHECKED_IN and CHECKED_OUT room-nights, clipped to the requested month. Pending, cancelled and no-show are excluded. The denominator is every loaded room multiplied by calendar days, including maintenance rooms. Full booking totals and refunds are allocated to the check-in month because monthly revenue allocation is not specified.

The revenue formula is implemented literally as stated: eligible-state booking totals minus refunds. Removing a cancelled booking total and subtracting its refund can make revenue negative. This is visible in the regression suite. An accounting-style retained-income rule would need instructor clarification and should not silently replace the given formula.

### UML diagrams

The overview is followed by detailed package diagrams. They cover all 76 top-level application/SDK declarations and the nested GlobalPayException. Important members are shown with + public, - private, # protected and ~ package visibility. Solid triangle arrows show inheritance; dashed triangles show realization; diamonds show aggregation/composition; dashed arrows show dependency. Associations show multiplicities. Record accessors are implicit unless useful to show explicitly. Standard-library classes and test helpers are outside the application inventory.

These are AI-assisted, authored PlantUML drafts rather than a reverse-engineered source dump. The assignment rejects purely auto-generated diagrams, so the team still needs to review the relationships and notation, revise the draft where necessary, and attend its actual instructor design checkpoint. Editable .puml sources and rendered PNGs are included.

![00-overview](uml/00-overview.png)

![model-values](uml/model-values.png)

![model-rooms](uml/model-rooms.png)

![model-bookings](uml/model-bookings.png)

![factory](uml/factory.png)

![pricing-decorators](uml/pricing-decorators.png)

![pricing-strategies](uml/pricing-strategies.png)

![state](uml/state.png)

![payment](uml/payment.png)

![repository](uml/repository.png)

![notification](uml/notification.png)

![service-booking](uml/service-booking.png)

![service-support](uml/service-support.png)

![command](uml/command.png)

![report](uml/report.png)

![ui-and-main](uml/ui-and-main.png)

![exceptions](uml/exceptions.png)

![sdk](uml/sdk.png)

## Part C - pattern justifications

### Factory Method

**Problem and mapping:** Room creation varies by room type, while parsing a line should stay the same. RoomLoader looks up a RoomFactory; its create() delegates to createRoom(). SingleRoomFactory, DoubleRoomFactory and SuiteRoomFactory create the products.

**Without the pattern:** Without it, the loader would branch over SINGLE, DOUBLE and SUITE and would need editing for every new type.

**Trade-offs:** A new type needs a product, a creator and one registry entry in Main. This adds small classes, but keeps parsing unchanged.

![Factory Method](uml/pattern-factory.png)

### Builder

**Problem and mapping:** Bookings have required guest, room and dates, plus several optional extras and requests. BookingBuilder uses named fluent methods and build() validates the required data and DateRange before producing a priced PENDING Booking.

**Without the pattern:** Without it, callers would pass many positional constructor arguments and duplicate validation.

**Trade-offs:** The builder adds a temporary object, but makes the console flow readable. CreateBookingCommand retains the created booking for redo, so its stored price and ID stay the same.

![Builder](uml/pattern-builder.png)

### Strategy

**Problem and mapping:** BookingService holds the active PricingPolicy. StandardPricingPolicy and RamadanPricingPolicy calculate different adjustments. RefundPolicy has StandardRefundPolicy and GoldRefundPolicy, selected by the guest membership map.

**Without the pattern:** Without it, the service would contain a growing collection of pricing and refund condition branches.

**Trade-offs:** Strategies add interfaces and wiring. In return, a manager can switch pricing at runtime, and a new policy can be added with a small composition-root change. Existing totals are already stored.

![Strategy](uml/pattern-strategy.png)

### Decorator

**Problem and mapping:** A BasePriceCalculator calculates room charges. ExtraBed, AirportPickup and LateCheckout wrap another PriceCalculator and add one charge. BookingBuilder builds the selected chain, then sends the subtotal to the pricing strategy.

**Without the pattern:** Without it, every extra combination would require flags in a central pricing method or many room subclasses.

**Trade-offs:** The wrappers make optional extras composable, at the cost of more small objects. They return unrounded BigDecimal values; only the final Money total is rounded.

![Decorator](uml/pattern-decorator.png)

### Adapter

**Problem and mapping:** The payment SDKs have incompatible amount formats and failure styles. PayFastAdapter converts Money to cents and error codes to PaymentException. GlobalPayAdapter translates its checked exception into the same application exception.

**Without the pattern:** Without it, BookingService would depend on both SDK APIs and provider-specific error handling.

**Trade-offs:** Adapters add translation code and need tests at provider limits. PaymentReceipt retains the original gateway so changing the active provider cannot redirect a refund.

![Adapter](uml/pattern-adapter.png)

### State

**Problem and mapping:** A Booking holds a BookingState. Each concrete state declares allowed operations and next statuses. BaseBookingState rejects unsupported operations with InvalidStateTransitionException. BookingService applies shared date, room and payment rules before moving state.

**Without the pattern:** Without it, every action would need a chain of booking-status checks.

**Trade-offs:** There are six state classes, which is more navigation for readers. The benefit is that the transition rules are local and terminal states reject invalid actions consistently.

![State](uml/pattern-state.png)

### Observer

**Problem and mapping:** BookingService publishes a BookingEvent after creation or a state transition. EventPublisher sends it to BookingObserver listeners: EmailNotifier, SmsNotifier, HousekeepingService and AuditLog. SMS checks the optional phone; housekeeping handles checkout and its undo.

**Without the pattern:** Without it, the booking flow would call every notification and housekeeping implementation directly.

**Trade-offs:** The console observers are synchronous and simple. Real unreliable delivery would need retry/transaction handling; that is outside this in-memory assignment. The publisher only knows the observer interface.

![Observer](uml/pattern-observer.png)

### Command

**Problem and mapping:** CreateBookingCommand, CheckInCommand, CheckOutCommand and CancelBookingCommand store action data and call BookingService. CommandHistory is the invoker and holds undo and redo stacks. A successful new command clears redo.

**Without the pattern:** Without it, the UI would need separate reversal logic and could not manage several levels of history consistently.

**Trade-offs:** Undo is a business operation, not a blind snapshot restore: paid refunds, paid creation, completed cleaning and overlapping restored reservations are protected. Refused actions leave both stacks intact and are audited.

![Command](uml/pattern-command.png)

## Verification and requirements coverage

The baseline compiles with `javac --release 17` on JDK 21. All 24 Appendix A scenarios and 64 additional regression checks passed. The acceptance runner prints expected and actual results and returns a nonzero process result on failure. The regression runner throws on the first failed assertion. These are plain Java checks without JUnit or a network dependency. The console was also exercised with scripted role navigation and a complete receptionist/housekeeping/manager flow.

| Requirement | Implementation / evidence |
| --- | --- |
| Room file and charges | RoomLoader, room factories and products; P1-P3, L1-L3 |
| Guest contacts and membership | Guest, Email, Membership; L7-L8 |
| Required dates and optional extras | BookingBuilder, DateRange, decorators; P2-P3 and regression checks |
| Exact pricing and frozen existing prices | PricingPolicy strategies; P1-P5 |
| Payment failure and runtime provider switch | PaymentGateway adapters, PaymentService; Y1-Y3 |
| Cancellation refunds | RefundPolicy strategies, saved PaymentReceipt; R1-R5, U3 |
| Booking states and date rules | Concrete states and BookingService; L4-L5 and no-show/date checks |
| Notifications, audit and housekeeping | Observer listeners and HousekeepingService; L5-L7 |
| Monthly occupancy and revenue export | ReportService, MonthlyReport; month-boundary and text-file checks |
| Undo/redo | Four commands, CommandHistory; U1-U3 plus multi-level regression checks |
| DI, immutable values and encapsulation | Main wiring, value objects, repository interfaces, immutable collection results |
| Three-role console | ConsoleMenu; role navigation and full-flow smoke checks |

Maven and Windows scripts were included but not executed in the preparation environment. Runtime persistence and real payment/email/SMS integration are outside the stated assignment. See Test_Results.txt for actual console results.

## Part D - pending instructor change

No day-five change request was present in the supplied documents. It has not been invented. Change_Impact_Report.md contains a one-page template for the real request, actual git diff --stat, helpful/difficult design decisions, what to redesign and verification. No v1.1 change or tag is claimed. Once the request is available, implement it, rerun all checks, update the diagrams and insert the completed report.

## Team division and contribution statement

See Team_Plan.md for the proposed three-person division, review rotation and seven-day schedule. Member 1 leads domain, factories and pricing; Member 2 leads lifecycle, payments and commands; Member 3 leads observers, housekeeping, reports and console integration. Member 1 leads legacy diagnosis and Member 3 leads documentation assembly to balance Member 2's undo workload. All three review another member's work and practise the full demo.

This proposal is not a claim that these students wrote the generated baseline. Fill in actual names, authored/modified files, PRs/commits, reviews and verification after real work. Each student must be able to explain code outside their assigned area. No fabricated student Git history is provided.

## AI Usage Statement

OpenAI Codex was used to review the supplied assignment and starter sources, generate the initial Java implementation, create the acceptance and regression checks, draft the design explanations and PlantUML diagrams, and propose a team division. The provided payment SDK sources and room configuration were copied unchanged. This package is substantially AI-generated starting material; it is not represented as unaided student authorship.

The generated baseline was compiled using JDK 21 with Java 17 release compatibility. Its 24 Appendix A scenarios and 64 additional regression checks passed in the preparation environment. Those results do not replace the team's own review, learning or instructor assessment.

The assignment says AI tools are allowed for learning and debugging if declared. Generating a full baseline is broader than those stated examples. The team should confirm that this use is permitted before treating it as a submission, disclose the actual extent of assistance, and understand every submitted class. If course rules require student-authored implementation, use this material to study and implement your own solution within those rules.

Before submitting, the students must replace this draft with a truthful statement naming the tools used, assistance received, code they personally wrote or changed, checks they personally ran, and how they verified their understanding. No student contribution, peer review, instructor checkpoint, remote repository, or day-five change implementation is asserted by this draft.
