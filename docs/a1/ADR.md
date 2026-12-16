# Architecture Decision Record — AKI SMART NOTES

- **Document ID:** AKISN-A1-ADR-001
- **Version:** 1.0
- **Status:** Frozen A1 baseline

## Decision 1 — Native Android stack
Use Kotlin, Jetpack Compose, and Material 3. Use modular Gradle to keep feature and platform boundaries explicit.

## Decision 2 — Application architecture
Use Clean Architecture with MVVM:
- Presentation: Compose screens, UI state, and ViewModels.
- Domain: use cases, business rules, and domain models.
- Data: repositories, local persistence, remote data sources, and mappers.

Dependencies point inward. UI components must not access Room or remote APIs directly.

## Decision 3 — Local persistence
Use Room over SQLite as the authoritative local database. Use DataStore for suitable preferences. Keep attachments in app-private storage with database metadata and stable references.

## Decision 4 — Dependency injection and background work
Use Hilt, Kotlin Coroutines/Flow, and WorkManager for deferrable retryable tasks such as synchronization and backup.

## Decision 5 — Networking
Use Retrofit/OkHttp for remote APIs when cloud features are enabled. Networking must not block local note workflows.

## Decision 6 — Security
Use Android Keystore-backed key management. Define encryption boundaries, key lifecycle, backup behavior, and recovery during A2/A3 before implementation. Never hard-code secrets.

## Decision 7 — AI
Use hybrid AI: on-device capabilities where practical and optional cloud AI behind explicit consent and a controlled service boundary. AI must be disableable; locked notes are excluded from AI indexing by default.

## Decision 8 — Synchronization
Use stable IDs, version metadata, conflict detection, tombstones, attachment manifests, and retryable operations. Local data remains authoritative for local work. Stale remote state cannot silently replace newer local content.

## Decision 9 — Localization and design
Support English and Amharic from the start, with resource-based strings, Ethiopic-capable fonts, locale-aware formatting, and premium light/dark themes.

## Decision 10 — Product isolation
AKI SMART NOTES has its own repository, application ID, database, private storage, security boundary, and release lifecycle. Do not import or depend on AKI FILES or AKI MEDIA internals. Cross-product exchange requires explicit sharing/export or a separately approved contract.

## Technology baseline

| Concern | Baseline |
|---|---|
| Language/UI | Kotlin, Jetpack Compose, Material 3 |
| Architecture | Clean Architecture + MVVM |
| Persistence | Room / SQLite |
| Preferences | DataStore |
| DI | Hilt |
| Background work | WorkManager |
| Async | Coroutines / Flow |
| Networking | Retrofit / OkHttp |
| Key protection | Android Keystore |

## A2 validation
Exact module boundaries, minimum/target SDK, Gradle and dependency versions, encryption design, sync protocol, and CI strategy remain A2 decisions. Validate compatibility before freezing implementation details.