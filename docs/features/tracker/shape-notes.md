---
feature: tracker
context_type: brownfield
updated: 2026-12-12
checkpoint:
  current_phase: done
  phases_completed: [1.1, 1.2, 1.3, 1.4, 1.5, 1.6]
  frs_drafted: 8
  quality_check_status: accepted
---

# Shape notes: tracker (recruitment tracker; working name was `companies`)

## Current System
- JobHunt has modules `profile` (done), `offers` and `alerts` (in progress, kata). Nothing about companies or applications.
- Today (outside JobHunt): no list at all. I send emails to companies and later search the Sent folder to find them.

## Vision & Problem Statement (architect's own words, phase 1.1)
- Pain: it is hard to find which companies I applied to, which did not answer, and at what recruitment stage I am.
- Wanted (full vision, not yet scoped):
  - email exchange history per company shown as a conversation, all attachments in one place;
  - my notes per company (e.g. questions from a colleague who was recruited there);
  - "the company holds everything I need to track progress and keep materials";
  - sending emails from the application;
  - offer definitions per company (requirements, what they offer);
  - search (e.g. by salary range, benefits).
- Data entry: 1) paste a link to the job ad, 2) enter data by hand, 3) later: LinkedIn integration.

### Scope decision (locked 2026-12-12)
- **v1 = small core**: company, recruitment stage, contact dates, notes, link to the job ad as a plain URL,
  list "no answer for N days". Goal: removes the pain "where did I apply, who did not answer, which stage".
- **Rest of the vision -> backlog in stages** (not v1):
  - v2 (right after v1, second run of the same workflow): Gmail read sync - email history as a conversation,
    emails matched to recruitments; attachments (needs MinIO, task [14]);
  - v3: sending emails from the app (together with email sending in `alerts`);
  - offer definitions and search by salary / benefits belong to module `offers` (kata 2, kata 10) -
    the tracker will reference offers, not duplicate them;
  - pasting a job-ad link with automatic parsing reuses the portal adapters (kata 5);
  - LinkedIn integration: open question (LinkedIn terms forbid scraping; no public API for this).

## Access Control (locked 2026-12-12)
- Current: JobHunt has no authentication; reachable only in my home LAN (`jobhunt.home`). Users: only me.
- v1: no login. Exactly one user exists; every company belongs to that user.
- Ownership: column `owner_id`, set from an application port `CurrentUser`. Adapter v1 returns a fixed id
  from configuration; in week 9 a Keycloak adapter returns the JWT `sub`. Existing rows keep their owner -
  no data migration needed (the configured id becomes my Keycloak user id, or a one-line UPDATE maps it).
- No roles in v1.

## Success Criteria (locked 2026-12-12)
### Primary - the v1 flow
1. I find a job ad on a portal, paste its link into JobHunt and copy the ad into simple text fields
   (title, requirements, what they offer, stack, my role / project description).
2. The recruitment has a timeline: dated entries of a type (CV sent, reply received, interview stage N,
   offer, rejection, other) with an optional note - what was said, agreed, asked.
3. The recruitment stage and its colour come from the timeline: positive end = green (waiting for / got an
   offer), negative end = red.
4. A company has at most one recruitment in progress; earlier ones are history (archive). (Changed in 1.4 - see FR-005.)
5. "No answer for N days" list shows where I am waiting.
Done when: I stop searching my Sent folder - everything about a company and its recruitments is in one place.
### Secondary
- Simple UI (Thymeleaf / htmx) as a separate agent task right after v1; v1 is used through Postman.
### Guardrails
- No change to other modules (`profile`, `offers`, `alerts`); `ArchitectureSpec` and CI stay green.
- No real personal data (recruiter names, emails) in the repo - only in the database.
- Delivery: v1 = one agent task (plus fixes), within the weekend.
### Decisions
- Projects are fields of a recruitment in v1 (stack, role, description); a separate `Project` only if it repeats.
- Email sync is v2 (decided: v1 without email, v2 Gmail read right after).

## Functional Requirements (after Socratic round, locked 2026-12-12)
- FR-001: I can add a recruitment for a company by name; the company is created with the first recruitment
  (no standalone companies). Company: name (unique, case-insensitive), website, note. Priority: must. Change: new
  > Socrates: "a company without a recruitment is noise". Resolution: companies are created only together with a recruitment.
- FR-002: A recruitment has optional job-ad data: link and text fields (position, requirements, what they
  offer, stack, my role / project). Priority: must. Change: new
  > Socrates: "a recruitment without an ad" (recruiter writes first). Resolution: link and ad fields are optional.
- FR-003: I can add a timeline entry: type, date, direction (from me / from them / neutral), note.
  Types include `OTHER`, which never changes the stage. Priority: must. Change: new
  > Socrates: "types are too rigid". Resolution: `OTHER` type with a note; it does not affect the stage.
- FR-004: Stage and outcome are derived from the timeline; I can also close a recruitment by hand with a
  closing entry (e.g. withdrawn by me). Priority: must. Change: new
  > Socrates: "manual correction needed". Resolution: closing entry types; still derived from the timeline.
