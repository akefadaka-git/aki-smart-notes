# Integration and Data Contract — AKI SMART NOTES

- **Document ID:** AKISN-A1-INT-001
- **Version:** 1.0
- **Status:** Frozen A1 baseline

## 1. System boundary
AKI SMART NOTES is standalone and owns its repository, unique Android application ID, signing/release lifecycle, local database schema and migrations, private attachment/cache storage, security keys, and sync metadata. No shared internal database, private directory, application ID, or implicit service dependency with AKI FILES or AKI MEDIA is permitted.

## 2. Permitted external interfaces
1. Android Sharesheet and standard Android intents for explicit user-initiated sharing.
2. Import/export through documented file formats and Android Storage Access Framework.
3. Future API integration only after separate approval, authentication design, data minimization review, and versioning.

A receiving app must not gain unrestricted access to private storage or the database.

## 3. Local data contract
The note baseline is defined in AKISN-A1-PRD-001. `createdAt` is immutable. `updatedAt` changes when content or relevant metadata changes. Optional `recordedAt` and `eventAt` are distinct concepts. Stable IDs should survive export/import and synchronization where the contract permits. ID collisions during import must be handled deterministically and must not silently overwrite records.

## 4. Synchronization contract
- Room is the source of truth for local operation.
- Syncable records have stable IDs and version/revision metadata.
- Changes are durably queued and safely retried; operations are idempotent.
- Deletions use tombstones until acknowledged under the sync protocol.
- Attachments use stable identifiers and integrity metadata; transfers should be resumable where feasible.
- Conflicts are detected and resolved without silent loss.
- Older remote state cannot overwrite newer local content.
- Users can pause/disable sync; it recovers after connectivity returns.

The wire format, server API, conflict policy, and authentication mechanism are A2/A3 design deliverables.

## 5. AI data boundary
Local AI stays on-device where supported. Cloud AI transmission is opt-in and identifies the content shared. Locked notes are excluded by default. Do not transmit audio or note content in background without consent. Users can disable AI.

## 6. Import/export
Use Android document selection and sharing mechanisms. Preserve originals where possible and disclose lossy conversions or unsupported content.

## 7. Contract evolution
Future cross-product or remote integration must document purpose, fields, ownership, authentication, authorization, retention, failure behavior, versioning, and user consent before implementation.