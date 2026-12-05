# Web MMORPG Backend — project workflow

## Project architecture

The maintained application is the Java 17 / Spring Boot modular monolith in `monolith/Web-MMORPG`. Its modules are Auth, Class, Player, Inventory, World, Tower, Loot, and Combat. HTTP is the external API; modules communicate through internal Java services. The root Compose stack runs the monolith and local MySQL.

Read `MIGRATION_DECISIONS.md` and the relevant spec under `specs/` before changing module behavior. Keep the existing database structure and IDs unless the user explicitly changes that decision. Keep module calls in-process and do not add brokers, email verification, or mail dependencies.

## SDD gate

Each module has a spec under `specs/spec-01-migrations/`; follow any focused follow-up spec under `specs/spec-02-*/`. Do not implement a behavior change until its spec is clear, has no blocking questions, and the user explicitly approves it. An agent must not approve a spec on the user's behalf.

Treat code as runtime evidence. Preserve approved behavior and report discrepancies between code, decisions, and specs rather than silently selecting one.

## Agent workflow

Use the configured `code_explorer` for read-only code evidence and `spec_auditor` to review a draft spec. Wait for user approval before asking `implementer` to change application code. After implementation, use `verifier` for an independent read-only review against the approved spec.

Use the configured `devops` agent for Docker, Compose, and local database infrastructure. Preserve persistent volumes and database data. Do not run destructive volume/reset commands without explicit user authorization.
