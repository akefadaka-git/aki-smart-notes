# AKI SMART NOTES Workspace and File Format Specification

**Status:** Proposed A3 architecture specification  
**Scope:** Editor workspace shell, document model boundary, native file format, import/export  
**Target branch:** `a3/rich-editor-ui-vault`  
**Compatibility:** Preserve existing Room notes and TextKit rich-document JSON during migration.

## 1. Product decision

The editor is a six-region workspace composed from reusable UI components:

1. **Title bar** — navigation, editable document title, document type, save/sync indicator, overflow actions.
2. **Menu bar** — File, Edit, View, Insert, Format, Tools, Help command groups. On narrow phones these become a compact menu/overflow surface; commands remain discoverable and accessible.
3. **Toolbar** — context-sensitive formatting and insertion actions; reflects the current selection/caret state and enabled undo/redo state.
4. **Working space** — a Microsoft Word-style paged document editor, not a plain multiline notes field. It presents a centered editable page/canvas on a neutral workspace, with readable page margins, paper-like surface, document typography and continuous editing. Paragraphs, headings, lists, interactive checklist items, tables, images and attachment references retain their document order and cursor semantics. On phones, the page scales to the available width with sensible margins; on tablets/wider screens it remains a page within a surrounding workspace.
5. **Status bar** — derived document diagnostics such as word/character count, selection/cursor position, page estimate where meaningful, zoom and local-save/sync state. Do not show fabricated pagination for reflowable content.
6. **Footer** — consistent app-level navigation/shortcuts, not a second editor command system. It must not consume excessive space while typing; collapse or hide on compact layouts/IME visibility.

The editor shell must be responsive, keyboard/IME aware, accessible, bilingual (English/Amharic), and compatible with light/dark themes. Each region is a reusable Compose component with explicit state and callbacks. Components do not own independent copies of document content.


## 1.1 Microsoft Word-style working-space behavior

The working space must deliver familiar word-processor behavior while retaining AKI's mobile-first usability. This is a functional interaction model, not merely a visual imitation.

- **Page canvas:** render an editable paper-like page centered on a subtle workspace background. Use consistent page padding, readable line length, paragraph spacing and document typography. Support a continuous vertical document flow; page boundaries may be shown when meaningful, but do not force artificial pagination into the live editing model.
- **Direct editing:** tapping anywhere in text places the caret at that position; selection handles, long-press selection, copy/cut/paste, select-all, text insertion and IME composition behave as expected in a native editor. Typing continues at the active caret, not in a separate input field.
- **Ribbon-like controls:** the menu and toolbar provide familiar File, Home/Format, Insert, Layout/View and Tools command groups. On phones, use compact horizontally scrollable or overflow menus; on tablets, expose broader grouped controls. Avoid a desktop-only ribbon that crowds the phone screen.
- **Formatting:** support font family where available, font size, bold, italic, underline, text/highlight color, paragraph alignment, indentation, line spacing, headings/styles, bullets and numbered lists. Controls reflect the current selection or caret formatting and apply to the selection or subsequent typing as appropriate.
- **Insert at caret:** tables, interactive checklists, images, links, quotes and attachments are inserted at the active selection/caret in the same ordered document. No detached checklist panel, separate task editor, or insertion-at-top behavior.
- **Document navigation:** support undo/redo, find/search, replace where practical, selection-aware context actions, and a clear document title. Zoom changes the page presentation without changing document content or stored font sizes.
- **Responsive editing:** preserve cursor visibility and selection when the IME opens; keep the active paragraph in view; adapt page width and margins to screen size; allow footer collapse while typing. Accessibility semantics and English/Amharic typography and input must work throughout.
- **No false parity claims:** advanced desktop Word features such as full track-changes, macros, floating-object layout or exact Word pagination are not implied unless separately implemented and tested.

Acceptance must verify real editing behavior on a physical phone, including cursor placement in the middle of existing text, selection formatting, mixed paragraphs and checklist/table/image insertion between existing paragraphs, undo/redo, rotation/window resizing where supported, and keyboard visibility.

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

### Workspace
- Six regions are present and reusable; phone layout adapts without clipping and tablet layout uses available width.
- IME opening does not obscure the active cursor or permanently displace the footer.
- Menu and toolbar invoke the same command handlers and reflect selection state.
- Screen readers can identify controls and save status; all actions have labels.
- English and Amharic labels/layout render correctly.

### Document behavior
- Paragraph, heading, checklist, table and image blocks can be interleaved in one ordered document.
- Checklist insertion occurs at the active cursor; toggling persists in the same document tree.
- Enter, empty-item exit, Backspace, mixed formatting and undo/redo are regression-tested.
- Save/autosave/reopen round-trip preserves ordering, marks, checked state, tables and assets.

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

1. Finish editor document-tree/checklist integration and regression tests.
2. Extract the six-region workspace shell and connect existing editor controls.
3. Add editor session/status derivation and lifecycle/IME behavior.
4. Implement versioned `.akinote` package codec and SAF save/open.
5. Implement exporters incrementally: TXT, RTF, PDF, DOCX.
6. Run exact-SHA CI and device acceptance; keep PR #4 draft until approved.
