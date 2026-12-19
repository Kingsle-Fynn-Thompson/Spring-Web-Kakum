# Design rationale

This explains why the book-a-cabin feature is built the way it is. The contract itself is in `API-DESIGN.md`. The tests are in `TESTING.md`.

## The problem

A slow connection makes a guest's app send the same booking request twice. Today that creates two bookings, and the API never checks whether the dates are already taken. These are two separate faults. Fixing only the overlap check would make things worse. A guest's retry of a successful booking would be refused with "cabin unavailable" for a booking that actually exists.

## How the create action stays safe under retry

The client sends a unique `Idempotency-Key` and reuses it on every retry of the same attempt. The server remembers each key with the booking it created and a fingerprint of the request.

**Why a key, and not something else:**
- Matching on the booking details (same cabin, dates and guest) cannot tell a retry from a deliberate second booking.
- A client-chosen id in the URL (`PUT /cabins/{id}/bookings/{clientId}`) would also be safe, but the existing API lets the server assign booking ids. A header leaves the resource model and the request body alone.
- A key in a header is a widely used pattern, so a client can add it once to every create call.

**Why a fingerprint is stored with the key:** if the same key arrives with different dates, returning the old booking would give the guest a stay they did not ask for. The fingerprint lets the server notice and refuse.

**Why the check and the save are one locked step:** `ConcurrentHashMap` makes single operations safe, but "check for overlap, then save" is two steps. Two requests could both pass the check. The key lookup, the overlap check and the save run inside one `synchronized` block in the service. Removing the block makes my own concurrency test fail.

**A failed attempt does not use up its key.** A request refused with `400`, `404` or `409` creates nothing, so nothing is remembered. A later retry with the same key is judged afresh. For the guest this is the useful behaviour, because dates that have since been freed can now be booked.

## Status codes

| Status | Why |
| --- | --- |
| `201 Created` | A booking was created by this request. `Location` points to the existing `GET /api/bookings/{id}`. |
| `200 OK` on a replay | Nothing was created this time, so `201` would be untrue. The original booking is returned, and `Idempotent-Replayed: true` tells the client which case it is in. The trade-off is that a client written to treat only `201` as success needs to handle `200` as well. |
| `409 Conflict` for overlap | The request is valid but conflicts with the current state of the server. |
| `409 Conflict` for key reuse | Also a conflict between the request and the server's state. The two cases are told apart by a machine-readable `code` field (`CABIN_UNAVAILABLE`, `IDEMPOTENCY_KEY_REUSED`), because a client acts differently on each. It asks the guest for other dates in the first case and has a bug to fix in the second. |
| `404` | Unknown cabin. The cabin is in the URL path, so this is natural. |
| `400` | Invalid input, with field-level detail, or a missing key. |

## Dates

The check-in day counts and the check-out day does not. One guest can leave in the morning and another arrive the same day. Refusing that would cost the lodge real nights. The overlap rule is one line: `new.checkIn < existing.checkOut && new.checkOut > existing.checkIn`.

## Not breaking what already works

- The existing `POST /api/bookings` is untouched. The new behaviour lives on a new endpoint.
- New fields (`status`, `nightlyRate`, `totalPrice`) are additive. The price fields are hidden for old bookings, so their responses only gain `status`.
- The `409` handler adds a `code` field that is left out of the JSON when empty, so existing errors look exactly as before.
- `DELETE` still returns `204` and a later `GET` still returns `404`. Internally it now cancels the booking and keeps the record.
- The original 14 tests pass unchanged.

## History is never lost

A booking now has a status. `DELETE` marks it `CANCELLED` instead of erasing it. An append-only event log records `CREATED` and `CANCELLED` with a snapshot of the booking. A deleted booking can therefore still be reconstructed, including the price it was made at. The front desk reads it with `GET /api/bookings/{id}/history`, which returns the current status and the events in order, and still works after cancellation. A cancelled booking stops blocking its dates. A retry after a cancellation replays what actually happened (status `CANCELLED`), not a `404`.

## Taking on seasonal pricing without a rewrite

Pricing sits behind one small interface, `PricingPolicy`, that returns a nightly rate and a total for a cabin and date range. Today's implementation is a flat rate. Seasonal pricing is a second implementation of the same interface. The endpoint, the request shape, the retry logic and the overlap check do not change. Each booking stores the rate and total it was made at, so a later rate change never rewrites a past stay.

## The improvement: availability

`GET /api/cabins/{cabinId}/availability?from=&to=` tells a guest's app whether the cabin is free and what the stay would cost, before the guest taps "Book". This means fewer bookings fail with `409`. It uses the same overlap method as booking, and a test checks that the two agree on five date ranges. It shows booked dates only, with no guest names. It can go stale, so the booking call stays the final authority.

## Limits I accepted

- **In-memory storage:** bookings, keys and history are lost on restart. Keys never expire.
- **One lock for one process:** several running copies would need a database constraint.
- **The old `POST` and `PUT` are not guarded:** they can still create overlaps. I kept their contract unchanged on purpose.
- **Retention is unbounded:** idempotency keys and history events stay in memory for the life of the process. The retention decision is written in the code, and a real deployment would expire keys (for example after 24 hours) and store history in a database.
- **Phone numbers are returned in booking responses and history events.** The front desk needs them, and the old endpoints already return them. The new endpoint validates the format, but nothing is masked.
- **History is partial:** events are logged for creation through the new endpoint and for cancellation, but not for `PUT` changes, and old-style bookings have no `CREATED` event.

With more time I would add a database, key expiry, an overlap check on the old endpoints behind a version change, and per-cabin locks.
