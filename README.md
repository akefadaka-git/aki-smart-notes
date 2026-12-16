# AKI SMART NOTES

**Aki Tech PLC** · Standalone Android application · A1 specification v1.0 (frozen)

AKI SMART NOTES is an offline-first, bilingual (English and Amharic) personal knowledge and note-taking application. It combines rich-text notes, journaling, voice capture, document support, organization, reminders, and optional hybrid AI in a privacy-first Android experience.

> **Product boundary:** AKI SMART NOTES is an independent product. It is not AKI FILES, AKI MEDIA, or a module of either application.

## Product principles

- Local-first: notes remain usable without an internet connection.
- Private by default: no automatic cloud upload or AI processing of private notes or recordings.
- User control: cloud sync, cloud AI, transcription, and sharing are opt-in.
- Bilingual: English and Amharic throughout, including Ethiopic typography and locale-aware formatting.
- Reliable: autosave, stable identifiers, versioned sync, recoverable queues, and explicit conflict handling.
- Premium design: coherent light and dark themes with a polished, futuristic visual language.

## Core capabilities

- Rich-text editor with formatting, tables, checklists, images, attachments, autosave, and history.
- Quick capture, audio recording and playback, pause/resume, and optional transcription.
- Diaries, reflections, devotionals, meeting minutes, agendas, study and work notes.
- Built-in and custom categories, folders, tags, linked notes, smart timeline, and calendar.
- Reminders, meeting participants, decisions, and action items.
- Import/export for supported document formats, including PDF, TXT, and DOCX.
- Search across titles, content, tags, categories, and available transcripts.
- Optional AI summaries, semantic search, organization suggestions, and meeting insights.
- App lock, biometric protection, and encryption for sensitive content.
- Optional cloud backup and multi-device sync.

## Technology baseline

Kotlin · Jetpack Compose · Material 3 · Clean Architecture · MVVM · modular Gradle · Room/SQLite · DataStore · Hilt · WorkManager · Coroutines · Retrofit/OkHttp · Android Keystore.

## Controlled A1 documents

| ID | Document |
|---|---|
| AKISN-A1-PRD-001 | Product Requirements Document |
| AKISN-A1-ADR-001 | Architecture Decision Record |
| AKISN-A1-INT-001 | Integration and Data Contract |
| AKISN-A1-SEC-001 | Security and Privacy Baseline |
| AKISN-A1-UX-001 | UX, Design and Localization Baseline |
| AKISN-A1-GATE-001 | A1 Acceptance and Lifecycle Gate |

All six documents are version 1.0 and form the frozen A1 baseline. Material changes require a documented revision.

## Delivery lifecycle

1. **A1 — Assessment/specification/freeze:** complete.
2. **A2 — Repository and foundation assessment:** pending.
3. **A3 — Implementation:** not started.
4. **A4 — Exact-SHA verification:** not started.
5. **A5 — Release:** not started.

A1 is 100% complete as a specification milestone. This does not mean the Android application has been implemented or is release-ready.

## Repository structure

```
.
├── README.md
└── docs/
    └── a1/
        ├── PRD.md
        ├── ADR.md
        ├── INTEGRATION.md
        ├── SECURITY.md
        ├── UX-LOCALIZATION.md
        └── A1-GATE.md
```

The Android project foundation will be established after A2.

## Scope separation

This repository is the sole source of truth for AKI SMART NOTES. Do not copy implementation code, application IDs, databases, private storage, credentials, or release configuration from AKI FILES or AKI MEDIA. Cross-product exchange must use explicit Android sharing/export or separately reviewed and approved contracts.

## Status

**Current phase:** A1 frozen; A2 pending.  
**Implementation status:** not started.  
**Release readiness:** not ready; no Android build or tests exist yet.
