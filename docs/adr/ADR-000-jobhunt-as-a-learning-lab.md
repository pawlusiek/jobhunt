# ADR-000: JobHunt as a learning lab

- Status: Accepted
- Date: 2026-12-11

## Context
I want hands-on practice in software architecture: system design problems (Hello Interview), legacy
modernization (monolith -> services), cloud-native delivery (Kubernetes, GitOps) and AI-native development,
where I act as architect and tech lead of a team of AI agents. Reading alone does not build that skill;
a real product with real trade-offs does.

## Decision
Build **JobHunt**, a simplified job-search platform (candidate profile + CV, offers imported from job portals,
search, alerts, AI matching of CV to offers), in phases:

1. **Modular monolith** (one app + PostgreSQL) - MVP.
2. **Delivery**: Helm chart, home k3s cluster, CI on GitHub Actions, GitOps with Argo CD.
3. **First services** via strangler pattern: offer importer, notifications; Kafka + transactional outbox.
4. **AI in the product**: CV <-> offer matching (pgvector) with evaluation in CI, own MCP server.

Code is written mostly by AI agents working from issues/specs; I own architecture, the domain model, review
and selected hard parts (transactions, indexing, messaging semantics, concurrency).
Everything runs locally (home network), nothing is exposed to the internet.

## Consequences
- The product maps onto many Hello Interview problems (Job Scheduler, Web Crawler, Rate Limiter, News
  Aggregator, Notification System, Price Tracking, Dropbox, Distributed Cache, Post Search, Metrics Monitoring).
- Some decisions are made "for learning" (e.g. splitting services earlier than a real product would);
  each such decision is recorded in an ADR together with when it would *not* be justified.
- Agent guardrails (CLAUDE.md, ArchUnit, CI, review) are part of the deliverable, not overhead.
