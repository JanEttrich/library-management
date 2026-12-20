# Library Management System – Requirements & Tech Stack

_As of Nov 30, 2026_

## Overview

Build a REST backend in Spring Boot that lets a small public library manage its catalog, its members and the lending of
books. It's a practice project: the scope is deliberately small enough to finish, but it touches the parts of Spring you
use at work (JPA, Security, transactions, scheduling, testing).

**In scope:** catalog, members, loans, reservations, fines, email reminders, simple reports, a REST API with OpenAPI
docs.

**Out of scope (for now):** a frontend, payments, multiple library branches, e-books. The Milestones section lists these
as optional extensions.

**User roles**

| Role                  | What they can do                                                                        |
|-----------------------|-----------------------------------------------------------------------------------------|
| Guest (not logged in) | Search and browse the catalog                                                           |
| Member                | Everything a guest can, plus view their own loans and fines, reserve books, renew loans |
| Librarian             | Manage books and copies, manage members, check books out and in, waive fines            |
| Admin                 | Everything a librarian can, plus manage staff accounts and view reports                 |

## Functional requirements

Each requirement has an ID so you can reference it in commits, tests and issues (e.g. `FR-L3`).

**Catalog (books and copies)**

- [x] FR-C1: Librarians can create, update and delete books (title, ISBN, authors, publisher, year, genre, description).
- [x] FR-C2: A book can have several physical copies, each with its own barcode and status (available, on loan,
  reserved, lost, damaged).
- [x] FR-C3: Anyone can search books by title, author, ISBN or genre, with paging and sorting.
- [x] FR-C4: The book detail view shows how many copies are available right now.
- [ ] FR-C5 (optional): Fetch book data by ISBN from the Open Library API to prefill the form.

**Members**

- [ ] FR-M1: Members can register with name, email and password, and get a unique membership number.
- [ ] FR-M2: Librarians can view, update, suspend and reactivate members.
- [ ] FR-M3: Members can view and edit their own profile.

**Loans**

- [ ] FR-L1: A librarian checks out a copy to a member; the due date is set automatically.
- [ ] FR-L2: A librarian checks a copy back in; the copy becomes available or goes to the next reservation.
- [ ] FR-L3: Members can renew a loan themselves, within the limits in Business rules.
- [ ] FR-L4: Members can see their current loans and loan history.
- [ ] FR-L5: Librarians can list all overdue loans.

**Reservations**

- [ ] FR-R1: Members can reserve a book (not a specific copy) when no copy is available.
- [ ] FR-R2: Reservations form a first-come, first-served queue per book.
- [ ] FR-R3: When a copy is returned, it is held for the first member in the queue, who is notified.
- [ ] FR-R4: Members can cancel their reservations.

**Fines**

- [ ] FR-F1: A fine is calculated automatically when an overdue copy is returned.
- [ ] FR-F2: Members can see their open fines; librarians can mark them paid or waive them.

**Notifications**

- [ ] FR-N1: A daily job emails members whose loans are due in 2 days or are overdue.
- [ ] FR-N2: Members get an email when a reserved book is ready for pickup.

**Reports (admin)**

- [ ] FR-A1: Most borrowed books in a given period.
- [ ] FR-A2: Number of active members, open loans and overdue loans.
- [ ] FR-A3: Total open and collected fines.

## Business rules

These rules are where the real logic lives. Put each one in the service layer, make the values configurable in
`application.properties` (`@ConfigurationProperties`), and give each one a unit test.

| Done | ID    | Rule                                                                                    | Default value |
|------|-------|-----------------------------------------------------------------------------------------|---------------|
| [ ]  | BR-1  | Loan period                                                                             | 21 days       |
| [ ]  | BR-2  | Maximum books on loan per member at once                                                | 5             |
| [ ]  | BR-3  | Maximum renewals per loan                                                               | 2             |
| [ ]  | BR-4  | A loan can't be renewed if another member has reserved the book                         | —             |
| [ ]  | BR-5  | Overdue fine per day                                                                    | €0.25         |
| [ ]  | BR-6  | Maximum fine per loan                                                                   | €10.00        |
| [ ]  | BR-7  | Members with open fines above a limit can't borrow or renew                             | €5.00         |
| [ ]  | BR-8  | Suspended members can't borrow, renew or reserve                                        | —             |
| [ ]  | BR-9  | A held reservation expires if not picked up in time; the copy goes to the next in queue | 3 days        |
| [ ]  | BR-10 | A member can't reserve a book they currently have on loan                               | —             |
| [x]  | BR-11 | A book with copies on loan can't be deleted                                             | —             |
| [ ]  | BR-12 | Two checkouts of the same copy at the same time must not both succeed                   | —             |

