# AKI SMART NOTES Workspace and File Format Specification

**Status:** Proposed A3 architecture specification  
**Scope:** Editor workspace shell, document model boundary, native file format, import/export  
**Target branch:** `a3/rich-editor-ui-vault`  
**Compatibility:** Preserve existing Room notes and TextKit rich-document JSON during migration.

## 1. Product decision

AKI SMART NOTES is a **personal knowledge, writing and secure-memory application**, not an MS Word clone. Its purpose is to help people capture, structure, retrieve and protect their personal information. The product has five connected areas:

1. **Everyday notes and long-form writing** — fast capture, distraction-free writing, structured documents and useful formatting.
2. **Agendas and meeting minutes** — reusable meeting templates with date, participants/attendance, agenda items, discussion, decisions, action items, owners, due dates and follow-ups.
3. **Private journals and diaries** — date-based entries for reflections, experiences and memories, with private organization and search.
4. **Secure Vault** — a separately protected space for sensitive notes, records and documents. Vault content must remain encrypted at rest and unavailable to ordinary app screens, search, widgets, notifications, other apps and ordinary cloud sync while locked.
5. **Knowledge organization** — collections, folders, tags, search, archive, attachments and cross-references that make information easy to retrieve.

The writing workspace borrows proven editing behaviors from word processors, but deliberately avoids reproducing Word's desktop feature breadth or visual complexity. Prioritize a calm mobile-first writing surface, fast navigation, contextual editing controls and structured content. Do not build a dominant desktop ribbon, fixed-page layout, or advanced desktop publishing features unless a demonstrated user need justifies them.

The editor workspace retains six logical responsibilities, composed responsively:

1. **Title bar** — back/navigation, editable document title or type, actual save state, and a compact overflow action.
2. **Menu/actions** — discoverable File, Edit, Insert, View and Tools actions. On phones use compact menus or contextual sheets; do not reserve a persistent desktop-style menu strip.
3. **Contextual toolbar** — only the formatting and insertion controls relevant to the active selection/caret and current screen size.
4. **Working space** — one continuous structured writing surface for paragraphs, headings, lists, interactive checklist items, tables, images, links, quotes and attachment references in their actual document order.
5. **Status information** — concise, derived details such as word/character count and real local-save/sync state. Show cursor/selection diagnostics only when useful; do not fabricate page counts or pagination.
6. **App navigation/footer** — access to Notes, Collections, Journal, Meetings and Vault as permitted. Collapse or hide it while typing when screen space is constrained.

The workspace must be mobile-first, responsive to tablets, keyboard/IME aware, accessible, bilingual (English/Amharic), and compatible with light/dark themes. Each region is a reusable Compose component with explicit state and callbacks. Components must not own independent copies of document content. Journal, meeting and vault experiences may provide specialized screens and workflows, but ordinary writing must use the same canonical document engine.

## 1.1 Writing behavior and scope

- **Direct editing:** tapping text places the caret; selection, copy/cut/paste, select-all, text insertion and IME composition behave as expected in a native editor. Typing continues at the active caret.
- **Contextual formatting:** provide practical controls for headings/styles, bold, italic, underline, text/highlight color where supported, alignment, bullets, numbering and indentation. Avoid an always-visible ribbon that crowds phone screens.
- **Insert at caret:** tables, interactive checklists, images, links, quotes and attachments are inserted at the active selection/caret in the same ordered document. No detached checklist panel, separate task editor, or insertion-at-top behavior.
- **Structured blocks:** paragraphs, headings, lists, tasks, tables and embeds preserve order and identity through editing, autosave, reopen and export.
- **Document actions:** support undo/redo, find/search, selection-aware context actions and a clear document title. Replace may be added where practical.
- **Responsive editing:** preserve cursor/selection when the IME opens; keep the active paragraph visible; adapt content width and spacing to phone/tablet dimensions.
- **No false parity claims:** advanced desktop Word features such as track changes, macros, floating-object layout, exact Word pagination and desktop publishing are explicitly out of scope for the first implementation.

Acceptance must verify physical-phone behavior including cursor placement in the middle of existing text, selection formatting, mixed paragraphs, checklist/table/image insertion between existing paragraphs, undo/redo, process restart, window resizing where supported, and keyboard visibility.

## 1.2 Secure Vault boundary

The Vault is a security boundary, not merely a hidden folder or a screen protected by a biometric prompt. The current Keystore-wrapped-key implementation is a foundation only and does **not** satisfy the required password-derived unlock architecture.

