# AKI SMART NOTES — Product Benchmark and Engineering Roadmap

Research baseline: 18 December 2026
Implementation baseline: PR #4, branch `a3/rich-editor-ui-vault`, SHA `5a7f2da088e743f722d066cc2ac312902f8e552e`.

## Product benchmark

| Product | Differentiating capabilities | Architectural/product lesson for AKI |
|---|---|---|
| Obsidian | Local Markdown vaults, backlinks, properties, graph, daily notes, templates, command palette, plugins | Keep user data local and portable; build knowledge links and metadata on top of durable note content. |
| Notion | Block-based pages, typed content, databases, properties, templates, linked views, collaboration | Represent paragraphs, tasks, tables, media and embeds as typed document nodes, not ad-hoc text strings. |
| OneNote | Free-form canvas, handwriting, drawing, audio/video, tags, rich capture and broad search | Make capture multimodal; search must eventually index text, attachments, OCR and transcripts. |
| Apple Notes | Fast capture, checklists, scans, attachments, tags, locked notes, rule-based Smart Folders | Make frequent actions immediate; derive Smart Folders from metadata and saved filters. |
| Evernote | Tasks embedded in notes, central task view, due dates, reminders, scanning, web clipping, attachment search, calendar | Tasks should remain linked to their source note while also appearing in a task inbox. |
| Capacities | Typed objects, custom properties, templates, backlinks, daily notes, graph and AI-assisted organization | Add optional structured objects and backlinks without forcing every user into a complex database. |
| Joplin | Offline-first notes, Markdown, search, attachments, plugins, optional sync and E2EE | Offline availability, open formats, user-controlled sync and encryption are product foundations, not premium add-ons. |

## How the leading capabilities are commonly achieved

1. **Structured editor:** a document tree/AST with typed nodes (paragraph, heading, task item, list, table, image, file, quote, code, link). The editor renders each node with a dedicated UI and applies operations to the model. Markdown is an import/export format, not the live editing state.
2. **Interactive checklist:** task items are structured nodes with a Boolean `checked` attribute. The checkbox is a real Compose control; tapping it updates only that node in the editor transaction. Enter creates a sibling task item; Enter on an empty item exits the list; Backspace at the start demotes/exits the item. The checked state is persisted in document JSON.
3. **Autosave and undo:** edits are transactions with stable node identity and selection mapping. Autosave persists versioned document state; undo/redo stores transactions or bounded snapshots. Whole-document Markdown replacement should not be used for ordinary toolbar actions.
4. **Fast capture:** global/in-app quick capture, daily note, inbox, templates, voice capture, share-sheet intake, camera/scanner and file attachment flows.
5. **Retrieval:** local full-text index with title/body/tag filters, recent/favorite/pinned views, backlinks, saved searches and later OCR/transcript indexing. Search results should identify the exact match and open at its location.
6. **Knowledge organization:** notebooks/collections and tags for simple organization; optional typed properties, links/backlinks and rule-based Smart Folders for advanced use.
7. **Smart automation:** explicit user-triggered AI actions (summarize, rewrite, translate, extract tasks, ask my notes), plus opt-in suggestions. AI context must respect locked-note exclusion and user consent.
8. **Offline and privacy:** Room as the source of truth, app-private attachment storage, deterministic local search, optional sync with conflict handling, encryption for sensitive content, and no silent cloud upload.

## Findings from the current editor integration

- AKI uses TextKit `1.0.0-rc01` and stores its JSON document alongside the Markdown body.
- The current Checklist toolbar action calls `importMarkdown(appendChecklistTask(...))`. TextKit documents this operation as a full document replacement that resets undo history and places the caret at the beginning.
- TextKit's editor gutter renders task decorators as text markers (`-[] ` / (-[x] )) rather than interactive Compose checkboxes. Its viewer renders a Material checkbox, but the current viewer callback is a no-op.
- Therefore the current implementation cannot satisfy interactive checkbox acceptance. This is a dependency/editor integration limitation, not a user error.
- The current helper test only checks Markdown string insertion. It does not test checkbox rendering, toggling, Enter behavior, or persistence.

## AKI product direction

Build a privacy-first, offline-first personal knowledge workspace, not a copy of any single competitor.

### P0 — Editor correctness (must pass before expanding features)
- Replace the Markdown full-document checklist insertion path with a structured task-item editing path.
- Render real interactive checkboxes; persist checked state in structured document JSON.
- Correct Enter/empty-item exit and Backspace behavior.
- Preserve existing formatting, embeds, selection, and undo history for local edits.
- Add deterministic tests for insertion, toggle, continuation, exit, nested lists, autosave, reopen and mixed-format documents.
- Keep the toolbar state synchronized with the current block type.

### P1 — Core smart notes
- Slash/insert menu for headings, lists, tasks, tables, code, quote, image, file and divider.
- Stable note links, backlinks, tags, pin/favorites, daily notes and templates.
- Search across title, body, tags, collections and attachment metadata; saved filters/Smart Folders.
- Task inbox aggregating tasks while preserving source-note links; due dates and reminders only after core task integrity is proven.

### P2 — Capture and retrieval
- Quick capture and Android share-sheet intake.
- Voice recording with local transcript workflow; image/document scanning and OCR.
- Attachment preview, annotations, and robust missing-file recovery.
- Import/export with Markdown and JSON, plus portable backup/restore.

### P3 — Smart assistance
- Explicit-consent AI actions: summarize, rewrite, translate, extract tasks, outline and ask selected notes.
- Local-first indexing; locked notes excluded by default; no background upload without consent.
- Explainable source references from AI answers back to note passages.

### P4 — Sync and extensibility
- Optional end-to-end encrypted sync with conflict resolution and visible sync status.
- Plugin/automation API only after document, permission and backup contracts stabilize.

## Acceptance gates

- P0 is not complete based on compile/test success alone: physical Android acceptance must verify real checkboxes, taps, keyboard behavior, save/reopen, mixed formatting and undo/redo.
- CI must run focused editor model tests, persistence tests, all module unit tests, lint and APK assembly against one exact SHA.
- PR #4 remains draft; no merge or production deployment is authorized by this roadmap.
