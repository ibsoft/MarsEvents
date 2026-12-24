# AstroChronos repository instructions

Read MASTER-PROMPT.md and all companion specifications before changing architecture. Follow DEVELOPMENT-PLAN.md in order unless the repository owner approves a change. Treat scientific correctness, local data privacy, accessibility and build reproducibility as release requirements.

Use Kotlin, Jetpack Compose, stable compatible Android build tooling, coroutines and structured concurrency. Prefer small testable modules and explicit interfaces. No secrets, signing keys, tracking SDKs or network-dependent core astronomy calculations. Never claim a prediction is accurate without independent validation. Return unknown or unavailable data honestly. Do not use invented orbital or weather values in production screens. Test fixtures must be conspicuously synthetic or sourced.

Do not copy the Planetary Events interface, source, visual assets or datasets without verified permission. Create original UI designs and use independently licensed scientific algorithms and assets. Record every dependency and data source, licenses, attribution, limitations, and validation status.

For each phase, inspect existing code, propose a short implementation plan, make incremental changes, run compilation and applicable tests, report actual commands/results and remaining issues, update BACKLOG.md and docs. If blocked by a missing SDK, external service, credential, license or data, document the blocker and implement a testable adapter; do not pretend it is working. Do not declare a feature complete merely because UI placeholders exist.

Keep build output and secrets out of Git. Avoid destructive Git actions, publication and paid API use without explicit approval. Preserve existing working functionality and user data. Never modify machine configuration without consent. Prioritize a working app over elaborate scaffolding. Deliver source, reproducible build instructions and test reports, not a fake APK.

<API_TASKS>
Before responding to any non-trivial API engineering task — designing, implementing, mocking, testing, monitoring, documenting, or deploying an API or Postman Flow — read `postman/skills/api-engineer/SKILL.md` and follow it. It is the default entry point for API work in this repository. Pure questions and trivial one-line edits do not need it.
</API_TASKS>