BR-12 is the interesting one: test it with two concurrent requests and solve it with `@Transactional` plus optimistic
locking (`@Version` on the copy).

## Non-functional requirements

- **Security:** Passwords hashed with BCrypt. Stateless authentication with JWT. Every endpoint checks the role from the
  Overview, and members can only see their own loans and fines.
- **Validation:** All input validated with Bean Validation. Errors come back in one consistent JSON format (RFC 9457
  Problem Details via `ProblemDetail`) with clear messages.
- **API design:** Resource-oriented URLs, correct HTTP status codes (201, 204, 404, 409), DTOs instead of exposing
  entities, paging on every list endpoint.
- **Persistence:** Schema managed by Flyway migrations, never `ddl-auto=update`.
- **Testing:** Unit tests for every business rule. Integration tests against a real PostgreSQL via Testcontainers. Aim
  for 80% line coverage on the service layer.
- **Documentation:** Interactive API docs at `/swagger-ui.html`, plus a README that explains how to run the project.
- **Operations:** Starts with one `docker compose up`. Health and metrics exposed via Actuator. Structured logs for
  checkouts, returns and fines.
- **Performance:** Catalog search answers in under 300 ms with 10,000 books. Avoid N+1 queries (check with SQL logging).

## Data model

```mermaid
erDiagram
    AUTHOR }o--o{ BOOK: "writes (book_authors)"
    BOOK ||--o{ COPY: has
    BOOK ||--o{ RESERVATION: "is reserved in"
    USER ||--o{ RESERVATION: makes
    COPY ||--o{ LOAN: "is lent in"
    USER ||--o{ LOAN: borrows
    LOAN ||--o| FINE: "may cause"

    AUTHOR {
        long id
        string name
    }
    BOOK {
        long id
        string isbn "unique"
        string title
        string description
        string publisher
        int publishedYear
        string genre
    }
    COPY {
        long id
        string barcode "unique"
        string status "enum"
        long version "@Version"
    }
    USER {
        long id
        string membershipNumber "unique"
        string name
        string email "unique"
        string passwordHash
        string role "enum"
        string status "enum"
    }
    LOAN {
        long id
        datetime checkedOutAt
        date dueDate
        datetime returnedAt "nullable"
        int renewalCount
    }
    RESERVATION {
        long id
        datetime createdAt
        string status "enum"
        datetime heldUntil "when READY"
    }
    FINE {
        long id
        decimal amount "BigDecimal"
        string status "OPEN, PAID, WAIVED"
    }
```

A Book is the title, a Copy is the physical item on the shelf. Loans point at a Copy, while Reservations point at a
Book, because a member wants any copy. Librarians and admins live in the same User table with a different role. Each
Loan has at most one Fine, created when it's returned late.

## REST API sketch

A starting point, all under `/api/v1`. Adjust as you go.

