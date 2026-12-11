---
name: Agent task
about: A spec an AI agent can implement in one PR
title: "[module] short imperative title"
labels: agent
---

## Context
Why this is needed, which ADR / milestone it belongs to.

## Scope
- Module: `profile` | `offers` | `alerts`
- Layers touched: domain / application / adapter-in / adapter-out / migration

## Acceptance criteria
- [ ] ...
- [ ] Spock specs: `*Spec` for domain logic, `*IT` for adapters / API
- [ ] `./mvnw verify` green (incl. ArchitectureSpec)

## Out of scope
What the agent must NOT do in this PR.

## Notes for the implementer
API shape, edge cases, reference classes to follow (e.g. `profile` module).
