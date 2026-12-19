# Tests note

88 tests, all passing (`mvn test`). The 14 tests that came with the project still pass unchanged.

## What is covered

| Area | Tests | What they check |
| --- | --- | --- |
| Existing behaviour | 14 (`BookingApiTest`, `CabinApiTest`) | The original contract: unchanged and still green. |
| Overlap rule | 8 (`BookingOverlapTest`) | Partial, contained, containing and identical dates clash. Arriving on the day another guest leaves, and leaving on the day another arrives, are allowed. A different cabin is unaffected. |
| 409 error shape | 3 (`ConflictHandlingTest`) | `409` carries `CABIN_UNAVAILABLE` or `IDEMPOTENCY_KEY_REUSED`. Existing errors have no `code` field. |
| Data and validation | 6 (`BookingDataTest`) | Request validation (missing dates, zero guests, blank name and phone). Status and price survive a save. Old-style bookings default to confirmed with no price. |
| Pricing and key store | 5 (`PricingAndKeyStoreTest`) | Total is nightly rate times nights. The key store finds, separates and misses keys correctly. |
| Happy path and error paths | 9 (`CabinBookingApiTest`) | `201` with `Location`, readable through the existing `GET`. `409` on overlap, `404` unknown cabin, `400` for a missing key, invalid body (with field detail) and check-out before check-in. `409` for a reused key. |
| Retry safety | 5 (`RetrySafetyTest`) | Same key twice returns `200` with the original booking and `Idempotent-Replayed: true`. Three sends still leave exactly one new booking. A different guest wanting the same dates gets `409`. A refused request creates nothing. A failed attempt does not use up its key. |
| Concurrency | 2 (`ConcurrentBookingTest`) | 20 threads start together. Identical requests create exactly one booking and everyone gets the same booking id. 20 different guests racing for the same dates produce exactly one booking and 19 `409`s. |
| Cancel and history | 8 (`CancelKeepsHistoryTest`) | `DELETE` still returns `204` then `404`. The record is kept as `CANCELLED` with its price. History shows `CREATED` then `CANCELLED`. A cancelled booking is hidden from the list and frees its dates. A retry after cancellation replays the original. `PUT` keeps a booking's price. |
| Error shapes | 4 (`ErrorShapeTest`) | Malformed JSON and a non-numeric id return `400` in the standard error shape. A bad date on an unknown cabin returns `400`, not `404`. An invalid phone number is rejected with field detail. |
| History endpoint | 7 (`BookingHistoryApiTest`) | `CREATED` then `CANCELLED` in order, with the booking as it was at each point and its price. History is still readable after cancellation. A retry adds no event. `404` for an unknown booking. A seeded booking returns an empty history. The spec documents the endpoint. |
| Availability (improvement) | 13 (`AvailabilityApiTest`) | Free and clashing ranges, dates only (no guest names), cancelled bookings free their dates, `404` and `400` cases. Five date ranges prove availability and booking always agree. |
| OpenAPI spec | 4 (`OpenApiSpecTest`) | The new endpoints document every response, the error schema has `code`, and the old paths are still present. |

## What is not covered, and known limits

- **Everything is in memory.** Bookings, idempotency keys and history events are lost on restart. Keys never expire and the key store only grows. No test covers a restart, because there is nothing to restore.
- **The lock only protects one running copy of the app.** The concurrency tests prove the lock works in one process. Several instances would need a database constraint. A passing concurrency test cannot prove there is no race. Its value is that it fails when the lock is removed, which I checked by removing the lock.
- **The old endpoints are not guarded.** `POST /api/bookings` and `PUT /api/bookings/{id}` still do no overlap check and do not take the booking lock, so they can still create overlapping bookings. I left them alone on purpose, to keep their contract. A race between an old-style call and a new-style call is possible and untested.
- **`PUT` overwrites are not logged,** and changing a booking's dates through `PUT` does not recalculate its price.
- **History is partial.** Events are logged when a booking is created through the new endpoint and when it is cancelled. A booking made through the old `POST` has no `CREATED` event, and `PUT` changes are not logged.
- **Guest count is not checked against the cabin's capacity.**
- **Phone numbers are returned in every booking response** and in each history event. The front desk needs them and the old endpoints already return them. I did not mask them.
- **The spec tests check that responses and fields exist,** not that every schema detail is accurate.
- **Availability can go stale.** A guest can book between a check and the booking call. The booking call remains the authority and returns `409`.