Before Vault is described as complete, design and test:
- A high-entropy random vault data-encryption key, wrapped by a key derived from the user's vault password using a memory-hard password KDF (prefer Argon2id where the Android implementation is maintained and reviewed; document parameters and fallback policy).
- Authenticated encryption (AES-256-GCM or an equivalently reviewed AEAD construction) for note payloads and attachment bytes, with unique nonces and authenticated metadata.
- No plaintext vault titles, bodies, filenames, previews, searchable tokens or attachment metadata in Room, logs, notifications, widgets, exports or ordinary backups.
- Explicit lock/unlock state, automatic background/inactivity lock, key/material clearing, and tamper/wrong-password tests.
- Recovery/export semantics that are explained before vault creation. Device Keystore or biometric convenience may be an optional wrapping/unlock layer, but must not silently replace the password-derived root protection.
- No ordinary cloud sync for vault data. Any future secure sync requires a separately specified threat model and end-to-end encryption design.

Document the threat model and limits: Android app sandboxing protects against ordinary apps, but no app can guarantee confidentiality on a rooted/compromised device, against privileged malware, or while the vault is already unlocked and the device is controlled by an attacker.

## 2. State and command architecture

Use one authoritative editor session/document state per open note. Menu and toolbar commands dispatch through a shared editor command interface to the active editor state. The working space is the only content-editing surface.

Suggested component boundaries (names are illustrative and should be reconciled with existing module conventions before implementation):

- `AkiEditorWorkspace` — composition/layout and window/IME adaptation.
- `AkiDocumentTitleBar`
- `AkiEditorMenuBar` / menu surfaces
- `AkiEditorToolbar`
- `AkiDocumentWorkingSpace` — adapter around the structured editor engine.
- `AkiDocumentStatusBar`
- `AkiWorkspaceFooter`

The existing `AkiPageHeader`, `AkiSectionCard`, `AkiStatCard`, `AkiBarChartCard`, `AkiSettingRow` and `AkiConfirmDialog` remain general design-system primitives; do not overload them with editor-specific document state.

Required invariants:
- One ordered document tree; no separate checklist panel or parallel task-document payload for new documents.
- Every insertion uses the active selection/cursor and preserves neighboring blocks and marks.
- Checkbox toggles mutate the corresponding task node in the same document model.
- Undo/redo covers structural and inline edits.
- Autosave, explicit save, reopen, export and status indicators observe the same committed document snapshot.
- UI components are stateless presenters where practical; session orchestration and persistence live below the UI.

## 3. Native AKI document format

**Proposed extension: `.akinote`** (AKI Note). This is the canonical editable format. It is distinct from export formats and must preserve all AKI-specific structures.

Use a versioned package/container rather than a plain-text file renamed with a custom extension. Initial package contract:

- `manifest.json`: format identifier (`com.akitech.aki-note`), schema version, document UUID, title, timestamps, locale and asset index.
- `document.json`: canonical ordered structured document tree, including text marks, headings, lists, task checked state, tables and embed references.
- `assets/<asset-id>.<ext>`: images and imported attachments referenced by the document.
- Optional future `preview.png`: generated preview only; never authoritative document content.

The package must be deterministic where practical, validate paths and sizes on import, reject path traversal, and avoid extracting untrusted entries directly to arbitrary filesystem locations. Save atomically: write a temporary package, flush/close, then replace the destination. Keep Room as the local working index/cache and recovery/autosave layer; the native file is a portable user-controlled document artifact. A save to a user-selected URI should use Android Storage Access Framework and report success only after the provider write completes.

Versioning:
- Include a monotonically versioned schema and explicit migrations.
- Unknown required features must fail safely with a clear compatibility message; unknown optional metadata may be retained.
- Maintain import compatibility for current Room records and existing TextKit JSON.
- Existing separate checklist-envelope data must be migrated deterministically and without silently discarding checked state or text. Do not claim original interleaving if legacy storage never recorded it.

## 4. Export formats

Export is a projection of the canonical document; it must not replace or downgrade the native document.

| Extension | Contract |
|---|---|
| `.txt` | Plain text; preserve readable headings/list numbering and task checked markers; omit non-text assets with a clear export summary or accessible references. |
| `.rtf` | Rich text with supported paragraph styles, inline emphasis, headings and lists; unsupported embeds represented by captions/placeholders. |
| `.pdf` | Paginated share/print output with selectable text where possible, page margins, headers/footers when configured, and embedded images. |
| `.docx` | Word Open XML document with paragraphs, headings, lists, tables and images where supported. |

Exporters must declare supported features and provide a non-destructive warning/summary for unsupported constructs. Export must not mutate the active document or its native package. PDF pagination is generated during export, not inferred as a fixed property of the live editor.

