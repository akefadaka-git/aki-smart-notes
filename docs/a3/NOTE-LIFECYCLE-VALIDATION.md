# Note lifecycle — A3 implementation and validation

## State model

- Active: `isArchived = false`, `isDeleted = false`.
- Archived: `isArchived = true`, `isDeleted = false`.
- Trash: `isArchived = false`, `isDeleted = true`.
- Permanent deletion: remove the row from Room only after an explicit confirmation.

Archive and Trash are reversible state transitions. Moving an archived note to Trash clears the archive flag. Restoring from either Archive or Trash returns the note to Active. Note content, ID, and immutable `createdAt` are preserved by state transitions.

## Persistence

Room schema version 3 adds non-null `isArchived` and `isDeleted` columns with a zero default. Migration 1→2 remains intact; migration 2→3 adds the lifecycle columns without dropping or rewriting existing note rows. Existing notes therefore migrate as Active.

## Automated validation

`NoteLifecycleTest` covers archive, move-to-Trash, restore-from-Archive, and restore-from-Trash transitions, including preservation of note identity/content and immutable creation time. The Android validation workflow additionally runs unit tests, lint, and debug APK assembly against the exact commit SHA.

## Device acceptance still required

After installing the validated APK, verify:
1. Archive a note; it disappears from Active and appears in Archived.
2. Restore it; it returns to Active with content intact.
3. Move a note to Trash; it appears in Trash, not Active or Archived.
4. Restore it from Trash; it returns to Active.
5. Permanently delete a note from Trash; confirm the dialog, restart the app, and verify it remains absent.
6. Existing notes remain available after the database migration.
