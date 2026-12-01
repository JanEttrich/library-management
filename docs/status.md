# Status

Overwrite this file before switching PCs. Keep it short.

**Last updated:** 2026-12-01

## Current milestone

2. Catalog CRUD (FR-C1 to FR-C4). Milestone 1 (project setup) is done.

## Done

**Milestone 1: Project setup**

- Spring Boot 4.2, Java 25, Gradle; `application.properties` (not YAML)
- Docker Desktop (WSL 2 backend), needed on both PCs
- `compose.yaml`: `postgres:18`, DB `library`, user `user1`, port `5432:5432`; Testcontainers uses `postgres:18` too
- `ddl-auto=validate`, `open-in-view=false`; `dev` profile with SQL logging via the shared run config in `.run/`
- `V1__create_catalog_schema.sql`: `author`, `book`, `book_authors` (composite PK), `copy` (with `version` for BR-12),
  indexes on `copy.book_id` and `book_authors.author_id`
- `config/HealthCheckFilterChain`: permits `/actuator/health`, everything else requires authentication (plain 403).
  Placeholder until milestone 3.
- ADR [0001](adr/0001-identity-columns-for-primary-keys.md): identity columns for primary keys
- ADR [0002](adr/0002-varchar-with-check-constraint-for-enums.md): `VARCHAR` + `CHECK` for enum columns

**Milestone 2 so far**

- Package layout: package by feature; `Author`, `Book`, `Copy` all live in `book` (catalog feature)
- Entities: `Book` → `Author` is a unidirectional `@ManyToMany` (`Set`, `@JoinTable(name = "book_authors")`, no
  cascade); `Copy` → `Book` is a unidirectional `@ManyToOne`, no `Book.copies` (FR-C4 counts via a query)
- Lombok re-added (`build.gradle`), no-Lombok rule removed from `CLAUDE.md`. Used on `Book` (`@Getter`,
  `@NoArgsConstructor`, `@AllArgsConstructor`)
- Skeletons: `BookController` (`/api/v1/books`), `BookService`, `BookRepository`, `BookDTO`
- `./gradlew test` is green, so the entity mappings validate against V1

## In progress

- Catalog CRUD: controller and service are mostly stubs (search, create, update, add copy return empty 200s)

## Next step

1. **Fix leftovers from the entity review:**
   - `Copy.version` needs `@Version`, otherwise there is no optimistic locking (BR-12)
   - `Copy.book`: add `fetch = FetchType.LAZY, optional = false`
2. **Fix controller/service issues** (found while updating this file, not discussed yet):
   - `searchBooks` returns `List<Book>`, i.e. entities; convention says DTOs only
   - `@Transactional` sits on the controller and is `jakarta.transaction.Transactional`; transactions belong on the
     service, using Spring's `org.springframework.transaction.annotation.Transactional` (supports `readOnly`)
   - `retrieveBook` returns `null` for an unknown id, which gives a 200 with an empty body. Throw an exception and map
     it to a 404 `ProblemDetail` in a `@RestControllerAdvice` in `common`
   - `createBook` should return 201 Created + `Location` header
   - `BookDTO.toBook()` passes `Collections.emptySet()`, which is immutable: adding an author later throws
     `UnsupportedOperationException`. Also: should a client-supplied `id` ever reach a new entity?
3. Decide the search API shape for FR-C3 (`query`/`genre` currently required, `sort` is a `boolean`); look at `Pageable`
4. **Catalog endpoints vs. security:** FR-C3 says guests can search, but every endpoint except health returns 403
5. Add MapStruct and springdoc to `build.gradle` (ask first)
6. Optional: ADR for re-adding Lombok (and which annotations are allowed on entities)

## Open questions

- **ON DELETE behaviour** for `book_authors` and `copy` FKs (currently `NO ACTION`, so deleting a book with copies
  fails). Decide together with BR-11.
- **ISBN normalization**: column is `VARCHAR(13)`; strip hyphens and validate before saving. Where does this live?
- **Constraint names** (e.g. `uq_book_isbn`) for easier error mapping: needs a new migration (V2), V1 is committed
- **Entity `equals`/`hashCode`**: needed once entities live in `Set`s across transactions. Avoid Lombok's
  `@Data`/`@EqualsAndHashCode`/`@ToString` on entities (lazy relations)
- **Encapsulation**: `Book.authors` exposed via getter (mutable); `CopyStatus` changes via setter or domain methods like
  `copy.checkOut()` (milestone 4)
- N+1 for authors in the paged book list: `@EntityGraph` / `join fetch`
- `Page` serialization: `@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)` or own page record
- The spec's `USER` table can't be named `user` (reserved word). Use `users` or `app_user`?
- Optional: integration test for `/actuator/health` over HTTP
- Tip: `curl` in WSL can't reach the Windows app on `localhost`; use `curl.exe` in PowerShell or WSL mirrored networking
- Later: delete `HELP.md`, start the `README.md`; JaCoCo whenever coverage reports are wanted
