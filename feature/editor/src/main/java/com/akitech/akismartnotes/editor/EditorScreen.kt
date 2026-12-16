package com.akitech.akismartnotes.editor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.akitech.akismartnotes.core.domain.model.NoteAttachment
import com.akitech.akismartnotes.core.domain.model.NoteCollection
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun EditorScreen(
    noteId: String,
    noteTitle: String,
    noteBody: String,
    initialAttachments: List<NoteAttachment>,
    collections: List<NoteCollection>,
    selectedCollectionId: String?,
    onAutosave: (String, String, String?, List<NoteAttachment>) -> Unit,
    onSave: (String, String, String?, List<NoteAttachment>) -> Unit,
    onAddAttachment: suspend (Uri) -> NoteAttachment?,
    onRemoveAttachment: suspend (NoteAttachment) -> Unit,
    onCancel: () -> Unit,
) {
    var title by remember(noteId, noteTitle) { mutableStateOf(noteTitle) }
    var body by remember(noteId, noteBody) { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(noteBody)) }
    var collectionId by remember(noteId, selectedCollectionId) { mutableStateOf(selectedCollectionId) }
    var attachments by remember(noteId) { mutableStateOf(initialAttachments) }
    var saveState by remember(noteId) { mutableStateOf("Saved on this device") }
    var hasEdited by remember(noteId) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val attachmentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris: List<Uri> ->
        uris.forEach { uri ->
            scope.launch {
                onAddAttachment(uri)?.let { attachment ->
                    attachments = attachments + attachment
                    val token = if (attachment.mimeType.startsWith("image/")) {
                        "![" + attachment.displayName + "](attachment:" + attachment.id + ")"
                    } else {
                        "[" + attachment.displayName + "](attachment:" + attachment.id + ")"
                    }
                    val separator = if (body.text.isNotEmpty() && !body.text.endsWith("\n")) "\n" else ""
                    val updatedText = body.text + separator + token + "\n"
                    body = androidx.compose.ui.text.input.TextFieldValue(
                        updatedText, selection = TextRange(updatedText.length),
                    )
                    hasEdited = true
                }
            }
        }
    }

    LaunchedEffect(title, body.text, collectionId, attachments, hasEdited) {
        if (hasEdited) {
            saveState = "Unsaved changes"
            delay(700)
            onAutosave(title, body.text, collectionId, attachments)
            saveState = "Autosaved on this device"
        }
    }

    fun wrap(prefix: String, suffix: String = prefix) {
        val result = MarkdownEditorActions.wrapSelection(
            body.text, body.selection.start, body.selection.end, prefix, suffix,
        )
        body = androidx.compose.ui.text.input.TextFieldValue(
            result.text, selection = TextRange(result.selectionStart, result.selectionEnd),
        )
        hasEdited = true
    }

    fun prefixLine(prefix: String) {
        val result = MarkdownEditorActions.prefixCurrentLine(body.text, body.selection.start, prefix)
        body = androidx.compose.ui.text.input.TextFieldValue(
            result.text, selection = TextRange(result.selectionStart, result.selectionEnd),
        )
        hasEdited = true
    }

    fun insertTable() {
        val result = MarkdownEditorActions.insertTable(body.text, body.selection.start)
        body = androidx.compose.ui.text.input.TextFieldValue(
            result.text, selection = TextRange(result.selectionStart, result.selectionEnd),
        )
        hasEdited = true
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onCancel) { Text("Close") }
            Button(
                onClick = { onSave(title, body.text, collectionId, attachments) },
                enabled = title.isNotBlank() || body.text.isNotBlank() || attachments.isNotEmpty(),
            ) { Text("Done") }
        }
        Text("NOTE EDITOR", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = title,
            onValueChange = { title = it; hasEdited = true },
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.headlineSmall,
            placeholder = { Text("Note title") },
            singleLine = true,
        )
        Spacer(Modifier.height(10.dp))
        Text("FORMATTING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TextButton(onClick = { wrap("**") }) { Text("Bold", fontWeight = FontWeight.Bold) }
            TextButton(onClick = { wrap("_") }) { Text("Italic", fontWeight = FontWeight.Medium) }
            TextButton(onClick = { wrap("~~") }) { Text("Strike") }
            TextButton(onClick = { prefixLine("# ") }) { Text("H1") }
            TextButton(onClick = { prefixLine("## ") }) { Text("H2") }
            TextButton(onClick = { prefixLine("- ") }) { Text("Bullet") }
            TextButton(onClick = { prefixLine("1. ") }) { Text("Number") }
            TextButton(onClick = { prefixLine("- [ ] ") }) { Text("Checklist") }
            TextButton(onClick = { insertTable() }) { Text("Table") }
        }
        Surface(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            BasicTextField(
                value = body,
                onValueChange = { body = it; hasEdited = true },
                modifier = Modifier.fillMaxSize().padding(14.dp),
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                    lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                ),
                decorationBox = { innerTextField ->
                    Column {
                        if (body.text.isEmpty()) {
                            Text("Start writing… Use the toolbar to format your note.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        innerTextField()
                    }
                },
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("ATTACHMENTS", style = MaterialTheme.typography.labelLarge)
            TextButton(onClick = { attachmentPicker.launch(arrayOf("*/*")) }) { Text("＋ Add files") }
        }
        if (attachments.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                attachments.forEach { attachment ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(attachment.displayName, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                Text(
                                    if (attachment.mimeType.startsWith("image/")) "Image · on this device" else "Attachment · on this device",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = {
                                scope.launch {
                                    onRemoveAttachment(attachment)
                                    attachments = attachments.filterNot { it.id == attachment.id }
                                    hasEdited = true
                                }
                            }) { Text("Remove") }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("Collection", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
