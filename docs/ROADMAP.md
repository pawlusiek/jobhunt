# JobHunt - roadmap

Task-driven plan, **start Mon 4.01.2027**, 18 working weeks, first big milestone (MVP) 5.02, "portfolio v1" 2.04,
"ready to show" 7.05. Dates are **optimistic targets, not commitments**: work is done task by task whenever there
is time. Anything done earlier is simply ticked off; anything missed slides to the next free slot (never compress
the plan to catch up - the order matters more than the dates). Holidays without work: 6.01, 29.03 (Easter Monday),
3.05.

How a day works: every day below is **one slot = one task / one PR** (spec -> agent PR -> review, or a hand-written
kata). Days without a slot are buffer. There is no fixed daily rhythm; a slot can be done at any hour. After each
slot update "Current status".

Roles: **architect** (me) - ADRs, module boundaries, domain model, review, standards; hard parts by hand
(domain model + ports, JPQL without N+1, indexes + EXPLAIN, keyset pagination, transactions / isolation /
optimistic locking, idempotency keys, Kafka consumers: at-least-once + DLQ, CompletableFuture / virtual threads,
Spock specs). **Agents** - CRUD, MCP tools, portal adapters, migrations, Dockerfile, Helm, CI, tests, docs.

Rule: a mistake an agent makes twice becomes a rule in `CLAUDE.md`, an ArchUnit rule or a skill.

## Decision (20.12.2026): MCP server instead of a frontend
JobHunt has **no web UI**. The interface is an **MCP server** that exposes the use cases as tools (search offers,
manage profile, create alerts, tracker entries, later CV matching); I use the app through my own Claude.
Consequences:
- MCP is the primary inbound adapter, so it arrives early (week 4) and **grows with every feature**: a feature is done
  when it has its REST endpoint (+ Postman) **and** its MCP tool. Tools that create or change data are in scope
  from the start, not only read-only ones.
- Hexagonal fit: the MCP server is just another inbound adapter calling `port/in` (like `adapter/in/web`). Where it
  lives (per module `adapter/in/mcp` vs. one module) and the `ArchitectureSpec` rule for it is an architect decision
  and goes into an ADR (week 4) - agents do not change `ArchitectureSpec`.
- Open questions for that ADR: transport (streamable HTTP vs. stdio bridge), how Claude reaches `jobhunt.home` (no
  ports are open to the internet - LAN bridge vs. Cloudflare Tunnel from the backlog), and a static token as interim
  auth until Keycloak (week 17), because tools that write must not be open on the LAN.
- `CLAUDE.md` still says "there is no frontend yet; the Postman collection is how the API is tried by hand" - to be
  updated by the architect after the ADR (proposal, not done by an agent).
- Weeks 16-17 change from "build MCP" to "harden MCP": authorization, limits, call logging, prompt-injection tests.

## Scaling experiments (from week 8 on)
JobHunt is written first (weeks 1-7: coding practice), then scaled step by step to practice system design on a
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

*Last update: 20.12.2026. Plan restarted: day-by-day schedule below begins 4.01.2027.*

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
- PR #9 `PATCH /candidates/{id}` - kata 1 scaffolding (optimistic locking), issue #3
- PR #10 `offers` domain model skeleton - kata 2 scaffolding, issue #4
- Issues without a PR yet: #5 candidate skills + list (kata N+1), #6 keyset pagination (kata keyset + EXPLAIN),
  #7 tracker v1 (ADR-006)

**Next (scheduled in week 1-2 below):**
- [ ] `./mvnw verify` green with the wrapper (JAVA_HOME must point to JDK 25 - set it permanently in Windows)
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
- Local `.m2` cache on Windows has a corrupted entry -> build with `-Dmaven.repo.local=C:\m2-test`; run `chkdsk`.
- PowerShell: quote `-D` params with dots (`"-Dmaven=3.10.3"`), otherwise PowerShell splits them.
- PowerShell 7 + `curl.exe`: use single quotes for JSON (`-d '{"a":1}'`), or `Invoke-WebRequest`.

---

## Schedule

Legend: **[hand]** = architect writes it (kata / owned area), **[agent]** = agent issue + PR + review,
**[ops]** = platform work in `homelab` / cluster. System design study topics are optional reading per week.

