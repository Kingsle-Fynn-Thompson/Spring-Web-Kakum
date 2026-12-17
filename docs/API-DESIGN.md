# Book-a-Cabin: API Design Note (one page)

*Kakum Lodge. For review before any feature code is written.*

**Goal:** a guest books a cabin for a date range. The API refuses clearly when the dates overlap, never creates a second booking when the same request arrives twice, and keeps history. The existing endpoints and their 14 tests stay exactly as they are.

## Endpoint

`POST /api/cabins/{cabinId}/bookings`

- Header: `Idempotency-Key: <uuid>` (required). Body: `checkIn`, `checkOut`, `guests`, `guestName`, `phone`.
- The cabin is in the path, so an unknown cabin is a natural 404.
- The old `POST /api/bookings` is not changed. New bookings are read with the existing `GET /api/bookings/{id}`.

**Booking resource:** `id`, `cabinId`, `checkIn`, `checkOut`, `guests`, `guestName`, `phone` (as today), plus the new `status` (`CONFIRMED` or `CANCELLED`), `nightlyRate` and `totalPrice`. The new fields are additive, so existing consumers are not disturbed.

## Overlap rule

The check-in day counts and the check-out day does not. Two bookings for one cabin overlap only if `new.checkIn < existing.checkOut` and `new.checkOut > existing.checkIn`. A guest can arrive on the day another leaves.

## Status codes

| Situation | Status |
| --- | --- |
| First successful request | `201 Created` with `Location: /api/bookings/{id}` |
| Same key, same request again (retry) | `200 OK`, original booking returned, nothing new created |
| Cabin already booked for overlapping dates | `409 Conflict`, `code: CABIN_UNAVAILABLE` |
| Same key, different request | `409 Conflict`, `code: IDEMPOTENCY_KEY_REUSED` |
| Unknown cabin | `404 Not Found` |
| Invalid input or missing key | `400 Bad Request` with field-level detail |

## When the same request is sent twice

The server cannot tell a retry from a deliberate second booking by the booking details alone, so the client sends a unique `Idempotency-Key` and reuses it on every retry of the same attempt. The server remembers each key with the booking it created and a fingerprint of the request.

1. **First attempt:** check overlap, create the booking, remember the key, return `201`.
2. **Retry after a lost response:** key and fingerprint match, so return the original booking with `200`. No second booking.
3. **Same key, different dates or details:** return `409 IDEMPOTENCY_KEY_REUSED`. The original booking is not returned, because that would give the guest dates they did not ask for.
4. **Different guest, same dates, new key:** return `409 CABIN_UNAVAILABLE`.
5. **Two identical requests at the same instant:** the key lookup, overlap check and save run as one locked step in the service, so the second request waits and then takes path 2.

**When the first attempt fails:** a request refused with `400`, `404` or `409 CABIN_UNAVAILABLE` creates nothing, so its key is not remembered. A retry with the same key is judged afresh and can succeed if the dates have since been freed. Only a successful booking is recorded against a key.

## History and pricing

New bookings carry a status (`CONFIRMED` or `CANCELLED`) and an append-only event log, so a disputed stay can be reconstructed. A booking also stores the nightly rate and total it was made at. The total comes from one replaceable pricing rule, so seasonal pricing later replaces that rule and does not change the endpoint, the retry logic or the overlap check.

**Old endpoints and history:** `DELETE /api/bookings/{id}` keeps its responses (`204`, then `404` on a later `GET`), but it now marks the booking `CANCELLED`, keeps the record and appends a `CANCELLED` event, so a deleted booking can still be reconstructed. `PUT` is unchanged, so its overwrites are not logged. That is a known limit.

## Questions for the reviewer

1. Both 409 cases share one status and differ only by a `code` field in the error body. Is that clear enough for a client, or should key reuse get its own status?
2. A replay returns `200`, not `201`. Is that acceptable for clients that only treat `201` as success?
3. The old `DELETE` removes a booking permanently and `PUT` overwrites it, and existing tests pin this. I have decided that DELETE keeps the same responses but now cancels the booking and keeps the record (see History and pricing). Is there a reason not to?

## Changes since the check-in

- **Availability (improvement):** `GET /api/cabins/{cabinId}/availability?from=&to=` returns `200` with `available`, the clashing `bookedRanges` (dates only) and a price `quote`; `404` for an unknown cabin; `400` for missing, badly formatted or backwards dates. It uses the same overlap rule as booking.
- **Replay after cancellation:** a retry with the same key after the booking was cancelled returns `200` with the original booking and `status: CANCELLED`, so the client is told what actually happened.
- **History:** creating and cancelling a booking each append an event (with a snapshot of the booking) to an append-only log. `GET /api/bookings/{id}/history` returns the booking's current status and its events in order (`200`), including for cancelled bookings, and `404` if the booking never existed. Bookings made through the old `POST` have no `CREATED` event, and `PUT` changes are not logged.
- **Old endpoints:** their responses gain a `status` field. Nothing else about them changes, except that `DELETE` now cancels and keeps the record.
- **Reviewer questions:** the reviewer asked me to decide these myself. Decisions: one `409` status separated by a `code` field, `200` on a replay, and `DELETE` cancels and keeps the record.
