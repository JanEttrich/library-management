# 0002. VARCHAR with CHECK constraint for enum columns

- **Status:** Accepted
- **Date:** 2026-12-01
- **Related:** FR-C2, data model (copy, user, reservation and fine statuses)

## Context

Several columns hold a fixed set of values that map to Java enums (copy status, later user role/status, reservation status, fine status). In PostgreSQL there are two ways to restrict the allowed values:

- **Native enum type** (`CREATE TYPE copy_status AS ENUM (...)`): type-safe in the database, but Hibernate needs `@JdbcTypeCode(SqlTypes.NAMED_ENUM)` to map it. Values can be added, but dropping or renaming one is awkward, and the type is a separate object to manage.
- **`VARCHAR` + `CHECK`**: maps with plain `@Enumerated(EnumType.STRING)`, and changing the allowed values means dropping and re-adding the constraint in a new migration.

Each of these value sets is used by exactly one column, so a reusable database type brings no benefit.

## Decision

Enum-like columns are `VARCHAR(n) NOT NULL` with a `CHECK (column IN (...))` constraint, mapped with `@Enumerated(EnumType.STRING)`. The values in the constraint are the Java enum constant names, exactly as written (e.g. `'ON_LOAN'`).

## Consequences

- No special Hibernate mapping is needed, and `ddl-auto=validate` works with the default `varchar` type.
- Changing the allowed values is an ordinary Flyway migration (`DROP CONSTRAINT` / `ADD CONSTRAINT`).
- Watch out: Hibernate's schema validation does **not** check `CHECK` constraints. If the Java enum and the constraint drift apart, the problem only shows up as a constraint violation at insert time. An integration test that persists every enum value catches this.
- Renaming a Java enum constant requires a migration that updates existing rows as well as the constraint.
