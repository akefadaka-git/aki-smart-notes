# A1 Acceptance and Lifecycle Gate — AKI SMART NOTES

- **Document ID:** AKISN-A1-GATE-001
- **Version:** 1.0
- **Status:** Frozen A1 baseline

## 1. A1 scope acceptance

| ID | Acceptance criterion | A1 status |
|---|---|---|
| A1-01 | Standalone identity and separation from AKI FILES / AKI MEDIA documented | Accepted |
| A1-02 | Offline-first note-taking objective documented | Accepted |
| A1-03 | Editor, note types, categories, organization, and search scope documented | Accepted |
| A1-04 | Audio capture, playback, and optional transcription documented | Accepted |
| A1-05 | Document import/export scope documented | Accepted |
| A1-06 | Optional hybrid AI and consent requirements documented | Accepted |
| A1-07 | Security, encryption, app lock, and privacy baseline documented | Accepted |
| A1-08 | Backup/sync semantics and conflict protections documented | Accepted |
| A1-09 | English/Amharic and Ethiopic support documented | Accepted |
| A1-10 | Architecture and technology baseline documented | Accepted |
| A1-11 | Controlled documents and revision policy established | Accepted |
| A1-12 | Delivery lifecycle and implementation gates defined | Accepted |

**A1 result:** 12/12 specification criteria accepted. A1 is 100% complete as a planning/specification milestone only.

## 2. Lifecycle gates

### A1 — Assessment/specification/freeze
Document product scope, constraints, architecture direction, privacy principles, and acceptance criteria. Freeze the baseline. Material changes require a versioned change record.

### A2 — Repository and foundation assessment
Inspect repository state, branches, settings, and files. Confirm application ID proposal, minimum/target SDK policy, Gradle/toolchain compatibility, module boundaries, dependency strategy, test strategy, CI, and code quality checks. Validate storage, encryption, backup, sync, and AI boundaries. Produce an A2 assessment and implementation-ready backlog. Do not claim implementation before evidence exists.

### A3 — Implementation
Implement in approved increments. Maintain unit, integration, UI, migration, localization, accessibility, and security tests. Preserve product separation and keep credentials out of source control.

### A4 — Exact-SHA verification
Run acceptance workflows against an explicit commit SHA. Record repository, branch, SHA, workflow/run IDs, test results, artifacts, and skipped tests with reasons. Verify the tested checkout SHA equals the intended candidate. Resolve failures and document exceptions.

### A5 — Release
Release only after A4 acceptance and security/privacy gates pass. Verify signing, versioning, artifact integrity, permissions, backup behavior, release metadata, rollback, and support procedures.

## 3. Evidence policy
Completion claims require inspectable repository state or test evidence. A queued or started workflow is not a passing test. Skipped tests must be enumerated with reasons. Exact-SHA evidence is mandatory for acceptance.

## 4. State at A1 baseline publication
- A1 specification: complete.
- A2: pending.
- A3 implementation: not started.
- A4 verification: not started.
- A5 release: not ready.
- No app build, test run, release artifact, or deployment is implied.

## 5. Change control
Changes to product scope, privacy defaults, architecture, data ownership, cross-product boundaries, or acceptance criteria require a documented proposal, impact assessment, version update, and explicit approval before replacing this frozen baseline.