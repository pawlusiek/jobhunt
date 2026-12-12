# ADR-006: Module `tracker` - recruitment tracker

- Status: Accepted
- Date: 2026-12-12
- Source: `docs/features/tracker/shape-notes.md` (shaping session, all decisions by the architect)

## Context
During the job search I do not keep any list of companies. To find out where I applied, who has not answered
and at which stage I am, I search the Sent folder of my mailbox. JobHunt has `profile` (done) and `offers` /
`alerts` (in progress); nothing covers my own recruitments. The milestone "I use the app for my own job
search" needs it. The module is also the first full run of the agent feature workflow
(`docs/workflow/feature-workflow.md`), so it must not overlap with kata tasks.

## Decision
**Module.** New module `dev.jobhunt.tracker`, hexagonal layout as `profile` (ADR-001). No dependency on
`profile`, `offers` or `alerts`.

**Model.**
- `Company`: name (unique per owner, case-insensitive), website, note. Created together with its first
  recruitment - no standalone companies.
- `Recruitment` (belongs to a company): optional job-ad data - link (plain URL) and text fields (position,
  requirements, what they offer, stack, my role / project).
- `TimelineEntry` (belongs to a recruitment): type, date, direction (`FROM_ME`, `FROM_THEM`, `NEUTRAL`), note.
  Types include closing types (offer accepted, rejected, withdrawn, closed by me) and `OTHER`, which never
  changes the stage.
- Every company has `owner_id`, taken from the application port `CurrentUser`. v1 adapter returns a fixed id
  from configuration (single user); a Keycloak adapter replaces it in week 9 without data migration.

**Domain rule.** The tracker decides whose turn it is in every recruitment and when to treat it as stalled or
abandoned, from the last timeline entry and the current time (`Clock`). Derived **at read time**, no scheduler:
- last entry `FROM_THEM` -> my turn; flagged "to reply" after `reply-due` days (default 2);
- last entry `FROM_ME` -> their turn; `STALE` after `stale-after` days (default 10);
- no entry for `ghosted-after` days (default 30) -> `GHOSTED` (outcome light red);
- closing entries give the final outcome: offer -> green, rejected -> red, withdrawn / closed by me -> grey;
- any new entry restarts the counters and revives a `GHOSTED` recruitment.
Thresholds live in configuration (`jobhunt.tracker.*`).

**Invariant.** A company has at most one open recruitment ("open" = not closed by a closing entry).
Opening a new recruitment while the previous one is `GHOSTED` adds a closing entry to the previous one
automatically; while it is still active the request is rejected with 409. Enforced in the database by a
partial unique index, so concurrent requests cannot break it.

**Delete = archive.** Companies, recruitments and timeline entries are archived (hidden by default,
restorable), never hard-deleted - history is useful later.

**API.** REST under `/api/v1/tracker` - companies with their active recruitment, recruitments, timeline
entries, list of companies filterable by stage / outcome, "whose turn" lists. Lists are **not paginated**:
an explicit exception to the `CLAUDE.md` rule, because the tracker holds < 100 companies by nature.
Errors as `ProblemDetail` (400 invalid input, 404 not found / archived, 409 invariant).

**Data safety.** A scheduled `pg_dump` of the database to a location outside the cluster before v1 is used
with real data (full CNPG backup to MinIO stays in week 4).

## Alternatives considered
- **Gmail sync in v1** - the strongest value, but OAuth with sensitive scopes, a stored refresh token without
  Sealed Secrets, polling (no public endpoint for push), mail-to-recruitment matching and attachment storage:
  1-3 weeks and overlap with planned tasks. Moved to v2 (read) and v3 (send).
- **Free-text timeline** - flexible, but no domain rule: the app would be a spreadsheet.
- **Several open recruitments per company** - first choice, reversed in the Socratic round: one active
  recruitment keeps the view small and gives a clear invariant.
- **`STALE` / `GHOSTED` stored by a nightly scheduler** - more moving parts, stale data between runs, overlap
  with kata 8; derivation at read time is always current and easy to test with a fixed `Clock`.
- **Owner = `CandidateId` from `profile`** - adds a dependency on another module; the `CurrentUser` port keeps
  the module independent and ready for Keycloak.
- **Module name `companies`** - the real aggregate is the recruitment; `tracker` also fits v2 (email, files).

## Measurements (for scaling / performance decisions)
Not applicable (single user, < 100 companies).

## Consequences
- Easier: a real tool from day one; a clear domain rule tested by moving the clock in Spock `where:` tables;
  v2 (Gmail) only adds a new source of timeline entries.
- Harder: derivation needs all entries of a recruitment on read - fine at this size, revisit if v2 imports
  thousands of emails (then store the derived state or index the last entry).
- Watch: the partial unique index must match the definition of "open"; thresholds may need tuning after a
  few weeks of real use.
- Wrong if: I start using the tracker with other people before Keycloak, or v2 shows that email threads, not
  manual entries, should be the primary timeline.

## Non-goals (v1)
Email (sync, sending) and attachments; parsing job ads; full-text search and an offer model; UI (separate task);
multiple users; LinkedIn integration.
