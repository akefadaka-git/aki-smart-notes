# Security and Privacy Baseline — AKI SMART NOTES

- **Document ID:** AKISN-A1-SEC-001
- **Version:** 1.0
- **Status:** Frozen A1 baseline

## 1. Objectives
Protect confidentiality, integrity, and availability of notes, recordings, attachments, credentials, and synchronization state. Apply privacy-by-default and least privilege.

## 2. Data classification
- **Private content:** note bodies, diary entries, reflections, meeting notes, transcripts, and recordings.
- **Sensitive metadata:** titles, tags, categories, timestamps, participants, and revealing attachment names.
- **Operational data:** preferences, sync status, and diagnostics.
- **Secrets:** encryption keys, tokens, and service credentials.

Treat note content and revealing metadata as private. Do not include note content in routine diagnostic logs.

## 3. Local protection
- Store application data in app-private storage.
- Use Android Keystore to protect cryptographic key material.
- Encrypt sensitive content. Define authenticated encryption, key derivation, rotation, recovery, and migration before implementation.
- Support app lock and biometric protection.
- Avoid exposing protected content in notifications, recents screenshots, clipboard, or logs unless explicitly requested.
- Design backup/device transfer so keys and protected data cannot be copied insecurely.

Exact algorithms, key hierarchy, and recovery workflow require A2/A3 security design review.

## 4. Cloud and AI privacy
No automatic upload of private notes or audio. Cloud backup and sync are optional and user-controlled. Cloud AI requires informed consent, disclosure of the content and purpose, and an ability to disable AI. Locked notes are excluded from AI indexing by default. Never embed cloud credentials or privileged service secrets in the Android client.

## 5. Authentication and authorization
If accounts or remote services are introduced, use revocable credentials, secure transport, least-privilege authorization, and server-side enforcement. Client-side checks are never the only authorization boundary.

## 6. Permissions
Request Android permissions only when a related feature is invoked and explain the purpose. Prefer system pickers and scoped access over broad storage access. Request microphone permission only for recording.

## 7. Logging and telemetry
Do not log note bodies, transcripts, audio, tokens, keys, or sensitive attachment paths. Minimize telemetry and make optional analytics transparent. Redact identifiers and user content from crash reports. Disable debug logging in release builds.

## 8. Threat review and release gate
A2/A3 must produce a threat model covering device compromise, unauthorized local access, key loss, backup leakage, malicious imports, attachment path traversal, sync replay/conflict abuse, account compromise, and cloud AI disclosure. Security tests and release checks are required before A5.