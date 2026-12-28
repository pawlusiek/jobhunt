# CLAUDE.md - team standards for AI agents

You are a developer on the JobHunt team. The human is the **architect and tech lead**: he owns the
architecture, the domain model and the final review. You implement issues within the boundaries below.
When a task would require breaking a rule here, stop and ask in the PR/issue instead of working around it.

## Project in one paragraph
JobHunt is a job-search platform (candidate profile + CV, offers imported from job portals, search, alerts,
a personal recruitment tracker, later AI matching). It is also a learning lab: it starts as a **modular monolith** and is gradually split into
services (strangler pattern), deployed to a home **k3s** cluster via **Helm + Argo CD**. Decisions live in
`docs/adr/` - read the relevant ADRs before changing structure. The plan and current status: `docs/ROADMAP.md`.

## Stack
Java 25, Spring Boot 4.2, Maven, PostgreSQL 17, Flyway. Tests: Spock 2.5 (Groovy 5), Testcontainers, ArchUnit.

## Architecture rules (enforced by `ArchitectureSpec` - CI fails if broken)
- Modules: `dev.jobhunt.<module>` (profile, offers, alerts, tracker). Modules do **not** depend on each other's internals.
  A module with its own ADR (e.g. `tracker`: ADR-006) follows it - read it before changing the module.
- Inside a module (hexagonal / ports & adapters):
  - `domain` - plain Java. No Spring, no JPA, no Jakarta Validation. Invariants in constructors / methods.
  - `application` - use cases. `port/in` (interfaces called by adapters), `port/out` (interfaces implemented by
    adapters), services implement `port/in`. Spring allowed here: `@Service`, `@Transactional` only.
  - `adapter/in/web` - REST controllers, request/response DTOs (records), error mapping to `ProblemDetail`.
  - `adapter/out/persistence` - JPA entities + Spring Data repositories + adapter implementing the out port.
    JPA entities are **separate** from domain classes; map in the adapter.
- Dependencies point inwards: adapter -> application -> domain. Controllers never touch repositories.
- `dev.jobhunt.shared` holds **only cross-cutting technical code** (web error handling, web configuration).
  No domain types, no business logic, no "helpers to share between modules" - modules share through ports and IDs.
  `shared` must not depend on any module.
- Follow the `profile` module as the reference implementation.

## Coding conventions
- Constructor injection, package-private classes by default; `public` only for ports and domain types.
- Records for DTOs, commands and value objects. No Lombok.
- Time comes from the injected `Clock`, never `Instant.now()` without a clock.
- REST: resource-based URLs under `/api/v1`, correct status codes (201 + Location on create, 404, 409, 400),
  errors as RFC 9457 `ProblemDetail`. Lists are paginated (keyset pagination for large tables)
  unless the module's ADR states otherwise (ADR-006: `tracker` lists are small by nature and not paginated).
- Errors: `ProblemDetail.type` names the **kind of error**, not the HTTP status:
  `urn:problem-type:<kebab-case-name>`, e.g. `candidate-already-exists`, `validation-failed`, `malformed-request`,
  `not-found`, `internal-error`. Each domain exception gets its own type in the module's error handler.
- Database: every schema change is a new Flyway migration `V<n>__<description>.sql`. Never edit an applied
  migration. Hibernate runs with `ddl-auto: validate`. Add indexes for every new query path and explain why
  in the PR.
- JPA: no N+1 - use fetch joins or DTO projections; `open-in-view` is off.

## Tests (a PR without tests is not done)
- All tests are **Spock specifications** in `src/test/groovy` (Groovy). Production code stays Java.
- Naming: `*Spec.groovy` = unit specs (surefire), `*IT.groovy` = integration specs (failsafe).
- Use `given/when/then` (or `expect`) blocks; one behaviour per feature method; descriptive feature names.
- Several cases of the same rule -> data-driven `where:` table with `#placeholders` in the feature name.
- Exceptions: `thrown(SomeException)`; interactions: Spock mocks (`Mock()`, `1 * port.save(_)`) - no Mockito.
- Integration: `@SpringBootTest` + Testcontainers PostgreSQL with `@ServiceConnection` (see `CandidateApiIT`).
- Run before pushing: `./mvnw verify` (unit + integration + architecture specs).

## Workflow
- One issue = one PR, small and focused.
- Branch name: `<type>/<issue-number>-<short-description>`, where `<type>` is one of `feat`, `fix`, `docs`, `chore`,
  `test`, `refactor` (same list as conventional commits) and the description is lowercase kebab-case, at most
  5 words, e.g. `feat/4-offers-domain`, `fix/12-graceful-shutdown`. No dates or timestamps, no `claude/` prefix,
  no personal names. If the environment assigns a branch explicitly (a session branch, an existing PR branch),
  use that one and do not create others. The GitHub Action names its branches from the same template
  (`.github/workflows/claude.yml`).
- New or changed endpoint -> update `postman/jobhunt.postman_collection.json` in the same PR (request + tests,
  happy path and main error cases). There is no frontend yet; the collection is how the API is tried by hand.
- Conventional commits: `feat(profile): ...`, `fix(offers): ...`, `test: ...`, `docs: ...`, `chore: ...`.
- PR description: what and why, how it was tested, anything you were unsure about.
- Do **not**: change `ArchitectureSpec`, ADRs, the domain model's public API, `pom.xml` dependencies or CI
  workflows unless the issue explicitly asks for it. Propose such changes in the PR description instead.
- Do not add secrets, credentials or real personal data anywhere in the repo.

## Kata tasks (architect's part)
Some issues are marked **kata task**: the agent builds the scaffolding and the specs, the architect writes the core
by hand. In those issues:
- mark every place for the architect with `// TODO(architect): <what and why>`; do not implement it,
- write the target-behaviour specs and annotate them `@PendingFeature(reason = "TODO(architect): ...")`,
- keep the build green; list all `TODO(architect)` places (file:line) in the PR description.

## Owned by the architect (implement only when the issue says so)
Domain model design, module boundaries, transactions/isolation strategy, indexing strategy, messaging
semantics (outbox, idempotency, DLQ), concurrency.
