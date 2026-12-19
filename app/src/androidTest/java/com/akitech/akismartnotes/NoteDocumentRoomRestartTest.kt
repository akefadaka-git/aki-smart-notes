package com.akitech.akismartnotes

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.akitech.akismartnotes.database.NoteEntity
import com.akitech.akismartnotes.database.NotesDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Closes the Room database and opens the same on-disk database again. This exercises the same
 * durable path used after an Android process is recreated, rather than testing only an in-memory
 * codec round trip.
 */
@RunWith(AndroidJUnit4::class)
class NoteDocumentRoomRestartTest {
    @Test
    fun richDocumentAndAttachmentMetadataSurviveRoomCloseAndReopen() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "aki-document-process-restart-test.db"
        context.deleteDatabase(databaseName)

        val richDocument = """{"type":"doc","content":[{"type":"bulletList","content":[{"type":"listItem","content":[{"type":"paragraph","content":[{"type":"text","text":"Nested item","marks":[{"type":"bold","attrs":{"weight":700}}]}]}]}]},{"type":"table","attrs":{"layout":"wide"},"content":[{"type":"tableRow","content":[{"type":"tableCell","attrs":{"colspan":2},"content":[{"type":"paragraph","content":[{"type":"text","text":"Cell"}]}]}]}]},{"type":"image","attrs":{"url":"content://aki/image","attachmentId":"img-1","name":"photo.png","mimeType":"image/png"}},{"type":"text","text":"linked","marks":[{"type":"link","attrs":{"href":"https://example.test","target":"_blank"}}]}]}"""
        val attachments = """[{"id":"img-1","displayName":"photo.png","mimeType":"image/png","relativePath":"attachments/note-1/img-1-photo.png","sizeBytes":1234}]"""
        val expected = NoteEntity(
            id = "note-1",
            title = "Restart proof",
            body = "Fallback body",
            createdAt = 1_700_000_000_000L,
            updatedAt = 1_700_000_000_100L,
            attachmentsJson = attachments,
            richDocumentJson = richDocument,
        )

        val first = openDatabase(context, databaseName)
        first.noteDao().upsert(expected)
        first.close()

        val reopened = openDatabase(context, databaseName)
        try {
            val actual = reopened.noteDao().getAll().single()
            assertEquals(expected, actual)
            assertEquals(richDocument, actual.richDocumentJson)
            assertEquals(attachments, actual.attachmentsJson)
        } finally {
            reopened.close()
            context.deleteDatabase(databaseName)
        }
    }

    private fun openDatabase(context: Context, name: String): NotesDatabase =
        Room.databaseBuilder(context, NotesDatabase::class.java, name)
            .addMigrations(
                NotesDatabase.MIGRATION_1_2,
                NotesDatabase.MIGRATION_2_3,
                NotesDatabase.MIGRATION_3_4,
                NotesDatabase.MIGRATION_4_5,
            )
            .build()
}