| Done | Method | Path                                         | Who       | Purpose                                                    |
|------|--------|----------------------------------------------|-----------|------------------------------------------------------------|
| [x]  | POST   | /auth/register                               | Guest     | Register a member (FR-M1)                                  |
| [x]  | POST   | /auth/login                                  | Guest     | Get a JWT: `{token, expiresIn}` (ADR 0003)                 |
| [x]  | GET    | /books?query=&genre=&page=&size=&sort=       | Guest     | Search the catalog (FR-C3)                                 |
| [x]  | GET    | /books/{id}                                  | Guest     | Book details with available copies (FR-C4)                 |
| [x]  | POST   | /books                                       | Librarian | Create a book (FR-C1)                                      |
| [x]  | PUT    | /books/{id}                                  | Librarian | Update a book (FR-C1)                                      |
| [x]  | DELETE | /books/{id}                                  | Librarian | Delete a book (BR-11)                                      |
| [x]  | POST   | /books/{id}/copies                           | Librarian | Add a physical copy (FR-C2)                                |
| [x]  | GET    | /books/{id}/copies                           | Librarian | A book's copies with barcode and status (FR-C2)            |
| [x]  | GET    | /copies/{id}                                 | Librarian | Copy details                                               |
| [x]  | PATCH  | /copies/{id}                                 | Librarian | Change a copy's status (lost, damaged)                     |
| [ ]  | GET    | /members?query=&status=&page=&size=          | Librarian | List and search members (FR-M2)                            |
| [ ]  | GET    | /members/{id}                                | Librarian | View a member (FR-M2)                                      |
| [ ]  | PUT    | /members/{id}                                | Librarian | Update a member (FR-M2)                                    |
| [ ]  | PATCH  | /members/{id}/status                         | Librarian | Suspend or reactivate (FR-M2)                              |
| [ ]  | PATCH  | /members/{id}/role                           | Admin     | Promote to librarian/admin or demote (staff accounts)      |
| [ ]  | GET    | /members/me                                  | Member    | Own profile (FR-M3)                                        |
| [ ]  | PATCH  | /members/me                                  | Member    | Edit own profile: name, email (FR-M3)                      |
| [ ]  | POST   | /loans                                       | Librarian | Check out: body has copyBarcode + memberId (FR-L1)         |
| [ ]  | POST   | /loans/{id}/return                           | Librarian | Check in (FR-L2)                                           |
| [ ]  | POST   | /loans/{id}/renew                            | Member    | Renew own loan (FR-L3)                                     |
| [ ]  | GET    | /members/me/loans?status=&page=&size=        | Member    | Current loans and history (FR-L4)                          |
| [ ]  | GET    | /loans/overdue?page=&size=                   | Librarian | Overdue list (FR-L5)                                       |
| [ ]  | POST   | /books/{id}/reservations                     | Member    | Reserve a book (FR-R1)                                     |
| [ ]  | GET    | /members/me/reservations                     | Member    | Own reservations with queue position (FR-R1, FR-R4)        |
| [ ]  | DELETE | /reservations/{id}                           | Member    | Cancel own reservation (FR-R4)                             |
| [ ]  | GET    | /members/me/fines                            | Member    | Own fines (FR-F2)                                          |
| [ ]  | GET    | /members/{id}/fines?status=                  | Librarian | A member's fines, to settle them (FR-F2)                   |
| [ ]  | POST   | /fines/{id}/pay, /fines/{id}/waive           | Librarian | Settle a fine (FR-F2)                                      |
| [ ]  | GET    | /reports/top-books?from=&to=                 | Admin     | Most borrowed (FR-A1)                                      |
| [ ]  | GET    | /reports/summary                             | Admin     | Counts and fine totals (FR-A2, FR-A3)                      |

Check-out, return and renew are modeled as actions (`POST …/return`) instead of PUTs on the loan. That's a common,
pragmatic choice when an operation triggers business logic.

Notes:

- **Who:** higher roles include the lower ones (Admin > Librarian > Member), as in the role table in the Overview.
- **`/members/me…`** endpoints act on the user from the token's `sub` (the user id, ADR 0003). Endpoints on a single
  loan or reservation (`renew`, `DELETE /reservations/{id}`) must check that it belongs to the caller; otherwise
  → 403 (or 404, to not reveal that it exists).
- **Members and staff** share the `users` table. `/members` lists all users; filter by role if staff should be
  hidden.
- **Open:** `POST /loans/{id}/return` needs the loan id, but at the desk the librarian scans the copy. Consider
  `POST /copies/{barcode}/return` or a body with `copyBarcode`, like check-out.

## Recommended technologies

