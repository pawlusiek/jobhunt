# JobHunt - roadmap

Task-driven plan **with no calendar dates**. Work happens task by task, whenever there is time; nothing is
scheduled in any calendar. Each task carries an **estimate in working days** (`1 d` = one focused slot = one task /
one PR, a few hours). Blocks are done in order; anything done earlier is simply ticked off.

**Status on demand:** ask the agent "status" and it reports the current block, what is ticked, what is left in the
block and in total (days), and what is blocked or at risk. Keep "Current status" below up to date at the end of
every session - it is the source of truth for that answer.

Roles: **architect** (me) - ADRs, module boundaries, domain model, review, standards; hard parts by hand
(domain model + ports, JPQL without N+1, indexes + EXPLAIN, keyset pagination, transactions / isolation /
optimistic locking, idempotency keys, Kafka consumers: at-least-once + DLQ, CompletableFuture / virtual threads,
Spock specs). **Agents** - frontend (whole), CRUD, MCP tools, portal adapters, migrations, Dockerfile, Helm, CI, tests, docs.

Rule: a mistake an agent makes twice becomes a rule in `CLAUDE.md`, an ArchUnit rule or a skill.

## Decision (20.12.2026, revised 22.12.2026): agent-built frontend + MCP server as an addition
JobHunt has two ways in: a **web frontend** (required) and an **MCP server** (addition) so I can also use the app
from my own Claude. Consequences:
- **Frontend is built entirely by agents.** I am a backend engineer and only review the API contract it relies on.
  It is deliberately ultra simple: lists, forms, filters, no design work. The framework is chosen in an ADR
  (block 4). Candidates: server-side Thymeleaf + htmx inside the monolith (as in ADR-002: one deployable, no Node
  build, no CORS, no second image) or a separate SPA (Angular or another framework: own image, CORS, own pipeline).
  Default candidate: Thymeleaf + htmx, unless there is a reason for an SPA.
- A feature is done when it has its REST endpoint (+ Postman) **and** a minimal UI page (agent task). An MCP tool
  for it is a nice-to-have of the same feature, also an agent task.
- MCP is just another inbound adapter calling `port/in` (like `adapter/in/web`). Where it lives (per module
  `adapter/in/mcp` vs. one module) and the `ArchitectureSpec` rule for it is an architect decision and goes into
  an ADR (block 4) - agents do not change `ArchitectureSpec`.
- Open questions for the interface ADR: frontend framework (above); MCP transport (streamable HTTP vs. stdio
  bridge); how Claude reaches `jobhunt.home` (no ports are open to the internet - LAN bridge vs. Cloudflare Tunnel
  from the backlog); a static token as interim auth until Keycloak (block 17), because tools that write must not be
  open on the LAN.
- `CLAUDE.md` still says "there is no frontend yet; the Postman collection is how the API is tried by hand" - true
  until the first UI page lands; to be updated by the architect after the ADR (proposal, not done by an agent).
- Blocks 16-17 harden what exists: MCP authorization, limits, call logging, prompt-injection tests; Keycloak login
  covers the frontend too.

## Scaling experiments (from block 8 on)
JobHunt is written first (blocks 1-7: coding practice), then scaled step by step to practice system design on a
real system. Every new building block (Redis, Kafka/Redpanda, a new service, read replicas, HPA, rate limiting)
enters through the same loop - **no component without a measurement before and after**:

1. **Load** - k6 scenario in `load-tests/` (e.g. 200 virtual users searching offers), run from the laptop.
2. **Measure** - Grafana: p95 latency, error rate, throughput, CPU / memory per pod, DB connections and query time.
3. **Find the bottleneck** - name it with numbers ("DB at 100% CPU at 120 rps, p95 = 800 ms").
4. **Decide** - ADR with alternatives; the ADR has a *Measurements* section.
5. **Change and measure again** - same k6 scenario, numbers before/after in the ADR.

**Bottlenecks are simulated with Kubernetes resource limits.** The cluster is one 8-core machine, so the app
and its dependencies get deliberately small `requests`/`limits` (e.g. app pod 0.5 CPU / 512 Mi, PostgreSQL
1 CPU / 1 Gi). Saturation then shows up at realistic load, and the effect of every change is clearly visible.
Limits are part of the experiment and documented in the ADR (what was limited, to what, and why).

---

## Current status (update at the end of every session)

*Last update: 22.12.2026 (evening). Plan re-baselined: no calendar dates, estimates only (~92 working days in 18 blocks). Current block: **1**.*

