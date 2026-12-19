# db-fundamentals-b-bright-path-tutoring

## Bright Path Tutoring Centre: Data and Business Questions

Starter materials for the Database Fundamentals applied lab. Read the lab brief alongside these files; it explains the business and how your work is assessed. There is no starter code: you design and build the database from the brief.

### What you are given

- `data/sessions.csv`, `data/rate_changes.csv`, `data/tutors.csv`: today's records.
- `BUSINESS_QUESTIONS.md`: the questions your database and SQL must answer, and the rule it must enforce. Your schema and queries are checked against it.

The files are exports from how the business keeps its records today. They are messy on purpose. Read them before you design anything: they show what goes wrong when the data lives this way.

### Setting up PostgreSQL

The lab uses PostgreSQL. The quickest setup is Docker:

```
docker run --name labdb -e POSTGRES_PASSWORD=lab -p 5432:5432 -d postgres:17
```

Then connect with any client (psql, IntelliJ's database tool, DBeaver) to `localhost:5432`, user `postgres`, password `lab`. Load the CSV files with your client's import tool or with `\copy` in psql.

### What you hand in

See the lab brief for the full list. In short:

1. `MODEL.md`, committed before you write any schema: your draft ERD and your ambiguity log. Your reviewer reads it, and when it was committed, in the live review.
2. Your schema (DDL) and seed-data scripts. Your constraints must make a double-booked tutor impossible.
3. Your SQL answers to every question in `BUSINESS_QUESTIONS.md`, each with a one-line note.
4. A Java data-access layer over JDBC for two of your entities, with full create, read, update and delete and a small runnable demo. Every query must use parameters: never build SQL by pasting values into a string.
5. Your design rationale and one improvement beyond the brief.

---

## My submission: where to find everything

| Deliverable | Location |
|---|---|
| Data model: ERD and ambiguity log | `MODEL.md` |
| Schema (DDL) and seed data | `sql/01_schema.sql`, `sql/02_seed.sql` |
| SQL answers to the business questions | `sql/03_queries.sql` |
| Improvement beyond the brief (billed-lesson view) | `sql/04_improvement.sql` |
| Proof the rules are enforced (12 checks, all PASS) | `sql/05_constraint_tests.sql` |
| Schema and query-answer regression tests (17 checks, all PASS) | `sql/06_schema_and_query_tests.sql` |
| Java tests for the data-access layer (30 JUnit tests) | `java/test/` |
| Java data-access layer and demo | `java/` (see below) |
| Design rationale | `RATIONALE.md` |

### Database setup and run order

I used a local PostgreSQL server (version 18) instead of Docker. The schema works unchanged on 17 and 18.

1. Create an empty database called `brightpath`.
2. Run `sql/01_schema.sql`. It enables the `btree_gist` extension (needed for the double-booking constraint) and can be re-run at any time to reset the tables.
3. Run `sql/02_seed.sql`. `SELECT count(*) FROM session;` should return **38**.
4. Run `sql/03_queries.sql` and `sql/04_improvement.sql`. If your client shows only the last result, run one query at a time.
5. Run `sql/05_constraint_tests.sql` and `sql/06_schema_and_query_tests.sql` and read the Messages tab: every line should start with PASS. The first undoes each test it makes; the second only reads. The data is unchanged either way.

The seed data is cleaned from the CSVs. The cleaning decisions (collapsed reschedule chain, the double-booked session left out, rate start dates) are listed at the top of `sql/02_seed.sql` and explained in `MODEL.md`.

---

## Java data-access layer (JDBC)

Create, read, update and delete for two entities, **Guardian** and **Student**, over plain JDBC.

### Layout

```
java/
  src/com/brightpath/
    db/     Database (connections from env vars), DataAccessException (keeps the SQLSTATE)
    model/  Guardian, Student (immutable records, validated on construction)
    dao/    Dao<T,ID> (the contract), GuardianDao, StudentDao
    Demo.java   runnable walk-through
  lib/      PostgreSQL JDBC driver jar (latest: https://jdbc.postgresql.org/download/)
  run.ps1   compile + run on Windows      run.sh   compile + run on Linux/macOS
```

### Run it (Windows PowerShell, from the `java` folder)

```powershell
$env:BP_DB_PASSWORD = "your-postgres-password"   # this window only, never committed
.\run.ps1
```

Optional overrides: `BP_DB_URL` (default `jdbc:postgresql://localhost:5432/brightpath`) and `BP_DB_USER` (default `postgres`). The database must already be loaded with `sql/01_schema.sql` and `sql/02_seed.sql`. Needs JDK 17+ (built and tested with 21). No Maven or Gradle needed.

### Rules the code follows

- **Parameterised queries only.** Every statement is a `PreparedStatement` with `?` placeholders; no SQL is ever built by joining strings. Even the name search passes its text as a parameter (and escapes `%` and `_`).
- **Safe resource handling.** Each method opens its `Connection`, `PreparedStatement` and `ResultSet` in try-with-resources, so they close even when an exception is thrown.
- **No secrets in code.** The password is read from an environment variable.
- **Errors keep their meaning.** `SQLException` is wrapped in an unchecked `DataAccessException` that exposes the SQLSTATE, so callers can tell a foreign-key refusal (`23503` or `23001`, depending on the PostgreSQL version) from a duplicate (`23505`).

### Tests

30 JUnit 5 tests cover create, read, update and delete for both DAOs, the foreign-key and unique refusals, the injection-style and wildcard search inputs, and the model validation. They run against the real database and remove everything they create. `lib/` includes the JUnit console jar, so nothing extra is needed:

```powershell
$env:BP_DB_PASSWORD = "your-postgres-password"
.\run-tests.ps1
```

Expected ending: `30 tests successful`, `0 tests failed`. The database must already hold the seed data from `sql/02_seed.sql`.

### What the demo shows

Create a guardian and a student, read them back, update them, search (including an injection-style string that matches nothing), try to delete the guardian while the student exists (the database refuses: `ON DELETE RESTRICT`), then delete the student and guardian. It leaves the database as it found it.
