# JobHunt - roadmap

10-week plan, 14.12.2026 - 19.02.2027. Rhythm: Mon-Fri, lab block 12:30-16:30 (spec -> agent PR -> review),
daily 16:30 PR review + specs for tomorrow, Friday weekly retro. Weekends off.
Holidays without work: 24-25.12, 1.01, 6.01.

Roles: **architect** (me) - ADRs, module boundaries, domain model, review, standards; hard parts by hand
(domain model + ports, JPQL without N+1, indexes + EXPLAIN, keyset pagination, transactions / isolation /
optimistic locking, idempotency keys, Kafka consumers: at-least-once + DLQ, CompletableFuture / virtual threads,
Spock specs). **Agents** - frontend, CRUD, portal adapters, migrations, Dockerfile, Helm, CI, tests, docs.

Rule: a mistake an agent makes twice becomes a rule in `CLAUDE.md`, an ArchUnit rule or a skill.

---

## Current status (update at the end of every session)

**Done (Sprint 0, 11.12):**
- [x] Skeleton: Spring Boot 4.2, Java 25, modular monolith (`profile`, `offers`, `alerts`), hexagonal modules
- [x] Reference slice `profile`: register / get candidate (REST -> use case -> JPA -> Flyway), ProblemDetail errors
- [x] Tests in Spock 2.5 (Groovy 5): domain specs, `ArchitectureSpec` (7 ArchUnit rules), `CandidateApiIT` (Testcontainers)
- [x] `CLAUDE.md`, subagents (`backend`, `tester`, `reviewer`), issue/PR templates, CI workflow
- [x] ADR-000 (lab), ADR-001 (modular monolith + hexagonal), ADR-002 (stack)
- [x] App starts locally, `POST /api/v1/candidates` returns 201
- [x] `mvn verify` green locally: 37 specs (ArchitectureSpec, CandidateSpec, EmailSpec, CandidateApiIT on Testcontainers)

**Next:**
- [x] Maven Wrapper 3.10.3 generated (runs on JDK 25)
- [ ] `./mvnw verify` green with the wrapper (JAVA_HOME must point to JDK 25)
- [ ] Move `_setup/github` -> `.github`, `_setup/claude` -> `.claude`
- [ ] `git init`, first commit, public GitHub repo `jobhunt`, push, CI green
- [ ] `/install-github-app` in Claude Code (`@claude` in issues -> PR)
- [ ] First agent issues: (1) all API errors as ProblemDetail (malformed JSON, validation with field list, type mismatch) + IT; (2) edit profile endpoint (`PATCH /api/v1/candidates/{id}`)
- [ ] Home server: Linux + k3s + Helm (local kube contexts cleaned up first)

**Known issues:**
- Spock/Groovy + ArchUnit: build `DescribedPredicate` explicitly (Groovy picks `java.util.function.Predicate.and` and ArchUnit rejects it).
- Local `.m2` cache on Windows has a corrupted entry -> build with `-Dmaven.repo.local=C:\m2-test`; run `chkdsk`.
- PowerShell: quote `-D` params with dots (`"-Dmaven=3.10.3"`), otherwise PowerShell splits them.
- PowerShell 7 + `curl.exe`: use single quotes for JSON (`-d '{"a":1}'`), or `Invoke-WebRequest`.

---

## Week 0 - Start (Sat 12.12)
**Server:** Ubuntu Server LTS, static IP, SSH key; k3s (single node), kubectl + Helm on laptop, kubeconfig copied;
test: `kubectl get nodes` = Ready, `helm install postgres` (Bitnami) works. Note RAM / CPU / disk
(decides Kafka vs Redpanda, OpenSearch).
**Repo:** public `jobhunt`, skeleton, compose, ADR-000, CLAUDE.md. *(done 11.12)*