Use Java 25 (the current LTS) with Spring Boot
4.x: [4.1.0 shipped in June 2026](https://spring.io/blog/2026/06/10/spring-boot-4/), so take whatever 4.x
version [start.spring.io](https://start.spring.io) offers by default. Everything below is mainstream in job postings, so
the practice pays off directly.

| Area                 | Technology                                     | Why                                                                   |
|----------------------|------------------------------------------------|-----------------------------------------------------------------------|
| Language and runtime | Java 25                                        | Current LTS; records for DTOs, pattern matching, virtual threads      |
| Framework            | Spring Boot 4.x                                | Latest major version, built on Spring Framework 7                     |
| Build tool           | Gradle                                         | Personal preference                                                   |
| Web layer            | Spring Web MVC                                 | Classic, synchronous REST; easier to learn and debug than WebFlux     |
| Persistence          | Spring Data JPA + Hibernate                    | Repositories, derived queries, `@Query`, paging, auditing             |
| Database             | PostgreSQL (H2 only for quick experiments)     | The real thing; behaves differently from H2 in subtle ways            |
| Migrations           | Flyway                                         | Versioned schema in plain SQL files                                   |
| Validation           | Jakarta Bean Validation                        | `@NotBlank`, `@Email`, custom validators like `@ValidIsbn`            |
| Security             | Spring Security + OAuth2 Resource Server (JWT) | Built-in JWT support, method security with `@PreAuthorize`            |
| Mapping              | MapStruct                                      | Entity ↔ DTO mapping without boilerplate, generated at compile time   |
| Boilerplate          | Lombok (optional)                              | Use sparingly; records already cover DTOs                             |
| Scheduling           | `@Scheduled` (Spring)                          | Daily reminder job (FR-N1), expiring reservations (BR-9)              |
| Email                | Spring Mail + Mailpit in Docker                | Mailpit catches all emails locally with a web UI to view them         |
| HTTP client          | Spring `RestClient`                            | Open Library lookup (FR-C5)                                           |
| API docs             | springdoc-openapi                              | Swagger UI generated from your controllers                            |
| Testing              | JUnit 5, Mockito, MockMvc, Testcontainers      | Unit, web-slice and full integration tests against real PostgreSQL    |
| Coverage             | JaCoCo                                         | Check the 80% target on the service layer                             |
| Monitoring           | Spring Boot Actuator                           | Health checks, metrics, info endpoint                                 |
| Local setup          | Docker Compose + `spring-boot-docker-compose`  | Boot starts PostgreSQL and Mailpit automatically when you run the app |
| CI (optional)        | GitHub Actions                                 | Build and test on every push                                          |

**Dependencies to tick on start.spring.io:** Spring Web, Spring Data JPA, PostgreSQL Driver, Flyway Migration,
Validation, Spring Security, OAuth2 Resource Server, Java Mail Sender, Spring Boot Actuator, Docker Compose Support,
Testcontainers. Add MapStruct and springdoc-openapi to `build.gradle` by hand.

**Optional frontend later:** Thymeleaf if you want to stay in Spring, or React/Angular against the REST API if you want
full-stack practice.

## Milestones

Build in this order. Each step leaves you with a working app and adds one new Spring concept.

1. **Project setup.** Generate the project, add Docker Compose with PostgreSQL, first Flyway migration, a health check
   via Actuator.
    - Learn: auto-configuration, profiles, `application.properties`.
2. **Catalog CRUD** (FR-C1 to FR-C4). Book and Copy entities, repositories, services, controllers, DTOs, validation,
   global error handling.
    - Learn: layered architecture, JPA relationships, `@RestControllerAdvice`, paging.
3. **Members and security** (FR-M1 to FR-M3). Registration, login, JWT, roles.
    - Learn: Spring Security filter chain, `@PreAuthorize`, password hashing.
4. **Loans** (FR-L1 to FR-L5, BR-1 to BR-4, BR-12). Check-out, return, renew.
    - Learn: transactions, optimistic locking, testing business rules.
5. **Reservations and fines** (FR-R1 to FR-R4, FR-F1, FR-F2, BR-5 to BR-10).
    - Learn: domain events (`ApplicationEventPublisher`), `BigDecimal` for money, `@ConfigurationProperties`.
6. **Notifications** (FR-N1, FR-N2). Scheduled jobs and email.
    - Learn: `@Scheduled`, `@Async`, Spring Mail, Mailpit.
7. **Reports and polish** (FR-A1 to FR-A3). Aggregate queries, OpenAPI docs, README, test coverage.
    - Learn: JPQL projections, springdoc-openapi, JaCoCo.

**Extensions once the core is done:** ISBN lookup via Open Library (FR-C5), caching search results with Spring Cache, a
frontend, GitHub Actions CI, deploying to a cloud host, or splitting notifications into a separate service with
RabbitMQ.
