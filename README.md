# JobHunt

A simplified job-search platform - and a learning lab in software architecture.

JobHunt starts as a **modular monolith** and evolves step by step into services running on a home
**Kubernetes (k3s)** cluster, delivered with **GitOps**. It is developed **AI-native**: most code is written
by AI agents working from specs, while I act as the architect and tech lead - owning the architecture,
the domain model, the guardrails and the review.

## Features (planned)
- Candidate profile and CV upload
- Offers imported from job portals, deduplicated, searchable
- Saved searches and alerts about new offers
- AI matching of CV to offers, with evaluation in CI; own MCP server

## Architecture
- Modular monolith: `profile`, `offers`, `alerts` - independent modules
- Hexagonal modules: `domain` (plain Java) <- `application` (use cases, ports) <- `adapter`
- Architecture rules are executable: [`ArchitectureSpec`](src/test/groovy/dev/jobhunt/architecture/ArchitectureSpec.groovy)
- Decisions: [`docs/adr`](docs/adr) · Home server: [`docs/infra/home-server-setup.md`](docs/infra/home-server-setup.md)

## How the agent team works
1. Architect writes a spec (issue from the *Agent task* template) or an ADR.
2. An agent (Claude Code) implements it in a PR, following [`CLAUDE.md`](CLAUDE.md).
3. CI runs unit, integration (Testcontainers) and architecture tests; AI review + human review.
4. A mistake repeated twice becomes a rule: in `CLAUDE.md`, an ArchUnit test or an agent definition
   in [`.claude/agents`](.claude/agents).

## Run locally
Requirements: JDK 25, Docker. Maven comes with the wrapper (`./mvnw`, Windows: `mvnw.cmd`).

```bash
./mvnw spring-boot:run         # starts PostgreSQL from compose.yaml automatically
./mvnw verify                 # Spock unit + integration + architecture specs
```

```bash
curl -i -X POST localhost:8080/api/v1/candidates \
  -H 'Content-Type: application/json' \
  -d '{"email":"jan@example.com","fullName":"Jan Kowalski","headline":"Senior Java Developer"}'
```

## Roadmap
Full week-by-week plan with checklists and current status: [`docs/ROADMAP.md`](docs/ROADMAP.md)

| Milestone | Scope |
|---|---|
| MVP (Jan 8) | profile + CV, import from one portal, search, alerts, Helm deploy on k3s |
| Delivery | GitHub Actions CI, Argo CD (GitOps), Sealed Secrets |
| Services (Jan 29) | offer importer + notifications as services, Kafka + outbox, Redis, observability |
| AI (Feb 19) | CV <-> offer matching (pgvector) with evaluation, MCP server, Keycloak |