## Week 1 (14-18.12) - Agent team setup
- [x] ArchUnit hexagon rules break the build on violation *(Sprint 0)*
- [ ] CI: GitHub Actions build + tests on every PR
- [ ] Claude Code GitHub Action: `@claude` in issue -> PR; first 2-3 simple issues (health, Flyway, config)
- [x] Subagents in `.claude/agents`: backend, tester, reviewer *(Sprint 0)*
- [ ] By hand: domain model (Candidate, Profile, JobOffer, Source, Alert) + ports

**Checklist:** ☐ k3s Ready ☐ CI green ☐ agent PR merged ☐ ArchUnit breaks build on violation

System design topics: Core Concepts (networking, API design, data modeling, indexing, caching, sharding,
consistency), common patterns, key technologies.

## Week 2 (21-23.12) - MVP: profile + CV
- [ ] Module `profile`: candidate registration, profile (skills, experience, expectations)
- [ ] CV upload: MinIO (S3) on k3s / compose, presigned URL
- [ ] Agents: frontend (Thymeleaf / htmx), CRUD, Flyway migrations, Testcontainers ITs
- [ ] By hand: JPA mapping without N+1 (fetch join / DTO projections), data-driven specs

**Checklist:** ☐ profile + CV upload works locally ☐ N+1 spec (query counter) green

System design: Bitly, Rate Limiter, Distributed Cache.

## Week 3 (28-31.12) - MVP: offer import + search
- [ ] Module `offers`: port `OfferSource` + adapter for the first portal (check terms / public API first;
      JustJoin.IT or NoFluffJobs)
- [ ] Import scheduler (`@Scheduled`, then ShedLock)
- [ ] Search: Postgres full-text (tsvector), filters: technology, city, salary range
- [ ] By hand: indexes (GIN + composite) + EXPLAIN ANALYZE before/after, keyset pagination
- [ ] Agents: portal adapter, offer list UI, adapter contract tests (WireMock)

**Checklist:** ☐ offers from the portal in DB ☐ search < 50 ms (EXPLAIN in docs/) ☐ keyset pagination

System design: Dropbox, Job Scheduler, Web Crawler, Notification System.

## Week 4 (4-8.01) - MVP: alerts + Helm + deploy on k3s
- [ ] Module `alerts`: saved searches -> email about new offers (Mailpit on k3s as SMTP)
- [ ] Helm chart of the app (Deployment, Service, Ingress, ConfigMap, Secret, probes, resources)
- [ ] Postgres on k3s (Bitnami chart or CloudNativePG), backup to MinIO
- [ ] Manual `helm install` -> app at `jobhunt.home` (local DNS / hosts)
- [ ] Agents: Helm chart, Dockerfile (layers, non-root), run README

System design: Price Tracking, News Aggregator, FB Post Search, Ticketmaster.

### 🏁 Milestone: MVP on k3s (Fri 8.01)
☐ profile + CV upload ☐ import from 1 portal on schedule ☐ search with filters + keyset pagination
☐ email alerts ☐ `helm install` -> works at jobhunt.home ☐ CI green, ArchUnit guards the hexagon
☐ ADR-000..002+ in docs/adr ☐ I use the app for my own job search
Missing something? Move to week 5 at the cost of the second portal, not CI / Argo CD.

## Week 5 (11-15.01) - Pipelines + GitOps + second portal
- [ ] CI: build, tests (Testcontainers), dependency scan, image -> GHCR (tag = SHA)
- [ ] Argo CD on k3s: `deploy/` (Helm values), auto-sync -> merge = deploy; no ports open to the internet
      (Argo pulls from GitHub)
- [ ] Sealed Secrets - encrypted secrets in the repo
- [ ] Optional: self-hosted runner on the server for E2E on the cluster
- [ ] Second portal + offer deduplication (hash: company + title + city)
- [ ] By hand: idempotent import (unique constraint + upsert), optimistic locking
- [ ] AI review of PRs in Actions as a required check

**Checklist:** ☐ merge -> new version on k3s with no manual steps ☐ 2 portals, 0 duplicates

System design: Online Auction, Flash Sale, Payment System, Metrics Monitoring (+ mock interview).

