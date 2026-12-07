# Proposed three-person division

Replace Member 1/2/3 with real names. This is a work proposal, not a statement of completed student contributions. All three members need to explain the whole application in the discussion.

| Member | Main responsibility | Main files | Tests and explanation |
| --- | --- | --- | --- |
| Member 1 | Domain, room loading and pricing | `model/`, `factory/`, `pricing/`, `RoomLoader` | P1-P5, overlapping dates, required builder fields, new room type; explain Factory Method, Builder, Strategy and Decorator |
| Member 2 | Booking lifecycle, payments and undo | `state/`, `payment/`, `BookingService`, `PaymentService`, `command/` | Y1-Y3, R1-R5, U1-U3, no-show, invalid transitions and multi-level history; explain State, Adapter and Command |
| Member 3 | Notifications, housekeeping, reports and console | `notification/`, `HousekeepingService`, `report/`, `ui/`, repository implementations | L5-L8, report export and month boundaries, phone/no-phone notifications, task completion; explain Observer and repositories |

Member 2 has more state/undo work. To balance the load, Member 1 leads the legacy diagnosis and the pricing/room diagrams; Member 3 leads PDF assembly, requirements coverage and the acceptance-runner integration. Member 2 leads the command/payment/state diagrams. Each person writes the explanation for the code they reviewed and understood. Main and repository interfaces are agreed together before implementation.

## Review rotation

- Member 1 reviews Member 2's state/payment/command PRs, with particular attention to pricing/refund boundaries.
- Member 2 reviews Member 3's notification/report/menu PRs, with particular attention to lifecycle event handling.
- Member 3 reviews Member 1's model/factory/pricing PRs, with particular attention to menu usability and room-file behavior.
- Use another reviewer if someone is blocked. No one approves their own PR.

## Seven-day work plan

| Day | Shared checkpoint | Member 1 | Member 2 | Member 3 |
| --- | --- | --- | --- | --- |
| 1 | Run legacy code; agree rules | Draft 10+ diagnoses and value objects | Draw lifecycle and payment boundaries | List menus, events and report data |
| 2 | Agree interfaces; attend instructor design checkpoint | Room/pricing UML | State/command UML | Observer/repository/UI UML; combine draft |
| 3 | Merge one working vertical path | Rooms, loader, builder and base pricing | Pending -> paid -> confirmed | Repositories, email/SMS and basic menu |
| 4 | Run P/Y/R scenarios | Strategies and extras | Refunds and lifecycle | Housekeeping and reports |
| 5 | Tag reviewed baseline v1.0; obtain actual change request | Assess pricing/domain effect | Assess state/payment/undo effect | Assess menu/report/event effect; record initial diff |
| 6 | Implement change on a real feature branch | Own assigned change classes and review | Complete undo/redo edge cases and review | Integrate menus/scenarios and review |
| 7 | Run all checks; tag v1.1 after change | Final diagnosis and source review | Live demo and diff report | Final PDF, names, contribution and AI statements |

The day-five row is contingent on the instructor supplying the change request. Do not tag an unchanged baseline v1.1 or claim an unannounced feature was assigned.

## Git workflow

The delivered local repository has one commit attributed to Codex (AI-assisted baseline), plus tag `v1.0`. This does not establish student contributions or a completed team review. Review and understand the baseline together. Connect it to the team's own empty remote repository; do not manufacture separate student commits for already-generated work.

```sh
git remote add origin <your-empty-repository-url>
git push -u origin main
git push origin v1.0
```

For genuine subsequent changes:

```sh
git switch -c feature/room-pricing-review
# Understand and improve assigned files, then run ./test.sh.
git add <changed-files>
git commit -m "Describe the actual change"
git push -u origin feature/room-pricing-review
# Open a pull request and ask the designated teammate to review it.
```

Before implementing the actual change request, check the existing baseline tag:

```sh
git switch main
git pull --ff-only
git show --stat v1.0
git push origin v1.0
```

After the real change is implemented, reviewed and merged:

```sh
./test.sh
git diff --stat v1.0..HEAD
git tag v1.1
git push origin v1.1
```

Attach the real `git diff --stat v1.0..v1.1` output to the Change Impact Report. Each meaningful step should be a genuine small commit; Git history must reflect what actually happened.

## Contribution statement to complete

| Student name / ID | Actual authored or modified files | PRs / commits | Reviews performed | Tests / discussion preparation |
| --- | --- | --- | --- | --- |
| Member 1: ______ | ______ | ______ | ______ | ______ |
| Member 2: ______ | ______ | ______ | ______ | ______ |
| Member 3: ______ | ______ | ______ | ______ | ______ |

Record AI-generated starting material separately from each person's later work. The proposed division above does not establish authorship.

## Discussion practice

Every member should be able to trace create -> pay -> check in -> check out -> clean, calculate P3 by hand, explain why GlobalPay refuses Y2, describe same-provider refunds, and demonstrate why refunded cancellation cannot be undone.

Practice a small live change: add a room type by adding a product, factory and Main registration; leave RoomLoader alone. Use this as practice only, not as a substitute for the instructor's Part D request. Do not add the practice feature to the final baseline unless asked.
