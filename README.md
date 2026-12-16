# Appointments API

![CI](https://github.com/JsebastianT/appointments-api/actions/workflows/ci.yml/badge.svg)
![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.4-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-336791?logo=postgresql&logoColor=white)

A REST API for scheduling medical appointments. Patients book time with doctors, and the API enforces
the clinic's rules: weekday hours, 15-minute steps, no double booking for either the doctor or the
patient, and only upcoming appointments can be cancelled. It also returns each doctor's free slots for
a given day.

## Features

- **Booking rules:** weekdays from 08:00 to 18:00, durations of 15 to 120 minutes in 15-minute steps, future dates only
- **Conflict detection:** returns `409 Conflict` if the doctor or the patient already has an overlapping appointment
- **Availability:** free 30-minute slots per doctor and day, excluding booked and past times
- **Clear errors:** every error is an [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) problem detail (`400`, `404`, `409`, `422`)
- **Versioned schema:** Flyway migrations with constraints and indexes for the agenda queries
- **Interactive docs:** OpenAPI and Swagger UI generated from the code

## Endpoints

| Method | Path | Description |
| --- | --- | --- |
| `POST` | `/api/patients` | Register a patient |
| `GET` | `/api/patients/{id}` | Get a patient |
| `GET` | `/api/patients/{id}/appointments` | A patient's appointments |
| `POST` | `/api/doctors` | Add a doctor |
| `GET` | `/api/doctors?specialty=` | List doctors, optionally by specialty |
| `GET` | `/api/doctors/{id}/availability?date=` | Free slots for one day |
| `GET` | `/api/doctors/{id}/appointments?date=` | A doctor's agenda for one day |
| `POST` | `/api/appointments` | Book an appointment |
| `GET` | `/api/appointments/{id}` | Get an appointment |
| `PATCH` | `/api/appointments/{id}/cancel` | Cancel an upcoming appointment |

### Example

```bash
curl -X POST localhost:8080/api/appointments \
  -H "Content-Type: application/json" \
  -d '{"patientId": 1, "doctorId": 2, "startTime": "2030-01-15T10:00:00", "durationMinutes": 30, "reason": "Checkup"}'
```

A second booking for the same doctor at 10:15 returns:

```json
{
  "type": "about:blank",
  "title": "Scheduling conflict",
  "status": 409,
  "detail": "The doctor already has an appointment at that time",
  "instance": "/api/appointments"
}
```

## Architecture

```mermaid
flowchart LR
    C[Client] --> CT[Controllers<br/>validation]
    CT --> S[Services<br/>scheduling rules]
    S --> R[Spring Data JPA<br/>repositories]
    R --> DB[(PostgreSQL)]
    F[Flyway migrations] --> DB
    CT -.errors.-> H[Exception handler<br/>RFC 9457]
```

The code is organized by feature (`patient`, `doctor`, `appointment`), each with its entity,
repository, service, DTOs and controller. Time comes from an injected `Clock`, so the scheduling
rules are tested against a fixed date.

## Run it

```bash
git clone https://github.com/JsebastianT/appointments-api.git
cd appointments-api
docker compose up -d --build
```

Then open http://localhost:8080/swagger-ui.html. Four doctors are seeded by the migrations.

To run without Docker, start PostgreSQL and run `mvn spring-boot:run`
(configure it with `DB_URL`, `DB_USER` and `DB_PASSWORD`).

## Tests

```bash
mvn verify
```

- **Unit tests** (Mockito) for each scheduling rule: past dates, clinic hours, weekends, durations, double booking and free slots
- **End-to-end tests** (MockMvc) through HTTP, Flyway migrations and a real SQL database: booking, availability, cancellation, conflicts and error responses

GitHub Actions runs the suite twice on every push, against H2 and against a PostgreSQL 16 service,
and also checks that the Docker image builds.

## Tech stack

Java 21 · Spring Boot 3 (Web, Data JPA, Validation, Actuator) · PostgreSQL · Flyway · springdoc-openapi · JUnit 5 · Mockito · Docker

## Author

**Juan Sebastián Torres García**: Data Engineer | Software Engineer
[LinkedIn](https://www.linkedin.com/in/sebastian-torres-data)
