package com.akitech.akismartnotes.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.akitech.akismartnotes.core.domain.model.NoteCollection
import kotlinx.coroutines.delay

@Composable
fun EditorScreen(
    noteTitle: String,
    noteBody: String,
    collections: List<NoteCollection>,
    selectedCollectionId: String?,
    onAutosave: (String, String, String?) -> Unit,
    onSave: (String, String, String?) -> Unit,
    onCancel: () -> Unit,
) {
    var title by remember(noteTitle) { mutableStateOf(noteTitle) }
    var body by remember(noteBody) { mutableStateOf(noteBody) }
    var collectionId by remember(selectedCollectionId) { mutableStateOf(selectedCollectionId) }
    var saveState by remember { mutableStateOf("Saved on this device") }
    var hasEdited by remember { mutableStateOf(false) }

    LaunchedEffect(title, body, collectionId, hasEdited) {
        if (hasEdited) {
            saveState = "Unsaved changes"
            delay(700)
            onAutosave(title, body, collectionId)
            saveState = "Autosaved on this device"
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onCancel) { Text("Close") }
            Button(
                onClick = { onSave(title, body, collectionId) },
                enabled = title.isNotBlank() || body.isNotBlank(),
            ) { Text("Done") }
        }
        Spacer(Modifier.height(18.dp))
        Text("NOTE EDITOR", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = title,
            onValueChange = { title = it; hasEdited = true },
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.headlineSmall,
            placeholder = { Text("Note title") },
            singleLine = true,
        )
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = body,
            onValueChange = { body = it; hasEdited = true },
            modifier = Modifier.fillMaxWidth().weight(1f),
            placeholder = { Text("Start writing…") },
            minLines = 10,
        )
        Spacer(Modifier.height(12.dp))
        Text("Collection", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = { collectionId = null; hasEdited = true }) {
                Text(if (collectionId == null) "✓ None" else "None")
            }
            collections.forEach { collection ->
                TextButton(onClick = { collectionId = collection.id; hasEdited = true }) {
                    Text(if (collectionId == collection.id) "✓ " + collection.name else collection.name)
                }
            }
        }
        Text(saveState, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
