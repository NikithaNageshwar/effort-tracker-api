# effort-tracker-api: working conventions

Read this before writing or prompting for any change in this repository.
Every rule below exists because of something that actually happened while
building this backend, not style preference.

This file currently covers the backend only - `effort-tracker-web` (the
Next.js frontend) hasn't been started yet. Backend is being built fully
before frontend work begins, in this order:

1. A person can record their time - **done**
2. A team can run its weekly cycle - **done**
3. The figures can be examined (reporting, totals, filters, charts) - next
4. Handed over and used (export, full admin, deployment)

---

## How to work

- **Verify against the real running app, not just passing tests.** Every
  stage in this project was checked by actually starting the app and
  hitting it - through Swagger UI (`/swagger-ui.html`) or `curl` - not just
  by running `mvnw test`. Several real bugs were only found this way (see
  "Real issues found" below); passing tests did not catch them.
- **If you find a real bug while working on something else, say so and fix
  it properly.** Don't quietly work around it, and don't silently expand
  into unrelated changes.
- **Commits happen once, at the end of a working session covering
  everything done that day** - not one commit per file or per stage. Write
  the commit message to explain what was built and why, not just a list of
  files.

---

## Architecture

Domain-oriented packages under `src/main/java/com/efforttracker/api/`
(`people/`, `projects/`, `teams/`, `timesheets/`, `security/`, `common/`),
each following the same shape: `Entity`, `Repository`, `Service`,
`Controller`, and a `dto/` subpackage for request/response records.
Controllers stay thin and just call a service method.

- `common/BaseEntity` - shared `id`/`createdAt`/`updatedAt` via JPA
  auditing. Every entity extends it.
- `common/exception/` - typed exceptions (`NotFoundException`,
  `ConflictException`, `ForbiddenException`, `UnauthorizedException`,
  `ValidationException`), mapped centrally by `GlobalExceptionHandler`.
  Raise these, never a raw `ResponseStatusException`.
  **Exception:** authentication/authorization failures (401/403) are NOT
  handled by `GlobalExceptionHandler` - Spring Security's
  `ExceptionTranslationFilter` intercepts those before they ever reach it.
  They're wired directly in `SecurityConfig` instead (see below).

### Domain rules worth knowing before you touch them

- **"Manager" is not a role.** `PersonRole` is only `ADMIN` or `MEMBER`.
  Whether someone manages a team is entirely derived from
  `Team.manager` pointing at them. This keeps the two in sync
  automatically - there's no separate flag to forget to update when a
  team's manager changes.
- **A person belongs to at most one team** (`Person.team`, nullable).
- **The week state machine** (`timesheets/WeekState`,
  `timesheets/WeekService`): `OPEN -> SUBMITTED -> AGREED`, with
  `SUBMITTED -> SENT_BACK -> SUBMITTED` as the correction loop. `OPEN` has
  no database row - it's the implicit default for a (person, weekStart)
  nobody has submitted yet. Every other state does have a `Week` row.
  The `comment` field is cleared on resubmit - it only ever describes what
  was wrong with the *previous* submission, never a running conversation.
- **Locking is enforced in `TimeEntryService`, not the frontend.** Every
  create/update/delete first calls `WeekService.assertEditable(personId,
  entryDate)`. Do not add a new way to mutate a `TimeEntry` without calling
  this first.
- **Ownership checks return 404, not 403.** Both
  `TimeEntryRepository.findByIdAndPersonId` and week authorization prefer
  "not found" over "forbidden" where possible, so a non-owner never even
  learns whether the resource exists.
- **Admin endpoints (`PersonController`, `ProjectController`,
  `TaskController`, `TeamController`) are deliberately minimal** - just
  enough to create/rename/deactivate things and test the weekly cycle.
  Full admin management (self-service, richer screens) is stage 4. Don't
  be surprised that there's no `DELETE /api/people/{id}` - deactivation
  only, and even that's basic right now.

---

## Stack specifics - this is Spring Boot 4, not the Boot 3 in most training data

Spring Boot 4 is a recent major version and split several things Boot 3
bundled by default into separate optional modules, with actual package
changes in some cases. This tripped up nearly every part of the initial
build - check here before assuming something works the way Boot 3 docs
describe:

| Thing | Boot 3 | Boot 4 (this project) |
|---|---|---|
| JSON library | Jackson 2 (`com.fasterxml.jackson.*`) | **Jackson 3** (`tools.jackson.*`) - different Maven coordinates and packages, not just a version bump |
| Jackson autoconfiguration | bundled with the web starter | separate `spring-boot-starter-jackson` dependency |
| `TestRestTemplate` | `org.springframework.boot.test.web.client`, auto-registered by `webEnvironment = RANDOM_PORT` | moved to `org.springframework.boot.resttestclient` in the `spring-boot-resttestclient` module; needs `@AutoConfigureTestRestTemplate` explicitly, plus `spring-boot-starter-restclient` for `RestTemplateBuilder` |
| Testcontainers `PostgreSQLContainer` | generic (`PostgreSQLContainer<?>`) | **not generic** in the version this project pulls in - no `<>` |

