package com.akitech.akismartnotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.akitech.akismartnotes.designsystem.AkiSmartNotesTheme
import com.akitech.akismartnotes.notes.Note
import com.akitech.akismartnotes.notes.NotesHomeScreen
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        var notes by mutableStateOf(readNotes())
        setContent {
            AkiSmartNotesTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    NotesHomeScreen(
                        notes = notes,
                        onSaveNote = { note ->
                            notes = (notes.filterNot { it.id == note.id } + note)
                                .sortedByDescending { it.updatedAt }
                            persistNotes(notes)
                        },
                        onDeleteNote = { note ->
                            notes = notes.filterNot { it.id == note.id }
                            persistNotes(notes)
                        },
                    )
                }
            }
        }
    }

    private fun readNotes(): List<Note> {
        return try {
            val stored = getSharedPreferences("aki_smart_notes_local", MODE_PRIVATE)
                .getString("notes_v1", "[]") ?: "[]"
            val array = JSONArray(stored)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(
                        Note(
                            id = item.getString("id"),
                            title = item.optString("title"),
                            body = item.optString("body"),
                            updatedAt = item.optLong("updatedAt"),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistNotes(notes: List<Note>) {
        val array = JSONArray()
        notes.forEach { note ->
            array.put(
                JSONObject()
                    .put("id", note.id)
                    .put("title", note.title)
                    .put("body", note.body)
                    .put("updatedAt", note.updatedAt),
            )
        }
        getSharedPreferences("aki_smart_notes_local", MODE_PRIVATE)
            .edit()
            .putString("notes_v1", array.toString())
            .apply()
    }
}
