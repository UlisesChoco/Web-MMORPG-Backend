# Web MMORPG Backend — project workflow

## Project state and architecture

The migration to the Java 17 / Spring Boot modular monolith is complete. The maintained application is `monolith/Web-MMORPG`, with Auth, Class, Player, Inventory, World, Tower, Loot, and Combat modules. HTTP is the external API; modules communicate through internal Java services. The root Compose stack runs the monolith and local MySQL. Legacy gateway and microservice code is not part of this branch.

Read `PROJECT_DECISIONS.md`, the relevant module baseline under `specs/spec-01-module-baselines/`, and any focused follow-up spec before changing behavior. Keep the existing database structure and IDs unless the user explicitly changes that decision. Keep module calls in-process and do not add brokers, email verification, or mail dependencies without an approved project decision.

## SDD gate

The module baselines document behavior already implemented. Use focused specs under `specs/spec-02-*/` for proposed changes.

1. The user and primary agent discuss the change until its requirements are clear and material questions are resolved. Use `code_explorer` to gather source evidence when needed.
2. Then ask `spec_writer` to draft or update the spec. If it reports a material open question, return to the discussion and resolve it before implementation. If it reports no blocking questions, the primary agent may launch `implementer` against that spec.
3. `verifier` independently checks the implementation against the spec. The primary agent sends any findings back to `implementer` and repeats verification after fixes until the verifier accepts the implementation.
4. A verifier's acceptance means the code matches the spec; it does not approve or close the spec. Only the user can explicitly close a spec. Agents must never approve or close one on the user's behalf.

`spec_auditor` is available for an independent spec review when requested; it is not an additional required gate in this workflow.

Treat code as runtime evidence. Preserve approved behavior and report discrepancies between code, decisions, and specs rather than silently selecting one.

## Agent workflow

Use `code_explorer` for read-only source evidence as needed and `spec_writer` to draft the change spec after requirements are clarified. Launch `implementer` when the spec writer reports no blocking questions. Use `verifier` for independent review and route any findings back through the implementer until the code conforms. Only the user closes the spec; verifier acceptance does not close it. `spec_auditor` is optional and used only when requested.

Use the configured `devops` agent for Docker, Compose, and local database infrastructure. Preserve persistent volumes and database data. Do not run destructive volume/reset commands without explicit user authorization.