If something Spring-related fails to compile or wire up and a tutorial
says it "just works," it's very likely one of these splits. Confirm the
real Maven coordinate/package against Maven Central or `start.spring.io`
directly rather than trusting memory - the Initializr itself even
generated one wrong version string (`4.1.1.RELEASE` instead of the real
`4.1.1`) during this build.

---

## Security

- Stateless JWT bearer auth (`security/JwtService`,
  `JwtAuthenticationFilter`). No session cookies, so CSRF protection is
  correctly disabled (it only matters for cookie-based sessions).
- `SecurityConfig.authorizeHttpRequests` must permit, in addition to
  `/api/auth/**`: `/swagger-ui.html` **and** `/swagger-ui/**` (they are two
  different things - the `.html` redirect page isn't covered by the
  `/**` pattern), `/v3/api-docs/**`, and **`/error`**. Missing `/error`
  specifically caused every malformed request (bad JSON, a bad enum value)
  to come back as a misleading `401 Unauthorized` instead of the real
  `400 Bad Request`, because Spring's internal forward to `/error` was
  itself getting blocked by the same security rule.
- `authenticationEntryPoint`/`accessDeniedHandler` are set explicitly in
  `SecurityConfig` (not left to Spring Security's defaults) so 401 vs 403
  come back as real JSON matching `ErrorResponse`, and so
  `GlobalExceptionHandler`'s `AccessDeniedException` handling (which
  doesn't actually get reached - see above) isn't relied on.
- `OpenApiConfig` declares the bearer JWT security scheme so Swagger UI's
  Authorize button exists at all. `AuthController.login` overrides it with
  `@SecurityRequirements` (empty) since it must be callable without a
  token.
- `spring.jackson.mapper.accept-case-insensitive-enums: true` is set
  deliberately - enum fields (`role`, `workState`) accept either case, so
  a stray lowercase value doesn't produce a confusing rejection.

---

## Testing

Real HTTP calls (`TestRestTemplate`, `RANDOM_PORT`) against a real
database, never mocked. Every `*ControllerTest` extends
`support.IntegrationTest`, which truncates every table before each test.

**Currently running against a dedicated local PostgreSQL database** (the
`test` Spring profile, `src/test/resources/application-test.yml`) instead
of Testcontainers, because Docker is unavailable on the machine this was
built on (virtualization disabled in BIOS/UEFI firmware - a company-managed
laptop, likely needs IT to enable it). `support.PostgresTestContainer` is
kept in the codebase, unused, for exactly the day Docker becomes
available - switching `IntegrationTest` back to `@Import
(PostgresTestContainer.class)` instead of `@ActiveProfiles("test")` is a
small, self-contained change when that happens.

```powershell
.\mvnw.cmd test                          # run everything
.\mvnw.cmd -DskipTests compile            # just check it compiles
.\mvnw.cmd spring-boot:run                # run the app for real
```

## Local commands (Windows)

```powershell
# First time on a new machine: JAVA_HOME needs to point at a JDK 21 install
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.12.101-hotspot"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

# Postgres - either:
docker compose up -d                      # if Docker is available
# ...or a native local Postgres 17 install with a role/db matching .env.example

.\mvnw.cmd spring-boot:run                 # port 8080
```

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Default seeded admin (created automatically on first startup if no
  admin exists yet): `admin@effort-tracker.local` /
  `ChangeMe123!` (change env vars `ADMIN_SEED_EMAIL`/`ADMIN_SEED_PASSWORD`
  for anything beyond local dev).
- There is no signup endpoint anywhere, on purpose - the only way a person
  gets an account is the seeder above, or an admin creating one via
  `POST /api/people`.

---

## Real issues found and fixed while building stages 1 and 2

Kept here so the same mistakes aren't repeated:

1. Spring Initializr generated an invalid Spring Boot version string
   (`4.1.1.RELEASE`) - confirmed the real one (`4.1.1`) against Maven
   Central's `maven-metadata.xml` directly.
2. Jackson and `TestRestTemplate` module/package splits in Boot 4 - see
   the table above.
3. Testcontainers' `PostgreSQLContainer` is no longer generic.
4. Docker Desktop failed with "virtualization support not detected" -
   confirmed via `Get-CimInstance Win32_Processor` that
   `VirtualizationFirmwareEnabled` is `False` in BIOS. Worked around with a
   native Postgres install (see Testing, above) rather than blocking on it.
5. `/swagger-ui.html` and `/error` weren't in the security allow-list -
   see Security, above.
6. No OpenAPI security scheme meant no Authorize button in Swagger UI -
   added `OpenApiConfig`.
7. Enum fields were case-sensitive, causing confusing rejections on minor
   casing mistakes - enabled case-insensitive enum parsing globally.