- FR-005: A company has **at most one recruitment in progress**; a new one can be opened only when the
  previous one is closed. The company view shows the active recruitment; closed ones on demand. Priority: must. Change: new
  > Socrates: "the view gets too big". Resolution: one active recruitment per company (domain invariant),
  > the rest is history shown on request. This replaces "several at once" from phase 1.3.
- FR-006: "Whose turn" lists derived at read time from the last timeline entry and the clock:
  last entry from them -> my turn, "to reply" after REPLY_DUE days (1-2);
  last entry from me -> their turn, `STALE` after STALE_AFTER days (7-14);
  no entry for GHOSTED_AFTER days (30) -> `GHOSTED` (light red, closed automatically by derivation).
  Thresholds in configuration. Any new entry restarts the counters and revives a `GHOSTED` recruitment.
  Priority: must. Change: new
  > Socrates: "the ball may be on my side". Resolution: two directions with different thresholds, plus STALE and GHOSTED.
- FR-007: I can edit companies, recruitments and timeline entries; delete = archive (kept, hidden by default,
  can be restored). Reason: history is useful later. Priority: must. Change: new
  > Socrates: "collaboration is a different model". Resolution: archive justified by history only;
  > sharing between users is a separate future feature (needs permissions), not a reason for archive.
- FR-008: I see the list of companies with their active recruitment's stage, filterable by stage / outcome.
  Priority: must. Change: new
  > Socrates: "filtering is needed with 30+ rows". Resolution: filter by stage / outcome in v1.

## User Stories
### US-01: track a recruitment from the ad to the outcome
- Given I found an ad of company "Acme" and Acme has no recruitment in progress
- When I add a recruitment for "Acme" with the ad link and text, then add a "CV sent" entry (from me) dated today
- Then Acme appears in the list with stage "applied", their turn, and no warning
- And after STALE_AFTER days without a new entry it shows as `STALE`; after GHOSTED_AFTER days as `GHOSTED`
- And when I add their reply (from them), the counters restart and it shows "to reply" after REPLY_DUE days

## Business Logic (locked 2026-12-12)
The tracker decides whose turn it is in every recruitment and when to treat it as stalled (`STALE`) or
abandoned (`GHOSTED`), from the last timeline entry and the passage of time.
- Input: the recruitment's timeline entries (type, date, direction) and the current time (`Clock`).
- Output: stage, outcome (in progress / green / red / light red), whose turn, warnings ("to reply", `STALE`).
- Derived at read time - no scheduler; a new entry changes the result immediately (also revives `GHOSTED`).
- Invariant: at most one open recruitment per company. Opening a new recruitment while the previous one is
  `GHOSTED` automatically adds a closing entry to the previous one; while it is still active (not `GHOSTED`)
  the new one is rejected (409) - close it first. "Open" = not closed by an entry,
  so the database can enforce it with a partial unique index (company, open recruitment).

## Non-Functional Requirements
- Data is personal and must survive a server failure: a simple scheduled `pg_dump` of the database to a
  location outside the cluster before v1 is used for real (full CNPG backup to MinIO stays in week 4).
- Used only by me in the home LAN; no performance targets beyond "feels instant" for < 100 companies.
- Concurrent requests must not break the one-open-recruitment invariant (enforced in the database).

## Constraints & Preserved Behavior
- Module name: `tracker` (package `dev.jobhunt.tracker`); same hexagonal layout as `profile` (ADR-001).
- No dependency on `profile`, `offers`, `alerts`; `ArchitectureSpec` rules apply automatically (package pattern).
- Exception to `CLAUDE.md` "lists are paginated": tracker lists are small by nature (< 100 rows) - no pagination;
  to be stated explicitly in the ADR and the issue.
- Time only from the injected `Clock` (derivation of `STALE` / `GHOSTED` is tested by moving the clock).
- Errors as `ProblemDetail`: new recruitment while the previous one is active (not `GHOSTED`) -> 409; invalid
  input -> 400; not found / archived -> 404.
- Existing behaviour of the app must not change.

## Non-Goals (v1)
- No email (Gmail sync, sending) and no attachments - v2 / v3.
- No parsing of job ads - the link is a plain URL, content typed by hand (portal adapters are kata 5).
- No full-text search and no offer model - only filters by stage / outcome (offers + search: kata 2, kata 10).
- No UI (separate agent task right after v1), no multiple users (Keycloak, week 9), no LinkedIn integration.

## Quality cross-check (2026-12-12)
| Item | Status |
|---|---|
| Access control | present - single user, `CurrentUser` port |
| Business logic (one-line rule) | present - whose turn / `STALE` / `GHOSTED` |
| Timeline cost | present - one agent task + fixes, this weekend |
| Non-goals | present - 4 |
| Constraints & preserved behaviour | present - no other module touched, pagination exception |

## Open Questions
- LinkedIn integration: possible only through an official channel - to check before v3.
