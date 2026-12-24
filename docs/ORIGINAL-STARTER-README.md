> **Scope update:** MarsEvents is now Mars-only, by owner instruction. See [docs/MARS-SCOPE.md](docs/MARS-SCOPE.md); it supersedes the older multi-planet scope below.

# AstroChronos — Codex development starter

**Mission:** create an original, offline-first Android planetary observation planner for serious amateur astronomers and astrophotographers.

## Start here

1. Extract this archive into a new, empty Git repository on your development computer.
2. Install Android Studio and the Android SDK, accept SDK licenses, and ensure the IDE's supported JDK is available. Use a physical Android device as well as an emulator for testing.
3. Open the repository in Codex. Copy the full text of `MASTER-PROMPT.md` into Codex, or tell Codex: “Read AGENTS.md and MASTER-PROMPT.md, then implement Phase 0 of DEVELOPMENT-PLAN.md. Follow all acceptance gates. Do not skip tests.”
4. Allow Codex to inspect your existing toolchain before selecting compatible stable dependencies. Do not install packages globally or change your machine's security configuration without approval.
5. After Phase 0, review the proposed architecture and first build. Continue one phase at a time; use the phase gate and backlog to resume work.

## Files

- MASTER-PROMPT.md — primary build specification.
- AGENTS.md — persistent repository instructions for Codex.
- DEVELOPMENT-PLAN.md — milestones, sequencing, exit criteria and release gates.
- SCIENCE-AND-DATA.md — astronomical methods, precision, provenance and validation.
- DESIGN-SYSTEM.md — visual language, navigation, interaction and accessibility.
- ARCHITECTURE.md — proposed module structure, contracts, storage and integrations.
- TEST-AND-RELEASE.md — testing, device coverage, privacy, licensing and release checklist.
- BACKLOG.md — prioritized implementation work.

This archive is a specification and development starter, not a compiled Android app. No source code from the reference website, proprietary textures or third-party assets are included. Dependencies, licenses, scientific data access and device compatibility must be verified during implementation. AstroChronos is a working brand; check name availability before publication.
