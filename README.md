# Kakum Lodge: Cabins API

Spring Boot API for Kakum Lodge's cabins and bookings, extended with a retry-safe
book-a-cabin feature for the **Spring Web Fundamentals** applied lab.

## What this is

A layered Spring Boot API (Spring Boot 4.1, JDK 21): controller, service and repository
layers, request and response DTOs with validation, and a global error handler. It stores
data in memory, so everything resets when the app restarts.

## Running it

Needs JDK 21 and Maven.

```bash
mvn spring-boot:run      # starts the API on http://localhost:8080
mvn test                 # runs all the tests
```

The API description is at `http://localhost:8080/swagger-ui.html`, and the exported spec is
in [docs/openapi.yaml](docs/openapi.yaml).

## The original endpoints

These are unchanged, apart from `DELETE /api/bookings/{id}`, which now cancels the booking and
keeps its record. It still returns `204`, and a later `GET` still returns `404`.

| Method | Path | What it does |
| --- | --- | --- |
| GET | `/api/cabins` | List the cabins |
| GET | `/api/cabins/{id}` | Fetch one cabin |
| POST | `/api/cabins` | Add a cabin |
| PUT | `/api/cabins/{id}` | Change a cabin |
| DELETE | `/api/cabins/{id}` | Remove a cabin |
| GET | `/api/bookings` | List bookings (optional `?cabinId=`) |
| GET | `/api/bookings/{id}` | Fetch one booking |
| POST | `/api/bookings` | Make a booking |
| PUT | `/api/bookings/{id}` | Change a booking |
| DELETE | `/api/bookings/{id}` | Cancel a booking |

## Added for the book-a-cabin feature

| Method | Path | What it does |
| --- | --- | --- |
| POST | `/api/cabins/{cabinId}/bookings` | Book a cabin. Requires an `Idempotency-Key` header. See the outcomes below. |
| GET | `/api/cabins/{cabinId}/availability?from=&to=` | Is the cabin free for these dates, and what would it cost? |
| GET | `/api/bookings/{id}/history` | The recorded history of a booking, including after cancellation. |

Outcomes of `POST /api/cabins/{cabinId}/bookings`:

| Status | When |
| --- | --- |
| `201 Created` | A new booking was made. `Location` points to it. |
| `200 OK` | The same key and request were sent again. The original booking is returned and nothing new is created. |
| `409 Conflict`, `code: CABIN_UNAVAILABLE` | The cabin is already booked for overlapping dates. |
| `409 Conflict`, `code: IDEMPOTENCY_KEY_REUSED` | The key was already used for a different request. |
| `404 Not Found` | Unknown cabin. |
| `400 Bad Request` | Invalid input, a missing key, or check-out not after check-in. |

Dates are half-open: the check-in day counts and the check-out day does not, so a guest can
arrive on the day another leaves.

## Try it

```bash
KEY=$(uuidgen)    # any unique value works; create a new one for each booking attempt

curl -X POST http://localhost:8080/api/cabins/3/bookings \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: $KEY" \
  -d '{"checkIn":"2027-01-08","checkOut":"2027-01-11","guests":2,"guestName":"Nana Asante","phone":"0277001122"}'
```

Run the `curl` command twice with the same `$KEY`: the first call returns `201`, the second returns
`200` with the same booking, and only one booking exists.

Run it twice with the same key: the first call returns `201`, the second returns `200` with the
same booking, and only one booking exists.

## Documents

- API design note: [docs/API-DESIGN.md](docs/API-DESIGN.md)
- OpenAPI spec: [docs/openapi.yaml](docs/openapi.yaml)
- Tests note (what is and is not covered): [docs/TESTING.md](docs/TESTING.md)
- Design rationale: [docs/DESIGN-RATIONALE.md](docs/DESIGN-RATIONALE.md)

## Submission

1. Repository link: this repository, `main` branch.
2. Check that `mvn test` passes on a fresh clone.
3. Be ready to trace a retried booking request through the code in the live review.