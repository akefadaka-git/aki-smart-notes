# Product Requirements Document — AKI SMART NOTES

- **Document ID:** AKISN-A1-PRD-001
- **Version:** 1.0
- **Status:** Frozen A1 baseline
- **Owner:** Aki Tech PLC

## 1. Product definition
A standalone Android application for capturing, writing, organizing, retrieving, protecting, and optionally synchronizing personal and professional knowledge. Core note workflows must operate offline.

## 2. Goals
1. Fast, dependable note capture.
2. Long-form writing, structured notes, diaries, meetings, and study.
3. Local availability and offline search.
4. English and Amharic, including Ethiopic typography.
5. Optional hybrid AI with user control and privacy.
6. Optional secure backup and multi-device sync.

## 3. Non-goals and product boundary
- Not a file-manager replacement and not AKI FILES.
- Not a media-player product and not AKI MEDIA.
- No implicit shared database, storage namespace, application identity, or release lifecycle with other applications.
- No mandatory account or cloud dependency for local note creation, editing, and search.

## 4. Functional requirements

### 4.1 Capture and editing
Create, edit, view, duplicate, pin, archive, restore, and delete notes. Provide rich-text formatting, headings, lists, tables, checklists, images, attachments, autosave, and history/version support. Include quick capture. Audio recording must support playback, pause, and resume; recordings can be associated with notes. Transcription is optional.

### 4.2 Note types and categories
Built-in categories: Personal Notes, Diary, Reflection, Devotion, Meeting Notes, Agenda, Study Notes, and Work Notes. Suggested additional categories include travel, ideas, goals, finance, research, and reading. Users can create custom categories.

### 4.3 Organization
Support folders, tags, linked notes, pins, archive, deleted/trash state, smart timeline, calendar, and reminders. Meeting records support participants, decisions, and action items.

### 4.4 Search
Search titles, body content, tags, categories, and available transcripts. Local search works offline. Semantic search is optional AI functionality and does not replace baseline local search.

### 4.5 Documents and attachments
Import/export supported formats including PDF, TXT, and DOCX. Preserve source files safely where possible. Clearly report unsupported formats and lossy conversions. Attachments remain associated with their owning note and are included in backup/sync only according to user settings and consent.

### 4.6 AI
Optional features: summaries, semantic search, organization/tagging suggestions, and meeting insights. AI must be disableable. Prefer on-device processing where feasible. Cloud AI requires explicit consent and disclosure of the content transmitted.

### 4.7 Security and privacy
Provide app lock, biometric protection, and encryption for sensitive content. Locked notes are excluded from AI indexing by default. No automatic cloud upload of private notes/audio. No cloud processing without explicit consent. Never embed cloud credentials or privileged service secrets in the Android client.

### 4.8 Backup and synchronization
Optional cloud backup and multi-device sync. Use stable IDs, versioning, conflict detection/resolution, retryable queues, attachment handling, tombstones, and timestamps. Local database remains the source of truth for local work. Stale cloud state must never silently overwrite newer local content. Retries must not create duplicates.

### 4.9 Localization
English and Amharic throughout navigation, controls, validation, notifications, and relevant system-facing text. Support Ethiopic fonts and locale-aware dates, times, and numbers. Avoid hard-coded user-facing strings.

## 5. Core data model baseline
A note includes `id`, `title`, `content`, `categoryId`, immutable `createdAt`, `updatedAt`, optional `recordedAt`, optional `eventAt`, `language`, `tags`, `isPinned`, `isArchived`, `isDeleted`, and `syncVersion`. Additional normalized entities may be introduced if these semantics are preserved.

## 6. Quality attributes
Offline-first durable persistence; data integrity under process death and sync interruption; responsive editing/search; accessible light/dark themes; testable modular architecture; privacy-preserving defaults and least privilege.

## 7. Acceptance
A1 specification acceptance is recorded in AKISN-A1-GATE-001. This document does not imply implementation acceptance.