# Dispatch and service side (shenya)

## What this part does
When a citizen reports an accident, this part decides which services are needed, alerts the nearest
available ones, lets the first service that accepts take the case, and tracks it until it is done.
It supports Sri Lanka's 1990 ambulance line and does not replace it.

## How dispatch works
1. `DispatchRules` decides the needed service types (AMBULANCE, POLICE, FIRE) from type, severity and injured.
2. One `ServiceNeed` with status WAITING is saved for each type.
3. `NearbyServiceFinder` uses the Haversine distance to find the nearest available services of that type.
   It tries 10 km, then 25 km, then 50 km, and stops at the first radius that finds someone. Up to 3 are alerted.
4. Each alert goes through `AlertService` (WebSocket, with SMS fallback) and is logged as a `Notification`.
5. A service presses Accept. One atomic database update decides the winner. The others get 409.
6. The winner reports ON_THE_WAY, ARRIVED and DONE, in this order. When every need is DONE, the accident becomes RESOLVED.
7. If nobody accepts, `escalate()` searches 25 km then 50 km and alerts only services not alerted before.
8. The dashboard (`static/service/dashboard.html`) uses the same RoadSafe look as the citizen page. It shows waiting
   cases and my cases, with Accept and status buttons, a map, a directions link, a Start shift button, an alert sound
   and tab flashing.

## Endpoints

| Method | URL | Who | Result |
|---|---|---|---|
| PATCH | /api/accidents/{id}/accept | SERVICE | 200 `{message}`, or 409 if taken or not needed |
| PATCH | /api/accidents/{id}/status?status=ON_THE_WAY | SERVICE | 200, 403 not your case, 409 wrong order, 400 bad value |
| GET | /api/services/me/pending | SERVICE | waiting cases of my type, nearest first |
| GET | /api/services/me/history | SERVICE | cases I accepted, newest first |

Errors use `{ "message": "..." }`. The full contract is in `docs/api.md`.

## Dispatch rules
- AMBULANCE if injured, or severity is SERIOUS or CRITICAL.
- FIRE if the type is FIRE or ROLLOVER.
- POLICE if the type is COLLISION, PEDESTRIAN, ROLLOVER or MOTORCYCLE, or severity is CRITICAL.
- If nothing matches, POLICE, so a report is never left with nobody assigned.

## Design decisions
- **Atomic accept.** Read-then-write would let two services both win. One `UPDATE ... WHERE status = 'WAITING'`
  lets the database pick one winner. The rows changed (1 or 0) decide between success and 409.
- **Interfaces for alerts.** Dispatch uses small interfaces (`ServiceAlertSender`, `PublicAlertSender`), so the
  alert system could be built by another member and connected without changing dispatch.
- **Plain, testable logic.** `DispatchRules` and `DistanceUtil` take plain values, so they are easy to unit test.
- **Status order is enforced on the server.** The page only offers the next step, but the server checks it again.
- **Privacy.** The service view never contains the reporter's id or name.
- **Safe pages.** Server text is shown with `textContent`, never `innerHTML`.
- **Message content is tested.** After a bug where the public map got a fixed DONE, tests now check what is inside
  each message, not only that one was sent.

## Tests (./mvnw clean test, 43 tests for this part, 0 failures)

| Test | What it proves | Tests |
|---|---|---|
| DistanceUtilTest | known real distances, zero for the same point, same value in both directions | 5 |
| DispatchRulesTest | correct services, and every combination gets at least one service | 7 |
| NearbyServiceFinderTest | nearest first, max 3, skips busy and other types, widens 10/25/50 km, skips already-alerted on escalation | 8 |
| DispatchServiceImplTest | one need per type, alerts and notifications saved, alert payload carries the real accident values, need saved even if nobody is near, escalate only touches WAITING needs | 5 |
| AcceptServiceTest | 1 row means win, 0 means lose, winner sets IN_PROGRESS, public messages carry the real values (need_update ACCEPTED, status_update IN_PROGRESS), loser sends nothing | 6 |
| StatusServiceTest | only the accepting service, steps in order, times stored, public message carries the new status (not a fixed DONE), RESOLVED only when all needs are DONE | 8 |
| ServiceCaseServiceTest | pending is nearest first and skips closed accidents, history lists my accepted cases | 3 |
| AcceptRaceTest | real H2 database and 2 threads: over 20 rounds exactly one Accept wins | 1 |

Tested by hand, not automatically: the dashboard (Accept, status steps, map, Start shift, beep, tab flashing)
and the HTTP layer (403 for a citizen account, 409 for a second Accept).

## Limitations (stated honestly)
- The dispatch rules are our own assumptions and would need agreement with the authorities.
- Services in the demo are test accounts. All dispatch is demo-only, not real emergency dispatch.
- Real reports only reach dispatch once `ReportService` calls `DispatchService.dispatch` (Member B).
  Until then, cases were created by a demo-only seeder that is not in the repository.
- Escalation only runs when Member A's timer calls `escalate`.
- The dashboard polls every 15 seconds as a catch-up. It needs internet and loads the map library from a public server.
- Nearby search reads all services and filters in Java. This is fine for a demo and slow for a large system.
- Pending cases are not limited by distance.
- Accept returns 409 for an unknown accident as well as for a taken one.
- The race test runs on H2, not on MySQL.