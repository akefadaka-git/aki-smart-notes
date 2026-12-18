package com.akitech.akismartnotes.editor

/**
 * Compatibility boundary for note.richDocumentJson.
 *
 * New writes use the AKI document codec. Reads transparently upgrade legacy TextKit JSON and
 * legacy editor envelopes in memory; callers persist the returned encoded value on autosave.
 */
object AkiDocumentPersistence {
    fun read(stored: String?): AkiEditorSnapshot =
        if (stored?.startsWith("AKI_DOCUMENT_V1:") == true) {
            AkiDocumentCodec.decode(stored)
        } else {
            AkiLegacyDocumentAdapter.migrate(stored)
        }

    fun write(snapshot: AkiEditorSnapshot): String = AkiDocumentCodec.encode(snapshot)

    fun migrateForWrite(stored: String?): String = write(read(stored))
}
