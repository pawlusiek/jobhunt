# Feature workflow (architect + agent team)

Target process for every feature. First run: module `tracker`, working name `companies` (ADR-006), done by hand step by step.
Afterwards the architect's steps become a skill (`feature-flow`, see the end of this file).

| # | Step | Who | Output |
|---|---|---|---|
| 1 | **Shape** - I state the requirements; Claude challenges them (Socratic questions) and checks consistency with the rest of the system. Several sub-phases, adapted from `10x-shape`: 1.1 problem and current system, 1.2 access, 1.3 smallest increment + success criteria / guardrails, 1.4 functional requirements + user stories + Socratic round per FR, 1.5 domain rule, NFRs, consistency with ADRs / `CLAUDE.md` / ArchUnit, 1.6 non-goals + quality check | me + Claude | `docs/features/<name>/shape-notes.md` |
| 2 | **ADR** generated from my answers in the shape notes | skill | `docs/adr/ADR-NNN-*.md` |
| 3 | **CLAUDE.md** updated automatically (module list, new rules, exceptions) | skill | commit on `main` |
| 4 | **Issue(s)** from the previous steps, agent-task template, split into small PRs | skill | GitHub issue(s) |
| 5 | **Start** on my signal - skill posts the `@claude` comment | me -> skill | agent run |
| 6 | **Implementation** by agents | automatic | PR + CI + AI review |
| 7 | **Review** - I read the PR and the AI reviewer's comments | me | decision |
| 8 | **Decision**: OK -> continue; not OK -> back to step 1 (loop until satisfied) | me | next step or new shape round |
| 9 | **Merge** -> image build (`ci.yml`, GHCR `sha-...`) | me -> automatic | image |
| 10 | **Deploy config** - Claude prepares the Helm chart / values changes and opens a PR | skill | deploy PR |
| 11 | **Merge** -> Argo CD syncs the cluster | me -> automatic | new version on k3s |
| 12 | **Verification** with Postman on `jobhunt.home` | me (+ skill runs the collection) | green checks |
| 13 | **Close** - issue, task, ROADMAP status, cleanup (branches, temp files) | skill | done |

After every step Claude prints a short summary of what was done.

## Skill `feature-flow` (to build after the first manual run)
- Covers my steps: 1 (facilitation, never invents requirements), 2, 3, 4, 5 (only on my explicit signal),
  10, 12, 13; gives a summary after each step and keeps a checkpoint in `shape-notes.md` so a session can resume.
- Built from the lessons of the `companies` run - what we had to correct by hand becomes a rule in the skill.

## Lessons from run 1 (`tracker`) - input for the skill
- Step 1 drifted to a much bigger scope twice (email sync, offers, search). The skill must show the cost and
  the overlap with the plan (kata, other modules) as a table and ask for an explicit scope decision.
- Answers can contradict earlier phases ("several recruitments" vs "one active"). The skill keeps the locked
  decisions and flags a contradiction before writing.
- The consistency check found what the user did not ask about: module naming vs the real aggregate, an
  invariant that clashes with state derived at read time, a missing backup for real personal data, and an
  exception to a `CLAUDE.md` rule. This check is a fixed part of phase 1.5.
- The Socratic round per FR changed 6 of 8 requirements - keep it mandatory.
- Write `shape-notes.md` after every phase (checkpoint), so the session can be resumed.
- The action pushes a branch `claude/issue-N-...` and only posts a "Create PR" link - no PR, so no CI and no
  AI review until someone clicks it. Fix: let the agent open the PR itself (change in `claude.yml`); the skill
  checks after step 6 that a PR exists.
- GitHub numbers issues and PRs together: PR #1 (GitHub App install) shifted file numbers 01-05 to issues
  #2-#6. The skill always works with real GitHub numbers returned by `gh issue create`, never with file numbers.
- In the fix loop (step 8 -> agent push) the AI review failed: `claude-code-action` ignores events started by a
  bot by default (loop protection). Fix: `allowed_bots: 'claude'` in `claude-code-review.yml` (only our bot,
  never `'*'`). A plain rerun keeps the old workflow version - trigger a new event (close + reopen the PR).
- Documentation-only commits on `main` also build and push an image (~2 min of CI). Backlog: `paths-ignore`
  for `docs/**` and `*.md` in `ci.yml`.
