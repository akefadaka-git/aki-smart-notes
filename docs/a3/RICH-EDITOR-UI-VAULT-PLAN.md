# A3 Rich Editor, Design System, and Secure Vault Implementation

Baseline: `main` at `b60c3f135316eb759f50d4deb2458b01bfece0fc`.

## Delivery rules
- All work stays on `a3/rich-editor-ui-vault`; do not commit feature work directly to `main`.
- Preserve existing notes, attachment metadata, lifecycle flags, immutable `createdAt`, and all v1-v4 Room migrations.
- Offline-first is mandatory. No automatic cloud sync, cloud AI, or vault upload.
- Keep each increment buildable and testable. Produce exact-SHA CI evidence and a device APK before requesting acceptance.
- PR remains unmerged until physical-device acceptance and explicit merge authorization.

## Milestones

### A3.1 — Structured rich-text document and editor
- Introduce a versioned document model with paragraph, heading, checklist, table, and attachment blocks.
- Keep legacy Markdown notes readable; parse legacy Markdown into editable blocks without destructive rewriting.
- Provide visible formatting actions for bold, italic, underline, strike, headings, bullets, numbered lists, checklists, tables, links, image and file attachments.
- Formatting must affect selected text or the active block and render in the editing surface; Preview is supplemental, not the only rendered experience.
- Checklist rows and table cells must be directly editable in the editor.
- Support undo/redo, selection retention, keyboard behavior, and autosave with a visible save state.
- Use stable block/item IDs and deterministic serialization. Unknown document versions must fail safely and preserve the original payload.

### A3.2 — Persistence and attachment integrity
- Add a forward-only Room migration for structured document data; never rewrite or drop legacy body content during migration.
- Keep attachment files app-private and references stable. Removal must update document references and delete only the selected attachment.
- Test process restart, app restart, rapid edits, autosave races, migration from v4, malformed/unknown document payloads, and attachment loss/recovery.
- Maintain `createdAt` immutability and update `updatedAt` only on content changes.

### A3.3 — Premium UI system
- Establish shared light/dark color, typography, spacing, shape, elevation, and motion tokens.
- Standardize headers, page scaffolds, cards, dialogs/modals, empty/loading/error states, navigation, and settings/configuration surfaces.
- Add reusable chart components with accessible labels, meaningful empty states, and no fabricated metrics.
- Apply the system consistently to Home, Notes, Collections, Editor, Settings, configuration, and Vault pages.

### A3.4 — Secure local Vault
- Vault records and attachments must be encrypted at rest with authenticated encryption (AES-GCM) using Android Keystore-managed keys.
- Vault keys must require explicit device credential or biometric authorization; no hard-coded secrets or plaintext fallback.
- Keep vault data out of normal note lists, previews, widgets, search, AI indexing, exports, and attachment open flows while locked.
- Use atomic encrypted writes, authenticated metadata, key invalidation handling, lock timeout/background locking, and explicit recovery/backup warnings.
- Do not claim vault protection until encryption, locked-state isolation, biometric/device authentication, tamper detection, and process-death tests pass on a physical device.

## Acceptance gates
1. All existing lifecycle, collection, attachment, and restart tests remain green.
2. New unit tests cover formatting transformations, block editing, checklist toggles, table-cell edits, serialization round trips, and legacy parsing.
3. Exact-SHA CI passes `clean test lint assembleDebug`.
4. Physical-device acceptance covers editing, selection/formatting, table/checklist editing, keyboard/rotation, restart persistence, attachments, light/dark UI, and vault lock/unlock/locked-state isolation.
5. Keep the pull request draft until the complete acceptance checklist is reviewed.