**Done (Sprint 0, 11.12):**
- [x] Skeleton: Spring Boot 4.2, Java 25, modular monolith (`profile`, `offers`, `alerts`), hexagonal modules
- [x] Reference slice `profile`: register / get candidate (REST -> use case -> JPA -> Flyway), ProblemDetail errors
- [x] Tests in Spock 2.5 (Groovy 5): domain specs, `ArchitectureSpec` (7 ArchUnit rules), `CandidateApiIT` (Testcontainers)
- [x] `CLAUDE.md`, subagents (`backend`, `tester`, `reviewer`), issue/PR templates, CI workflow
- [x] ADR-000 (lab), ADR-001 (modular monolith + hexagonal), ADR-002 (stack), ADR-006 (tracker module)
- [x] App starts locally, `POST /api/v1/candidates` returns 201
- [x] `mvn verify` green locally: 38 specs (ArchitectureSpec, CandidateSpec, EmailSpec, CandidateApiIT on Testcontainers)
- [x] Problem details for all API errors (#2, PR #8) - deployed as sha-6d97927, verified with Postman on the cluster

**Platform done (ahead of the original plan):**
- [x] Maven Wrapper 3.10.3 generated (runs on JDK 25)
- [x] Public repo github.com/pawlusiek/jobhunt, CI green on GitHub Actions (first run 59 s)
- [x] Claude GitHub App + workflows (`@claude` in issues/PRs, automatic PR review) - PR #1 merged
- [x] Home server prepared: Ubuntu 24.04, 8 cores / 15 GB RAM, SSH with key (`ssh jobhunt`) - see `docs/infra/home-server-setup.md`
- [x] k3s v1.37 on the home server, `kubectl` from the laptop (context `jobhunt`); Helm on the laptop
- [x] Platform as code: public repo github.com/pawlusiek/homelab, Argo CD 3.6.6 self-managed (app of apps)
- [x] `homelab`: Ingress + `*.jobhunt.home` (hosts file), monitoring (Prometheus + Grafana), CloudNativePG operator
- [x] JobHunt deployed by Argo CD: image from CI in GHCR, Helm chart `deploy/chart`, PostgreSQL via CloudNativePG, `http://jobhunt.home`

**In flight (open on GitHub):**
- Katas 1 and 2 are written by hand from scratch, A to Z (decision 22.12.2026). Agent scaffolding PRs #9 and #10 were
  closed without merging (their branches `claude/issue-3-*` / `claude/issue-4-*` remain for reference).
- Kata 2 (`offers` domain, issue #4): branch `feat/4-offers-domain` created from main, work in progress by the architect
- Kata 1 (`PATCH` + optimistic locking, issue #3): not started, branch to be created from main
- Issues without a PR yet: #5 candidate skills + list (kata N+1), #6 keyset pagination (kata keyset + EXPLAIN),
  #7 tracker v1 (ADR-006)

**Next (planned in blocks 1-2 below):**
- [x] `./mvnw verify` green with the wrapper on JDK 25 (22.12.2026; needs Docker running for the Testcontainers ITs)
- [ ] Follow-ups from PR #8 review: (1) `shared` ArchUnit rule lists modules by hand - derive it, and decide how
      modules may use `shared` (today the slices rule forbids module -> shared); (2) domain validation errors in
      `profile` use the generic `invalid-parameter` type - give them their own type
- [ ] Postman (agent task): requests in `Errors` independent of run order (duplicate-email request creates its own
      candidate in a pre-request script) + assert the `type` of every problem (convention from PR #8)
- [ ] App: `server.shutdown: graceful` - old pods end as `Error` (exit 143) on every rollout
- [ ] CI: bump `actions/checkout` and `actions/setup-java` to v5 (Node 20 deprecation warnings)
- [ ] CI: `paths-ignore` for `docs/**` and `*.md` (docs-only commits build and push an image)
- [ ] `homelab`: cert-manager, Sealed Secrets; automatic image tag bump
- [ ] Feature workflow: first full run by hand on module `tracker`, working name `companies` (ADR-006), then skill `feature-flow` for the architect's steps - see `docs/workflow/feature-workflow.md`

**Known issues:**
- Spock/Groovy + ArchUnit: build `DescribedPredicate` explicitly (Groovy picks `java.util.function.Predicate.and` and ArchUnit rejects it).
- `./mvnw verify` needs Docker running (Testcontainers ITs); without it the build fails in surefire/failsafe with confusing errors such as "TestEngine with ID 'spock' failed to discover tests". The `.m2` corruption suspected earlier was not confirmed: `verify` is green on the normal cache.
- PowerShell: quote `-D` params with dots (`"-Dmaven=3.10.3"`), otherwise PowerShell splits them.
- PowerShell 7 + `curl.exe`: use single quotes for JSON (`-d '{"a":1}'`), or `Invoke-WebRequest`.

---

## Plan

Legend: `N d` = estimate in working days (one day = one slot = one task / PR). **[hand]** **[hand]** = architect writes it (kata / owned area), **[agent]** = agent issue + PR + review,
**[ops]** = platform work in `homelab` / cluster. System design topics are optional reading per block.

### Estimates at a glance

| Block | Topic | Days |
|---|---|---|
| 1 | Finish the setup, katas 1 and 2 | 5 |
| 2 | Profile: skills + CV | 5 |
| 3 | Offer import | 5 |
| 4 | Search | 7 |
| 5 | Alerts | 6 |
| 6 | Tracker v1 + first full feature workflow | 6 |
| 7 | Platform leftovers + second portal | 5 |
| 8 | Measurement baseline | 5 |
| 9 | First service: importer + Kafka (part 1) | 5 |
| 10 | First service: importer + Kafka (part 2) | 5 |
| 11 | Cache + horizontal scaling | 5 |
| 12 | Notifications + resilience + observability | 5 |
| 13 | Portfolio v1 | 4 |
| 14 | AI: CV <-> offer matching (part 1) | 5 |
| 15 | AI: evaluation + ADR-004 | 5 |
| 16 | MCP hardening | 5 |
| 17 | Keycloak | 5 |
| 18 | Wrap-up | 4 |
| | **Total** | **92** |

Sequence of the blocks is fixed; the pace is not.

### Block 1 - Finish the setup, katas 1 and 2 (~5 d)
- [ ] `2 d` **[hand]** kata 1, from scratch: `PATCH /candidates/{id}` end to end (#3) + optimistic locking
      (version, `If-Match` / `ETag`, 409), own Spock specs, Postman; branch `feat/3-candidate-optimistic-locking`
- [ ] `2 d` **[hand]** kata 2, from scratch: `offers` domain (#4): `JobOffer`, `SourceId`, `Skill`, `SalaryRange`,
      invariants, own domain specs, then the schema `V2__create_offer.sql`; branch `feat/4-offers-domain`
- [ ] `1 d` **[agent]** housekeeping PRs: Postman `Errors` independent of order, `server.shutdown: graceful`,
      CI v5 bump + `paths-ignore`; follow-ups from PR #8 (derived `shared` rule, own problem type); retro

**Checklist:** ☐ verify green with wrapper ☐ both katas merged ☐ PR #8 follow-ups closed ☐ CI quiet on docs commits

System design: core concepts (networking, API design, data modeling, indexing, caching, sharding, consistency).

### Block 2 - Profile: skills + CV (~5 d)
- [ ] `1 d` **[hand]** kata 3 (#5): candidate skills model + list endpoint; JPQL without N+1 (fetch join / DTO projection)
- [ ] `1 d` **[hand]** N+1 spec (query counter), data-driven specs for skill rules
- [ ] `1 d` **[agent]** skills CRUD endpoints + Postman + IT; review
- [ ] `1 d` **[ops]** MinIO (S3) in `homelab` + in compose; **[agent]** CV upload port (presigned URL)
- [ ] `1 d` **[agent]** CV upload endpoint + IT + Postman; retro

**Checklist:** ☐ skills + CV upload work locally and on the cluster ☐ N+1 spec green

System design: Bitly, Rate Limiter, Distributed Cache.

### Block 3 - Offer import (~5 d)
- [ ] `1 d` choose the first portal (check terms / public API: JustJoin.IT or NoFluffJobs); short note in `docs/`
- [ ] `1 d` **[agent]** port `OfferSource` + adapter for the portal + WireMock contract tests
- [ ] `1 d` **[hand]** import use case: idempotent upsert (unique constraint on source + external id)
- [ ] `1 d` **[agent]** import scheduler (`@Scheduled`, then ShedLock); Flyway migration for offers
- [ ] `1 d` **[agent]** offers list endpoint + Postman; review; retro

**Checklist:** ☐ offers from the portal land in the DB on schedule ☐ re-running the import creates no duplicates

System design: Dropbox, Job Scheduler, Web Crawler, Notification System.

### Block 4 - Search (~7 d)
- [ ] `1 d` **[hand]** search design: `tsvector` column + migration, filters (technology, city, salary range)
- [ ] `1 d` **[hand]** search query + GIN and composite indexes
- [ ] `1 d` **[hand]** EXPLAIN ANALYZE before/after in `docs/perf/` (target: search < 50 ms)
- [ ] `1 d` **[hand]** keyset pagination (#6) for offers (and candidates)
- [ ] `1 d` **[hand]** ADR: interfaces (frontend framework; MCP placement, transport, auth - see Decision above)
- [ ] `1 d` **[agent]** frontend skeleton + offers page (list, search filters, next page)
- [ ] `1 d` **[agent]** MCP server skeleton (Spring AI MCP) with the first read tool `search_offers`; connect it to my Claude; retro

**Checklist:** ☐ search with filters ☐ EXPLAIN notes in `docs/perf/` ☐ keyset pagination ☐ Claude calls `search_offers`

System design: Price Tracking, News Aggregator, FB Post Search, Ticketmaster.

### Block 5 - Alerts (~6 d)
- [ ] `1 d` **[hand]** `alerts` domain: saved search + ports
- [ ] `1 d` **[agent]** alerts persistence + REST + Postman + MCP tools `create_alert`, `list_alerts`
- [ ] `1 d` **[ops]** Mailpit in `homelab`; **[agent]** email sender adapter
- [ ] `1 d` **[agent]** alert job: new offers matching a saved search -> email
- [ ] `1 d` **[agent]** frontend pages for profile and alerts; MCP tools for profile (`get_profile`, `update_profile`, skills)
- [ ] `1 d` MVP check (milestone below) + retro

### 🏁 Milestone: MVP on k3s
☐ profile + CV upload ☐ import from 1 portal on schedule ☐ search with filters + keyset pagination
☐ email alerts ☐ app deployed by Argo CD at jobhunt.home ☐ CI green, ArchUnit guards the hexagon
☐ ADRs in docs/adr ☐ minimal frontend pages for offers, profile and alerts ☐ MCP tools for them work from my Claude ☐ I use the app for my own job search
Missing something? Move it on, at the cost of the second portal, not CI / Argo CD.

System design: Online Auction, Flash Sale, Payment System, Metrics Monitoring.

### Block 6 - Tracker v1 + first full feature workflow (~6 d)
Module `tracker` (ADR-006), run by hand once, then turned into the skill `feature-flow`
(see `docs/workflow/feature-workflow.md`).
- [ ] `1 d` **[hand]** `tracker` domain per ADR-006 (#7), ports
- [ ] `1 d` **[agent]** persistence adapter + migration
- [ ] `1 d` **[agent]** REST + Postman + MCP tools (`add_application`, `update_application_status`, `list_applications`)
- [ ] `1 d` **[agent]** frontend pages for the tracker (company view, timeline, "whose turn" lists)
- [ ] `1 d` review, missing specs (**tester** agent), fix findings
- [ ] `1 d` write the `feature-flow` skill from what hurt; retro

**Checklist:** ☐ tracker v1 merged ☐ skill `feature-flow` exists

### Block 7 - Platform leftovers + second portal (~5 d)
- [ ] `1 d` **[ops]** cert-manager (TLS)
- [ ] `1 d` **[ops]** Sealed Secrets - encrypted secrets in the repo
- [ ] `1 d` **[ops]** automatic image tag bump (merge -> new version on k3s with no manual steps)
- [ ] `1 d` **[agent]** second portal adapter + contract tests
- [ ] `1 d` **[hand]** offer deduplication (hash: company + title + city), optimistic locking on offers; retro

**Checklist:** ☐ merge -> new version on k3s with no manual steps ☐ 2 portals, 0 duplicates

### Block 8 - Measurement baseline (~5 d)
- [ ] `1 d` app metrics: Actuator + Micrometer, JobHunt Grafana dashboard (first version)
- [ ] `1 d` first k6 scenario in `load-tests/` (search, 200 virtual users)
- [ ] `1 d` resource limits on app + DB (see "Scaling experiments")
- [ ] `1 d` run, find the bottleneck, name it with numbers
- [ ] `1 d` **baseline numbers in `docs/perf/`**; CI: dependency scan, AI review of PRs as a required check; retro

System design: mock interview + review of blocks 1-7.

### Block 9 - First service: importer + Kafka (part 1) (~5 d)
- [ ] `1 d` **[hand]** ADR-003: extract the importer (strangler) - why this module, boundaries, ACL, own database
- [ ] `1 d` **[ops]** Kafka on k3s (Strimzi, 1 broker; with < 16 GB RAM -> Redpanda; decide from the baseline numbers)
- [ ] `1 d` **[agent]** new service from template + Helm chart + Argo CD app
- [ ] `1 d` **[hand]** transactional outbox in the importer
- [ ] `1 d` importer publishes `OfferImported`; monolith consumes; **[agent]** event contract tests

System design: Ad Click Aggregator, YouTube Top K.

### Block 10 - First service: importer + Kafka (part 2) (~5 d)
- [ ] `1 d` **[hand]** idempotent consumer (at-least-once)
- [ ] `1 d` **[hand]** retry + DLQ
- [ ] `1 d` **[hand]** ordering per key (partition = source)
- [ ] `1 d` **[hand]** parallel portal import - CompletableFuture / virtual threads
- [ ] `1 d` importer as a separate Deployment via Argo CD; retro

**Checklist:** ☐ importer as a separate Deployment ☐ outbox works ☐ poison message lands in DLQ

System design: FB News Feed, WhatsApp.

### Block 11 - Cache + horizontal scaling (~5 d)
- [ ] `1 d` **[agent]** Redis on k3s + search result cache
- [ ] `1 d` k6 before/after for the cache, ADR with a *Measurements* section
- [ ] `1 d` **[agent]** rate limiter for portal requests (Redis)
- [ ] `1 d` app `replicas` + HPA on CPU
- [ ] `1 d` measure where the next bottleneck moves (usually the DB); ADR; retro

System design: Instagram, FB Live Comments.

### Block 12 - Notifications + resilience + observability (~5 d)
- [ ] `1 d` **[agent]** service `notifications` (consumes events, sends alerts)
- [ ] `1 d` **[agent]** Resilience4j on portal adapters: timeout, retry with backoff, circuit breaker
- [ ] `1 d` **[ops]** Loki (logs)
- [ ] `1 d` OpenTelemetry tracing through Kafka
- [ ] `1 d` JobHunt Grafana dashboard v2 (metrics + logs + traces); retro

System design: Robinhood, Google Docs.

### Block 13 - Portfolio v1 (~4 d)
- [ ] `1 d` README (problem, architecture, how to run)
- [ ] `1 d` C4 (context + containers)
- [ ] `1 d` ADR list, section "how I work with a team of agents" (CLAUDE.md, ArchUnit, AI review, PR stats)
- [ ] `1 d` 3-minute project story (STAR); milestone check

### 🏁 Milestone: Portfolio v1
☐ monolith + 2 services (importer, notifications) on k3s via Argo CD ☐ Kafka + outbox + DLQ, Redis, Resilience4j
☐ Grafana dashboard + trace through Kafka ☐ README + C4 + ADRs ☐ agent process described ☐ project story
☐ everything above usable from the agent-built frontend and from Claude through MCP

### Block 14 - AI: CV <-> offer matching (part 1) (~5 d)
- [ ] `1 d` **[agent]** service `matching` skeleton, pgvector
- [ ] `1 d` embeddings of CVs and offers
- [ ] `1 d` offer ranking for a candidate
- [ ] `1 d` LLM: short "why it matches / what is missing", citing CV and offer fragments; **[agent]** MCP tool `match_my_cv`
- [ ] `1 d` start the golden dataset (30 CV-offer pairs rated by me); synthetic CVs only

System design: Online Chess, Yelp.

### Block 15 - AI: evaluation + ADR-004 (~5 d)
- [ ] `1 d` finish the golden dataset
- [ ] `1 d` metric (e.g. precision@5) + eval runner
- [ ] `1 d` regression test in CI
- [ ] `1 d` **[hand]** ADR-004 (model, cost, latency, privacy of CV data)
- [ ] `1 d` buffer / retro

**Checklist:** ☐ ranking works ☐ eval in CI ☐ ADR-004

System design: Tinder, Uber.

### Block 16 - MCP hardening (~5 d)
The server and the tools already exist (blocks 4-14); this block makes it safe and pleasant to use.
- [ ] `1 d` review all tools: names, descriptions, input schemas (what the model sees), read vs. write split
- [ ] `1 d` limits (rate, payload size), idempotency of write tools, call logging / audit
- [ ] `1 d` prompt-injection tests: offer text and CV text must not steer the tools (tests as specs)
- [ ] `1 d` MCP in the dev process: GitHub MCP, Postgres MCP (read-only), Grafana MCP for agents
- [ ] `1 d` buffer / retro

System design: Strava, Local Delivery.

### Block 17 - Keycloak (~5 d)
- [ ] `1 d` **[ops]** Keycloak on k3s
- [ ] `1 d` OAuth2 / OIDC login in the monolith (backend + frontend)
- [ ] `1 d` JWT validation in services, roles candidate / admin
- [ ] `1 d` replace the interim static token: MCP server authorizes with the same identity (OAuth)
- [ ] `1 d` buffer / retro

**Checklist:** ☐ login via Keycloak ☐ MCP authorized

System design: LeetCode, ChatGPT.

### Block 18 - Wrap-up (~4 d)
- [ ] `1 d` case study (`docs/case-study.md`): problem -> decisions (ADRs) -> trade-offs -> what I would change
      at 10x traffic (sharding, OpenSearch, multi-node)
- [ ] `1 d` demo: 5-minute recording (app + Argo CD + Grafana + MCP)
- [ ] `1 d` retro of the whole plan: agent team stats (PRs, % rejected, issue-to-merge time)
- [ ] `1 d` leftovers and cleanup

### 🏁 Milestone: JobHunt ready to show
☐ monolith + importer, notifications, matching services on k3s (Argo CD) ☐ AI matching with eval in CI,
MCP server, Keycloak ☐ case study + demo video + C4 + ADRs

---

## After the plan: playground backlog

After the plan JobHunt stays as a playground for deeper Kubernetes and agentic AI work. No dates; pick what is
useful at the moment. Each item ends with an ADR or a short note in `docs/` - the point is learning, not features.

### Product leftovers
- [ ] OpenSearch instead of Postgres full-text (compare relevance and latency, ADR)
- [ ] Interview slot booking with limited seats (concurrency, locking, Ticketmaster-style)
- [ ] Read replicas (CloudNativePG) + PgBouncer; capacity notes; sharding experiment on offers

### Public demo
- [ ] Small cloud VPS with k3s as a `demo` environment; Argo CD deploys the same repo to two clusters
      (home = dev, cloud = demo) - one GitOps pipeline, two environments
- [ ] Alternative: Cloudflare Tunnel from the home server (own domain, HTTPS, no open ports on the router)
- [ ] Demo hardening: login required, synthetic data only (no real CVs / personal data), rate limiting, WAF rules

### Kubernetes, deeper
- [ ] "Kubernetes the hard way" lab: 3 VMs on the server (1 control plane + 2 workers), cluster built with kubeadm
      (containerd, etcd, Cilium) - understand the building blocks, CKA-style troubleshooting
- [ ] Second node (`k3s agent` on an old laptop / Raspberry Pi): scheduling, node failure, pod disruption budgets
- [ ] cert-manager (TLS), External Secrets, NetworkPolicies (deny-by-default between namespaces)
- [ ] Policy as code: Kyverno (e.g. no `latest` images, resource limits required)
- [ ] Backups and restore drills: Velero, CloudNativePG backups to MinIO
- [ ] KEDA (scale consumers on Kafka lag), Vertical Pod Autoscaler
- [ ] Service mesh experiment (Linkerd): mTLS, retries, traffic splitting / canary with Argo Rollouts
- [ ] Write a small Kubernetes operator in Java (Java Operator SDK)
- [ ] Chaos testing (kill pods / node, Chaos Mesh) + runbooks

### Agentic AI, deeper
- [ ] Local LLM on the server (Ollama) behind the same port as the cloud model - compare cost / quality
- [ ] Multi-agent workflows: planner -> implementer -> tester -> reviewer, with hand-offs and human approval gates
- [ ] Agents in the cluster: Kubernetes Jobs that pick up `agent` issues, run in isolated namespaces, open PRs
- [ ] Self-healing CI: an agent that reads a failed CI run, proposes a fix PR, never merges by itself
- [ ] AI on-call: agent with read-only MCP access to Grafana / Loki / kubectl that writes an incident summary
- [ ] MCP gateway: one place for auth, rate limits and audit of all tool calls; tool permission scopes
- [ ] Agent evals: task suite + scoring for "issue -> mergeable PR" rate, cost and time per task
- [ ] Guardrails: prompt injection tests against our own agents and MCP tools; secrets never in agent context
