package com.akitech.akismartnotes.editor

import android.net.Uri
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
    onLoadImage: suspend (NoteAttachment) -> Bitmap?,
    onOpenAttachment: (NoteAttachment) -> String?,
    onCancel: () -> Unit,
) {
    var title by remember(noteId, noteTitle) { mutableStateOf(noteTitle) }
    var body by remember(noteId, noteBody) { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(noteBody)) }
    var collectionId by remember(noteId, selectedCollectionId) { mutableStateOf(selectedCollectionId) }
    var attachments by remember(noteId) { mutableStateOf(initialAttachments) }
    var saveState by remember(noteId) { mutableStateOf("Saved on this device") }
    var hasEdited by remember(noteId) { mutableStateOf(false) }
    var preview by remember(noteId) { mutableStateOf(false) }
    var attachmentOpenError by remember(noteId) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun appendAttachment(attachment: NoteAttachment) {
        attachments = attachments + attachment
        val token = if (attachment.mimeType.startsWith("image/")) "![${attachment.displayName}](attachment:${attachment.id})"
            else "[${attachment.displayName}](attachment:${attachment.id})"
        val separator = if (body.text.isNotEmpty() && !body.text.endsWith("\n")) "\n" else ""
        val updated = body.text + separator + token + "\n"
        body = androidx.compose.ui.text.input.TextFieldValue(updated, selection = TextRange(updated.length))
        hasEdited = true
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        uris.forEach { uri -> scope.launch { onAddAttachment(uri)?.let(::appendAttachment) } }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        uris.forEach { uri -> scope.launch { onAddAttachment(uri)?.let(::appendAttachment) } }
    }

    LaunchedEffect(title, body.text, collectionId, attachments, hasEdited) {
        if (hasEdited) {
            saveState = "Unsaved changes"
            delay(700)
            onAutosave(title, body.text, collectionId, attachments)
            saveState = "Autosaved on this device"
        }
    }

    fun updateText(value: String, cursor: Int = value.length) {
        body = androidx.compose.ui.text.input.TextFieldValue(value, selection = TextRange(cursor.coerceIn(0, value.length)))
        hasEdited = true
    }
    fun wrap(prefix: String, suffix: String = prefix) {
        val result = MarkdownEditorActions.wrapSelection(body.text, body.selection.start, body.selection.end, prefix, suffix)
        body = androidx.compose.ui.text.input.TextFieldValue(result.text, selection = TextRange(result.selectionStart, result.selectionEnd))
        hasEdited = true
    }
    fun prefixLine(prefix: String) {
        val result = MarkdownEditorActions.prefixCurrentLine(body.text, body.selection.start, prefix)
        body = androidx.compose.ui.text.input.TextFieldValue(result.text, selection = TextRange(result.selectionStart, result.selectionEnd))
        hasEdited = true
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onCancel) { Text("Close") }
            Button(onClick = { onSave(title, body.text, collectionId, attachments) },
                enabled = title.isNotBlank() || body.text.isNotBlank() || attachments.isNotEmpty()) { Text("Done") }
        }
        Text("NOTE EDITOR", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(title, { title = it; hasEdited = true }, Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.headlineSmall, placeholder = { Text("Note title") }, singleLine = true)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("FORMATTING", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SingleChoiceSegmentedButtonRow {
                SegmentedButton(selected = !preview, onClick = { preview = false }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Edit") }
                SegmentedButton(selected = preview, onClick = { preview = true }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Preview") }
            }
        }
        if (!preview) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(onClick = { wrap("**") }) { Text("Bold", fontWeight = FontWeight.Bold) }
                TextButton(onClick = { wrap("_") }) { Text("Italic") }
                TextButton(onClick = { wrap("~~") }) { Text("Strike") }
                TextButton(onClick = { prefixLine("# ") }) { Text("H1") }
                TextButton(onClick = { prefixLine("## ") }) { Text("H2") }
                TextButton(onClick = { prefixLine("- ") }) { Text("Bullet") }
                TextButton(onClick = { prefixLine("1. ") }) { Text("Number") }
                TextButton(onClick = { prefixLine("- [ ] ") }) { Text("Checklist") }
                TextButton(onClick = {
                    val result = MarkdownEditorActions.insertTable(body.text, body.selection.start)
                    updateText(result.text, result.selectionStart)
                }) { Text("Table") }
            }
        }
        Surface(Modifier.fillMaxWidth().weight(1f), shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            if (preview) {
                MarkdownPreview(body = body.text, attachments = attachments, loadAttachmentImage = onLoadImage, onToggleChecklist = { lineIndex, checked ->
                    val lines = body.text.split("\n").toMutableList()
                    if (lineIndex in lines.indices) {
                        lines[lineIndex] = if (checked) lines[lineIndex].replaceFirst("- [ ]", "- [x]", true)
                            else lines[lineIndex].replaceFirst("- [x]", "- [ ]", true)
                        updateText(lines.joinToString("\n"))
                    }
                })
            } else {
                BasicTextField(value = body, onValueChange = { body = it; hasEdited = true },
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface,
                        fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                        lineHeight = MaterialTheme.typography.bodyLarge.lineHeight),
                    decorationBox = { inner ->
                        Column {
                            if (body.text.isEmpty()) Text("Start writing… Use the toolbar, then Preview to see formatting.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            inner()
                        }
                    })
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("ATTACHMENTS", style = MaterialTheme.typography.labelLarge)
            Row {
                TextButton(onClick = { imagePicker.launch(arrayOf("image/*")) }) { Text("＋ Image") }
                TextButton(onClick = { filePicker.launch(arrayOf("*/*")) }) { Text("＋ File") }
            }
        }
        if (attachments.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                attachments.forEach { attachment ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(attachment.displayName, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                Text(if (attachment.mimeType.startsWith("image/")) "Image · stored offline" else "File · stored offline",
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { attachmentOpenError = onOpenAttachment(attachment) }) { Text("Open") }
                            TextButton(onClick = {
                                scope.launch {
                                    onRemoveAttachment(attachment)
                                    attachments = attachments.filterNot { it.id == attachment.id }
                                    val token = Regex("!?\\[[^]]*]\\(attachment:${Regex.escape(attachment.id)}\\)")
                                    updateText(token.replace(body.text, "").replace(Regex("\\n{3,}"), "\n\n").trimEnd())
                                }
                            }) { Text("Remove") }
                        }
                    }
                }
            }
        }
        attachmentOpenError?.let { message ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(message, Modifier.weight(1f), color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { attachmentOpenError = null }) { Text("Dismiss") }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("Collection", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { collectionId = null; hasEdited = true }) { Text(if (collectionId == null) "✓ None" else "None") }
            collections.forEach { collection ->
                TextButton(onClick = { collectionId = collection.id; hasEdited = true }) {
                    Text(if (collectionId == collection.id) "✓ ${collection.name}" else collection.name)
                }
            }
        }
        Text(saveState, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
