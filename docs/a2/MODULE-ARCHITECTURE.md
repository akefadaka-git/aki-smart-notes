# Android Module Architecture

- Phase: A2
- Status: Initial module boundaries established

## Application identity
- Product: AKI SMART NOTES
- Organization: Aki Tech PLC
- Namespace / proposed application ID: `com.akitech.akismartnotes`
- Debug application ID: `com.akitech.akismartnotes.debug`
- Initial version: `0.1.0`, versionCode `1`

The application ID is a proposed A2 baseline. Confirm before first public Play Store release; changing it after distribution creates a different Android application identity.

## Module graph

| Module | Responsibility | Depends on |
|---|---|---|
| `:app` | Android entry point and composition | core:data, core:designsystem, feature:notes, feature:settings |
| `:core:common` | Shared primitives and product constants | Android/Kotlin only |
| `:core:domain` | Domain models and use-case contracts | Android/Kotlin only |
| `:core:data` | Repository implementations and data coordination | core:domain, core:database |
| `:core:database` | Room database, entities, DAOs, migrations | Room |
| `:core:designsystem` | Shared Material 3 theme and UI primitives | Compose |
| `:feature:notes` | Notes home/list/search | core:domain, core:designsystem |
| `:feature:editor` | Rich editor and capture | core:domain, core:designsystem |
| `:feature:settings` | Preferences, privacy, sync and AI controls | core:designsystem |

## Dependency rules
1. Feature modules depend on domain contracts and design-system APIs, not database implementations.
2. Domain models do not depend on UI, Room, networking, or cloud SDKs.
3. Data implementations depend inward on domain contracts and outward on approved data sources.
4. App composes features and implementations; it does not own business rules.
5. Cross-feature navigation contracts must be explicit.
6. No module imports AKI FILES or AKI MEDIA internals.

## Current implementation boundary
A2 establishes the Gradle module skeleton, namespaces, minimal Compose launch surface, and initial Note domain model. Rich editing, database schemas, synchronization, AI, encryption/key management, and recording remain A3 implementation work.
