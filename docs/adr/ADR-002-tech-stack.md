# ADR-002: Technology stack for the monolith phase

- Status: Accepted
- Date: 2026-12-11

## Decision
| Area | Choice | Why |
|---|---|---|
| Language | Java 25 (LTS) | current LTS, virtual threads, records, pattern matching |
| Framework | Spring Boot 4.2 | industry standard for Java backends in target job market |
| Build | Maven 3.10 via Maven Wrapper | familiar; wrapper pins the same Maven version for me, CI and agents |
| Database | PostgreSQL 17 | full-text search for MVP, later pgvector for AI matching |
| Migrations | Flyway | schema owned by migrations, Hibernate only validates |
| Tests | Spock 2.5 (Groovy 5), Testcontainers, ArchUnit | readable data-driven specs, real DB in tests, executable architecture |
| Local dev | Docker Compose (auto-started by Spring Boot) | one command to run |
| Frontend (MVP) | server-side Thymeleaf + htmx (to be added) | focus stays on backend |
| CI | GitHub Actions | runs `./mvnw verify` on every PR |

Deferred to later ADRs: Kafka vs Redpanda, Redis, OpenSearch vs Postgres FTS, Keycloak, observability stack,
Helm/Argo CD layout.

## Consequences
- Search starts on Postgres full-text; switching to a search engine is a deliberate later decision.
- Spring Boot 4 uses modular starters (`spring-boot-starter-webmvc`, `spring-boot-starter-flyway`, ...).
