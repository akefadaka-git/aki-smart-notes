# A3 Rich-text editor foundation

Status: implementation candidate; requires exact-SHA CI and Android device acceptance.

## Scope
- Markdown-backed rich-text foundation with toolbar operations for bold, italic, strikethrough, headings, bullets, numbered lists, checklists, and two-column tables.
- Existing plain-text note bodies remain readable without a data rewrite. New formatting is represented by portable Markdown in the existing body field.
- Attachments are copied into app-private storage under `filesDir/attachments/<note-id>/`; Room stores only attachment metadata and a relative path.
- Images use the same local attachment lifecycle and are identified by MIME type. No media or document is automatically uploaded.
- Existing 700 ms debounce autosave remains active for title, body, collection, and attachment metadata.
- `createdAt` remains immutable; edits update only `updatedAt`.
- Existing notes and collections remain in Room/SQLite as the local source of truth.

## Persistence and migration
- Room schema version 4 adds `attachmentsJson` with an empty-array default.
- Migration 3→4 preserves every existing note and its body, lifecycle flags, timestamps, and collection assignment.
- Attachment files are copied from the Storage Access Framework URI into app-private storage. Persisted metadata contains a generated ID, display name, MIME type, relative path, and byte size.
- Removing an attachment deletes its private file and updates the note metadata. Permanent note deletion also removes that note's attachment directory.
- The body remains UTF-8 Markdown for portability and backward compatibility; no cloud service or remote editor is introduced.

## Privacy and reliability
- The document picker is user-initiated. No broad storage permission is requested.
- Attachments remain on-device. Future sync must explicitly upload attachments only after user consent and must preserve stable IDs, versions, and conflict handling.
- A failed file copy must not create a dangling Room reference.
- Autosave remains local and must not change the original `createdAt`.
- This milestone does not claim WYSIWYG rendering, OCR, transcription, cloud sync, or AI indexing.

## Acceptance checklist
- Existing plain-text notes open unchanged and remain editable.
- Toolbar formatting actions produce valid Markdown at the current selection/cursor.
- Checklist and table insertion preserve surrounding text.
- Picked images and documents are copied to app-private storage and appear in the editor attachment list.
- Attachments and Markdown body survive process death and app restart.
- Removing an attachment removes its metadata and local file.
- Autosave persists title, body, collection, and attachment changes without changing `createdAt`.
- Airplane-mode editing and attachment viewing require no network access.
- Existing archive, Trash, restore, and permanent-delete behavior remains intact.