## Week 6 (18-22.01) - First service: importer + Kafka
- [ ] ADR-003: extract the importer (strangler) - why this module, boundaries, ACL, own database
- [ ] Kafka on k3s (Strimzi operator, 1 broker; with < 16 GB RAM -> Redpanda)
- [ ] Importer publishes `OfferImported`; monolith consumes
- [ ] By hand: transactional outbox, idempotent consumer (at-least-once), retry + DLQ,
      ordering per key (partition = source)
- [ ] By hand: parallel portal import - CompletableFuture / virtual threads
- [ ] Agents: new service from template, Helm chart, event contract tests

**Checklist:** ☐ importer as a separate Deployment ☐ outbox works ☐ poison message lands in DLQ

System design: Ad Click Aggregator, YouTube Top K, FB News Feed, WhatsApp.

## Week 7 (25-29.01) - Cache + notifications + observability -> portfolio v1
- [ ] Redis: search result cache + rate limiter for portal requests
- [ ] Service `notifications` (consumes events, sends alerts)
- [ ] Resilience4j on portal adapters: timeout, retry with backoff, circuit breaker
- [ ] Observability: kube-prometheus-stack, Loki, OpenTelemetry (tracing through Kafka), Grafana dashboard
- [ ] Portfolio: README (problem, architecture, how to run), C4 (context + containers), ADR list,
      section "how I work with a team of agents"

System design: Instagram, FB Live Comments, Robinhood, Google Docs.

### 🏁 Milestone: Portfolio v1 (Fri 29.01)
☐ monolith + 2 services (importer, notifications) on k3s via Argo CD ☐ Kafka + outbox + DLQ, Redis, Resilience4j
☐ Grafana dashboard + trace through Kafka ☐ README + C4 + ADRs ☐ agent process described
(CLAUDE.md, ArchUnit, AI review, PR stats) ☐ 3-minute project story (STAR)

## Week 8 (1-5.02) - AI in the product: CV <-> offer matching
- [ ] Service `matching`: embeddings of CVs and offers (pgvector), offer ranking for a candidate
- [ ] LLM: short "why it matches / what is missing", citing CV and offer fragments
- [ ] Evaluation: golden dataset (30 CV-offer pairs rated by me), metric (e.g. precision@5), regression test in CI
- [ ] By hand: ADR-004 (model, cost, latency, privacy of CV data)

**Checklist:** ☐ ranking works ☐ eval in CI ☐ ADR-004

System design: Online Chess, Yelp, Tinder, Uber.

## Week 9 (8-12.02) - MCP + Keycloak
- [ ] JobHunt MCP server (Spring AI MCP): tools `search_offers`, `match_my_cv`, `create_alert`
- [ ] MCP tool security: read-only where possible, authorization, limits, call logging
- [ ] MCP in the dev process: GitHub MCP, Postgres MCP (read-only), Grafana MCP for agents
- [ ] Keycloak: OAuth2 / OIDC, JWT in services, roles candidate / admin

**Checklist:** ☐ Claude Desktop talks to JobHunt via MCP ☐ login via Keycloak

System design: Strava, Local Delivery, LeetCode, ChatGPT.

## Week 10 (15-19.02) - Wrap-up: case study + buffer
- [ ] Buffer for leftovers from weeks 5-9
- [ ] Case study (`docs/case-study.md`): problem -> decisions (ADRs) -> trade-offs -> what I would change
      at 10x traffic (sharding, OpenSearch, multi-node)
- [ ] Demo: 5-minute recording (app + Argo CD + Grafana + MCP)
- [ ] Retro of the whole plan: agent team stats (PRs, % rejected, issue-to-merge time)

### 🏁 Milestone: JobHunt ready to show (Fri 19.02)
☐ monolith + importer, notifications, matching services on k3s (Argo CD) ☐ AI matching with eval in CI,
MCP server, Keycloak ☐ case study + demo video + C4 + ADRs

**Later / optional:** OpenSearch, interview slot booking with limited seats (concurrency, locking),
k6 load tests, sharding.
