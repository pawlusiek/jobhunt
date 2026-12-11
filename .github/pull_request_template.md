## What and why
Closes #

## How it was tested
- [ ] `./mvnw verify` green locally
- [ ] New/changed behaviour covered by tests

## Architecture checklist
- [ ] No new dependencies between modules
- [ ] Domain stays framework-free; JPA entities separate from domain
- [ ] Schema change = new Flyway migration (applied ones untouched), indexes justified
- [ ] No N+1 queries introduced

## Open questions for the reviewer