## 5. Save, open and storage workflows

- **Autosave:** persist a recoverable local snapshot to Room/app-private storage after a debounce and on lifecycle boundaries. Show Saving/Saved/Save failed based on actual persistence result.
- **Save:** save/update the native `.akinote` artifact to a selected destination; distinguish local autosave from export.
- **Save As:** choose destination and filename through Storage Access Framework; append/validate extension and MIME type.
- **Open:** validate package manifest/schema, import assets safely, then hydrate the editor session.
- **Export:** choose TXT/RTF/PDF/DOCX, render from a stable document snapshot, and write via SAF.
- **Share:** share the exported file through Android Sharesheet; native package sharing may be offered separately.
- **Recovery:** interrupted writes must leave the prior valid file intact; failed saves must remain visible and retryable.

## 6. Data flow

`Editor UI -> Editor Session/Command API -> Canonical Document Model -> Repository/Autosave`

Export path:

`Stable Document Snapshot -> Format-specific Exporter -> SAF URI -> Result/Share`

Native save/open path:

`Canonical Document + Assets <-> Versioned .akinote Package`

The UI must never serialize partial UI widgets independently or treat toolbar state as document content.

## 7. Acceptance gates

### Product and workspace
- The app is clearly a personal knowledge/writing/secure-memory product, not a Word clone.
- Everyday notes, meeting records, journal entries, knowledge organization and Vault have coherent navigation and distinct workflows.
- Six workspace responsibilities are present without forcing a persistent desktop-style menu/ribbon on phones.
- IME opening does not obscure the active cursor; navigation collapses while typing where needed.
- Menu and contextual toolbar invoke the same command handlers and reflect selection state.
- Screen readers can identify controls and actual save status; English and Amharic render and input correctly.

### Document behavior
- Paragraph, heading, checklist, table and image blocks can be interleaved in one ordered document.
- Checklist insertion occurs at the active cursor; toggling persists in the same document tree.
- Enter, empty-item exit, Backspace, mixed formatting and undo/redo are regression-tested.
- Save/autosave/reopen round-trip preserves ordering, marks, checked state, tables and assets.

### Meetings and journal
- Meeting templates persist meeting metadata, attendance, agenda, discussion, decisions, action owners, due dates and follow-ups.
- Journal entries support date-based organization and preserve user-selected privacy/organization settings.
- Templates create ordinary canonical documents; they must not fork a separate incompatible editor model.

### Secure Vault
- Password-derived key wrapping is implemented and independently reviewed; biometric/Keystore convenience does not bypass the password-rooted design.
- Wrong-password, tamper, nonce uniqueness, lock/background, process death, attachment encryption and metadata-leakage tests pass.
- Locked vault data is absent from ordinary note queries/search, logs, notifications, widgets, backups and cloud-sync paths.
- Recovery behavior is tested and clearly disclosed before users store irreplaceable data.

### File formats
- `.akinote` package round-trip, schema-version migration, malformed archive, duplicate/path traversal entry and missing-asset tests.
- TXT/RTF/PDF/DOCX golden or structural tests for representative content.
- Export failure never corrupts the native document; unsupported content is reported.
- SAF cancellation, provider failure, low-storage and interrupted-write paths are tested.

### Delivery
- Exact-SHA CI with JUnit, lint, APK and SHA-256 evidence.
- Physical-device validation on the user's installed Android device.
- PR remains draft/unmerged until automated and device acceptance pass.

## 8. Explicit non-goals for the first implementation

- No cloud dependency for local editing or native save.
- No claim that PDF is losslessly editable.
- No independent document state in title/menu/toolbar/footer.
- No replacement of Room autosave with direct writes on every keystroke.
- No silent flattening of unsupported content during export.
- No change to AKI FILES or other standalone app boundaries.

## 9. Implementation sequence

1. Reconcile and implement one canonical ordered document tree, including interactive checklist insertion/toggling and regression tests.
2. Build the lightweight six-region, mobile-first writing workspace around that document model; remove any desktop-ribbon assumptions.
3. Implement session/status derivation, autosave/reopen integrity and lifecycle/IME behavior.
4. Add meeting agenda/minutes templates and date-organized journal workflows using the canonical document model.
5. Redesign and validate the Secure Vault password-derived cryptographic architecture as a separately gated security track; do not claim completion while it remains Keystore-only.
6. Implement versioned `.akinote` package codec and SAF save/open.
7. Implement exporters incrementally: TXT, RTF, PDF, DOCX.
8. Run exact-SHA CI, focused security review and physical-device acceptance; keep PR #4 draft until approved.
