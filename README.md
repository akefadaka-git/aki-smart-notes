# AKI SMART NOTES

**Aki Tech PLC** · Standalone Android application · A1 v1.0 frozen

An offline-first, bilingual (English and Amharic) personal knowledge and note-taking application with rich-text notes, journaling, voice capture, organization, reminders, document support, and optional hybrid AI.

> **Product boundary:** AKI SMART NOTES is independent of AKI FILES and AKI MEDIA. It has its own repository, Android application identity, database, private storage, security boundary, and release lifecycle.

## Product principles
- Local-first notes and search.
- Privacy by default; no automatic cloud upload or AI processing of private notes/audio.
- Cloud sync, cloud AI, transcription, and sharing are user-controlled.
- English and Amharic support, including Ethiopic typography and locale-aware formatting.
- Premium light and dark themes.
- Reliable autosave, stable identifiers, versioned synchronization, and explicit conflict handling.

## Core capabilities
- Rich-text editor, tables, checklists, images, attachments, autosave, and history.
- Quick capture, audio recording/playback, pause/resume, and optional transcription.
- Diaries, reflections, devotionals, meetings, agendas, study and work notes.
- Categories, folders, tags, linked notes, timeline, calendar, and reminders.
- Import/export for supported formats including PDF, TXT, and DOCX.
- Local search plus optional AI summaries, semantic search, and meeting insights.
- App lock, biometric protection, encryption for sensitive content.
- Optional cloud backup and multi-device sync.

## Technology
Kotlin · Jetpack Compose · Material 3 · Clean Architecture · MVVM · modular Gradle · Room/SQLite · DataStore · Hilt · WorkManager · Coroutines · Retrofit/OkHttp · Android Keystore.

## Controlled documentation
- [A1 Product Requirements](docs/a1/PRD.md) — AKISN-A1-PRD-001
- [A1 Architecture Decisions](docs/a1/ADR.md) — AKISN-A1-ADR-001
- [A1 Integration Contract](docs/a1/INTEGRATION.md) — AKISN-A1-INT-001
- [A1 Security and Privacy](docs/a1/SECURITY.md) — AKISN-A1-SEC-001
- [A1 UX and Localization](docs/a1/UX-LOCALIZATION.md) — AKISN-A1-UX-001
- [A1 Acceptance Gate](docs/a1/A1-GATE.md) — AKISN-A1-GATE-001

All A1 documents are v1.0 frozen. Material changes require documented revision.

## A2 foundation
- [Repository assessment](docs/a2/REPOSITORY-ASSESSMENT.md)
- [Toolchain compatibility](docs/a2/TOOLCHAIN.md)
- [Module architecture](docs/a2/MODULE-ARCHITECTURE.md)
- [Validation plan](docs/a2/VALIDATION.md)

**Proposed Android application ID:** `com.akitech.akismartnotes` (confirm before public distribution).

## Delivery lifecycle
1. **A1 — Specification/freeze:** complete.
2. **A2 — Repository and Android foundation:** in progress; final pinned-toolchain CI evidence, Wrapper validation, and repository-protection review pending.
3. **A3 — Feature implementation:** not started.
4. **A4 — Exact-SHA acceptance:** not started.
5. **A5 — Release:** not ready.

A1 completion is a specification milestone, not an implementation or release claim.

## Repository layout
```
app/
core/
  common/
  domain/
  data/
  database/
  designsystem/
feature/
  notes/
  editor/
  settings/
gradle/
  wrapper/
docs/
  a1/
  a2/
.github/workflows/
```