### Week 1 (Mon 4.01 - Fri 8.01) - Finish the setup, katas 1 and 2
- [ ] Mon 4.01 - `./mvnw verify` green with JDK 25 wrapper; review PR #9 and #10, list all `TODO(architect)` places
- [ ] Tue 5.01 - **[hand]** kata 1: optimistic locking in `PATCH /candidates/{id}` (#3): version column, 409,
      un-pend the specs, merge PR #9
- [ ] Wed 6.01 - holiday
- [ ] Thu 7.01 - **[hand]** kata 2: `offers` domain (#4): `JobOffer`, `Source`, invariants, domain specs,
      merge PR #10
- [ ] Fri 8.01 - **[agent]** housekeeping PRs: Postman `Errors` independent of order, `server.shutdown: graceful`,
      CI v5 bump + `paths-ignore`; follow-ups from PR #8 (derived `shared` rule, own problem type); weekly retro

**Checklist:** ☐ verify green with wrapper ☐ both katas merged ☐ PR #8 follow-ups closed ☐ CI quiet on docs commits

System design: core concepts (networking, API design, data modeling, indexing, caching, sharding, consistency).

### Week 2 (11-15.01) - Profile: skills + CV
- [ ] Mon 11.01 - **[hand]** kata 3 (#5): candidate skills model + list endpoint; JPQL without N+1 (fetch join / DTO projection)
- [ ] Tue 12.01 - **[hand]** N+1 spec (query counter), data-driven specs for skill rules
- [ ] Wed 13.01 - **[agent]** skills CRUD endpoints + Postman + IT; review
- [ ] Thu 14.01 - **[ops]** MinIO (S3) in `homelab` + in compose; **[agent]** CV upload port (presigned URL)
- [ ] Fri 15.01 - **[agent]** CV upload endpoint + IT + Postman; retro

**Checklist:** ☐ skills + CV upload work locally and on the cluster ☐ N+1 spec green

System design: Bitly, Rate Limiter, Distributed Cache.

### Week 3 (18-22.01) - Offer import
- [ ] Mon 18.01 - choose the first portal (check terms / public API: JustJoin.IT or NoFluffJobs); short note in `docs/`
- [ ] Tue 19.01 - **[agent]** port `OfferSource` + adapter for the portal + WireMock contract tests
- [ ] Wed 20.01 - **[hand]** import use case: idempotent upsert (unique constraint on source + external id)
- [ ] Thu 21.01 - **[agent]** import scheduler (`@Scheduled`, then ShedLock); Flyway migration for offers
- [ ] Fri 22.01 - **[agent]** offers list endpoint + Postman; review; retro

**Checklist:** ☐ offers from the portal land in the DB on schedule ☐ re-running the import creates no duplicates

System design: Dropbox, Job Scheduler, Web Crawler, Notification System.

### Week 4 (25-29.01) - Search
- [ ] Mon 25.01 - **[hand]** search design: `tsvector` column + migration, filters (technology, city, salary range)
- [ ] Tue 26.01 - **[hand]** search query + GIN and composite indexes
- [ ] Wed 27.01 - **[hand]** EXPLAIN ANALYZE before/after in `docs/perf/` (target: search < 50 ms)
- [ ] Thu 28.01 - **[hand]** keyset pagination (#6) for offers (and candidates)
- [ ] Fri 29.01 - **[hand]** ADR: MCP instead of frontend (placement, transport, auth, see Decision above);
      **[agent]** MCP server skeleton (Spring AI MCP) with the first read tool `search_offers`; connect it to my Claude; retro

**Checklist:** ☐ search with filters ☐ EXPLAIN notes in `docs/perf/` ☐ keyset pagination ☐ Claude calls `search_offers`

System design: Price Tracking, News Aggregator, FB Post Search, Ticketmaster.

### Week 5 (1-5.02) - Alerts
- [ ] Mon 1.02 - **[hand]** `alerts` domain: saved search + ports
- [ ] Tue 2.02 - **[agent]** alerts persistence + REST + Postman + MCP tools `create_alert`, `list_alerts`
- [ ] Wed 3.02 - **[ops]** Mailpit in `homelab`; **[agent]** email sender adapter
- [ ] Thu 4.02 - **[agent]** alert job: new offers matching a saved search -> email
- [ ] Fri 5.02 - **[agent]** MCP tools for profile (`get_profile`, `update_profile`, skills); MVP check (milestone below) + retro

### 🏁 Milestone: MVP on k3s (Fri 5.02)
☐ profile + CV upload ☐ import from 1 portal on schedule ☐ search with filters + keyset pagination
☐ email alerts ☐ app deployed by Argo CD at jobhunt.home ☐ CI green, ArchUnit guards the hexagon
☐ ADRs in docs/adr ☐ MCP tools for offers, profile and alerts work from my Claude ☐ I use the app for my own job search through Claude
Missing something? Move it on, at the cost of the second portal, not CI / Argo CD.

System design: Online Auction, Flash Sale, Payment System, Metrics Monitoring.

### Week 6 (8-12.02) - Tracker v1 + first full feature workflow
Module `tracker` (ADR-006), run by hand once, then turned into the skill `feature-flow`
(see `docs/workflow/feature-workflow.md`).
- [ ] Mon 8.02 - **[hand]** `tracker` domain per ADR-006 (#7), ports
- [ ] Tue 9.02 - **[agent]** persistence adapter + migration
- [ ] Wed 10.02 - **[agent]** REST + Postman + MCP tools (`add_application`, `update_application_status`, `list_applications`)
- [ ] Thu 11.02 - review, missing specs (**tester** agent), fix findings
- [ ] Fri 12.02 - write the `feature-flow` skill from what hurt; retro

**Checklist:** ☐ tracker v1 merged ☐ skill `feature-flow` exists

### Week 7 (15-19.02) - Platform leftovers + second portal
- [ ] Mon 15.02 - **[ops]** cert-manager (TLS)
- [ ] Tue 16.02 - **[ops]** Sealed Secrets - encrypted secrets in the repo
- [ ] Wed 17.02 - **[ops]** automatic image tag bump (merge -> new version on k3s with no manual steps)
- [ ] Thu 18.02 - **[agent]** second portal adapter + contract tests
- [ ] Fri 19.02 - **[hand]** offer deduplication (hash: company + title + city), optimistic locking on offers; retro

**Checklist:** ☐ merge -> new version on k3s with no manual steps ☐ 2 portals, 0 duplicates

### Week 8 (22-26.02) - Measurement baseline
- [ ] Mon 22.02 - app metrics: Actuator + Micrometer, JobHunt Grafana dashboard (first version)
- [ ] Tue 23.02 - first k6 scenario in `load-tests/` (search, 200 virtual users)
- [ ] Wed 24.02 - resource limits on app + DB (see "Scaling experiments")
- [ ] Thu 25.02 - run, find the bottleneck, name it with numbers
- [ ] Fri 26.02 - **baseline numbers in `docs/perf/`**; CI: dependency scan, AI review of PRs as a required check; retro

System design: mock interview + review of weeks 1-7.

### Week 9 (1-5.03) - First service: importer + Kafka (part 1)
- [ ] Mon 1.03 - **[hand]** ADR-003: extract the importer (strangler) - why this module, boundaries, ACL, own database
- [ ] Tue 2.03 - **[ops]** Kafka on k3s (Strimzi, 1 broker; with < 16 GB RAM -> Redpanda; decide from the baseline numbers)
- [ ] Wed 3.03 - **[agent]** new service from template + Helm chart + Argo CD app
- [ ] Thu 4.03 - **[hand]** transactional outbox in the importer
- [ ] Fri 5.03 - importer publishes `OfferImported`; monolith consumes; **[agent]** event contract tests

System design: Ad Click Aggregator, YouTube Top K.

### Week 10 (8-12.03) - First service: importer + Kafka (part 2)
- [ ] Mon 8.03 - **[hand]** idempotent consumer (at-least-once)
- [ ] Tue 9.03 - **[hand]** retry + DLQ
- [ ] Wed 10.03 - **[hand]** ordering per key (partition = source)
- [ ] Thu 11.03 - **[hand]** parallel portal import - CompletableFuture / virtual threads
- [ ] Fri 12.03 - importer as a separate Deployment via Argo CD; retro

**Checklist:** ☐ importer as a separate Deployment ☐ outbox works ☐ poison message lands in DLQ

System design: FB News Feed, WhatsApp.

### Week 11 (15-19.03) - Cache + horizontal scaling
- [ ] Mon 15.03 - **[agent]** Redis on k3s + search result cache
- [ ] Tue 16.03 - k6 before/after for the cache, ADR with a *Measurements* section
- [ ] Wed 17.03 - **[agent]** rate limiter for portal requests (Redis)
- [ ] Thu 18.03 - app `replicas` + HPA on CPU
- [ ] Fri 19.03 - measure where the next bottleneck moves (usually the DB); ADR; retro

System design: Instagram, FB Live Comments.

### Week 12 (22-26.03) - Notifications + resilience + observability
- [ ] Mon 22.03 - **[agent]** service `notifications` (consumes events, sends alerts)
- [ ] Tue 23.03 - **[agent]** Resilience4j on portal adapters: timeout, retry with backoff, circuit breaker
- [ ] Wed 24.03 - **[ops]** Loki (logs)
- [ ] Thu 25.03 - OpenTelemetry tracing through Kafka
- [ ] Fri 26.03 - JobHunt Grafana dashboard v2 (metrics + logs + traces); retro

System design: Robinhood, Google Docs.

### Week 13 (Tue 30.03 - Fri 2.04; Mon 29.03 holiday) - Portfolio v1
- [ ] Tue 30.03 - README (problem, architecture, how to run)
- [ ] Wed 31.03 - C4 (context + containers)
- [ ] Thu 1.04 - ADR list, section "how I work with a team of agents" (CLAUDE.md, ArchUnit, AI review, PR stats)
- [ ] Fri 2.04 - 3-minute project story (STAR); milestone check

### 🏁 Milestone: Portfolio v1 (Fri 2.04)
☐ monolith + 2 services (importer, notifications) on k3s via Argo CD ☐ Kafka + outbox + DLQ, Redis, Resilience4j
☐ Grafana dashboard + trace through Kafka ☐ README + C4 + ADRs ☐ agent process described ☐ project story
☐ everything above usable from Claude through MCP (no frontend by design)

### Week 14 (5-9.04) - AI: CV <-> offer matching (part 1)
- [ ] Mon 5.04 - **[agent]** service `matching` skeleton, pgvector
- [ ] Tue 6.04 - embeddings of CVs and offers
- [ ] Wed 7.04 - offer ranking for a candidate
- [ ] Thu 8.04 - LLM: short "why it matches / what is missing", citing CV and offer fragments; **[agent]** MCP tool `match_my_cv`
- [ ] Fri 9.04 - start the golden dataset (30 CV-offer pairs rated by me); synthetic CVs only

System design: Online Chess, Yelp.

### Week 15 (12-16.04) - AI: evaluation + ADR-004
- [ ] Mon 12.04 - finish the golden dataset
- [ ] Tue 13.04 - metric (e.g. precision@5) + eval runner
- [ ] Wed 14.04 - regression test in CI
- [ ] Thu 15.04 - **[hand]** ADR-004 (model, cost, latency, privacy of CV data)
- [ ] Fri 16.04 - buffer / retro

**Checklist:** ☐ ranking works ☐ eval in CI ☐ ADR-004

System design: Tinder, Uber.

### Week 16 (19-23.04) - MCP hardening
The server and the tools already exist (weeks 4-14); this week makes it safe and pleasant to use.
- [ ] Mon 19.04 - review all tools: names, descriptions, input schemas (what the model sees), read vs. write split
- [ ] Tue 20.04 - limits (rate, payload size), idempotency of write tools, call logging / audit
- [ ] Wed 21.04 - prompt-injection tests: offer text and CV text must not steer the tools (tests as specs)
- [ ] Thu 22.04 - MCP in the dev process: GitHub MCP, Postgres MCP (read-only), Grafana MCP for agents
- [ ] Fri 23.04 - buffer / retro

System design: Strava, Local Delivery.

### Week 17 (26-30.04) - Keycloak
- [ ] Mon 26.04 - **[ops]** Keycloak on k3s
- [ ] Tue 27.04 - OAuth2 / OIDC login in the monolith
- [ ] Wed 28.04 - JWT validation in services, roles candidate / admin
- [ ] Thu 29.04 - replace the interim static token: MCP server authorizes with the same identity (OAuth)
- [ ] Fri 30.04 - buffer / retro

**Checklist:** ☐ login via Keycloak ☐ MCP authorized

System design: LeetCode, ChatGPT.

### Week 18 (Tue 4.05 - Fri 7.05; Mon 3.05 holiday) - Wrap-up
- [ ] Tue 4.05 - case study (`docs/case-study.md`): problem -> decisions (ADRs) -> trade-offs -> what I would change
      at 10x traffic (sharding, OpenSearch, multi-node)
- [ ] Wed 5.05 - demo: 5-minute recording (app + Argo CD + Grafana + MCP)
- [ ] Thu 6.05 - retro of the whole plan: agent team stats (PRs, % rejected, issue-to-merge time)
- [ ] Fri 7.05 - leftovers and cleanup

### 🏁 Milestone: JobHunt ready to show (Fri 7.05)
☐ monolith + importer, notifications, matching services on k3s (Argo CD) ☐ AI matching with eval in CI,
MCP server, Keycloak ☐ case study + demo video + C4 + ADRs

---

## After the plan: playground backlog

After 7.05 JobHunt stays as a playground for deeper Kubernetes and agentic AI work. No dates; pick what is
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
