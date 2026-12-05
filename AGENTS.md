# Web MMORPG Backend — Codex workflow

## Migration source of truth

- Read `MIGRATION_DECISIONS.md` before migration work.
- Each of the eight modules has its own spec under `specs/`.
- A module may be migrated only after its spec is clear, has no blocking questions, and the user has explicitly approved it. An agent must not approve a spec on the user's behalf.
- Keep Java modular-monolith boundaries explicit. HTTP is the external interface. Do not add gRPC, Kafka, email verification, or mail dependencies during this migration. Preserve the existing database structure and do not migrate data unless the user changes that decision.
- Treat existing source code as evidence of behavior; report discrepancies with documentation and specs rather than silently choosing one.

## Subagent workflow

Use the configured `code_explorer` to gather code evidence, then `spec_auditor` to review a draft spec. Wait for user decisions and approval before asking `implementer` to change code. After implementation, use `verifier` for an independent read-only review against the approved spec.

Delegate independent read-heavy work in parallel when useful. Do not run multiple agents that write to the same files or module at the same time. Subagents inherit the parent session's tools, sandbox, and approval settings; read-only roles are instructed not to edit, but the parent must still set appropriate permissions and review changes.


Use the configured devops agent for Docker, Docker Compose, and local development infrastructure. It may manage only project-scoped local containers and must preserve persistent volumes and existing database data unless the user explicitly authorizes a destructive action.
