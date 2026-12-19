package com.akitech.akismartnotes.editor

import android.graphics.Bitmap
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.akitech.akismartnotes.core.domain.model.NoteAttachment
import com.akitech.akismartnotes.core.domain.model.NoteCollection
import com.jjrodcast.textkit.theme.TextKitTheme
import com.jjrodcast.textkit.ui.TextKitAlignPopup
import com.jjrodcast.textkit.ui.TextKitColorsPopup
import com.jjrodcast.textkit.ui.TextKitEditor
import com.jjrodcast.textkit.ui.TextKitEmbedPopup
import com.jjrodcast.textkit.ui.TextKitFormattingBar
import com.jjrodcast.textkit.ui.TextKitLinkPopup
import com.jjrodcast.textkit.ui.state.rememberTextKitFormattingBarState
import com.jjrodcast.textkit.ui.state.rememberTextKitState
import com.jjrodcast.textkit.ui.utils.TextKitPickerPallete
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch

private const val IMAGE_EMBED_TYPE = "image"
private const val DOCUMENT_EMBED_TYPE = "document"
private const val TABLE_EMBED_TYPE = "table"

@Composable
fun EditorScreen(
    noteId: String,
    noteTitle: String,
    noteBody: String,
    initialDocumentJson: String?,
    initialAttachments: List<NoteAttachment>,
    collections: List<NoteCollection>,
    selectedCollectionId: String?,
    onAutosave: (String, String, String, String?, List<NoteAttachment>) -> Unit,
    onSave: (String, String, String, String?, List<NoteAttachment>) -> Unit,
    onAddAttachment: suspend (Uri) -> NoteAttachment?,
    onAttachmentContentUri: (NoteAttachment) -> String?,
    onRemoveAttachment: suspend (NoteAttachment) -> Unit,
    onLoadImage: suspend (NoteAttachment) -> Bitmap?,
    onOpenAttachment: (NoteAttachment) -> String?,
    onCancel: () -> Unit,
) {
    var title by remember(noteId) { mutableStateOf(noteTitle) }
    var collectionId by remember(noteId) { mutableStateOf(selectedCollectionId) }
    var attachments by remember(noteId) { mutableStateOf(initialAttachments) }
    var documentSeed by remember(noteId) { mutableStateOf(AkiTextKitCompatibilityBridge.decode(initialDocumentJson).richTextJson) }
    val initialAkiSnapshot = remember(noteId) {
        val migrated = AkiLegacyDocumentAdapter.migrate(initialDocumentJson)
        if (migrated.document.blocks.any { it is AkiParagraphBlock }) migrated
        else {
            val paragraph = AkiParagraphBlock()
            migrated.copy(document = AkiDocument(migrated.document.blocks + paragraph), caret = AkiCaret(paragraph.id, 0))
        }
    }
    var akiSnapshot by remember(noteId) { mutableStateOf(initialAkiSnapshot) }
    val akiEngine = remember(noteId) { AkiDocumentEngine(initialAkiSnapshot) }
    var hydrated by remember(noteId) { mutableStateOf(false) }
    var saveState by remember(noteId) { mutableStateOf("Saved on this device") }
    var attachmentOpenError by remember(noteId) { mutableStateOf<String?>(null) }
    val editorState = key(noteId, documentSeed) { rememberTextKitState(json = documentSeed) }
    val toolbarState = rememberTextKitFormattingBarState(colors = TextKitPickerPallete.DefaultPallete)
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(noteId, editorState) {
        if (!hydrated) {
            if (initialDocumentJson.isNullOrBlank() && noteBody.isNotBlank()) {
                editorState.importMarkdown(noteBody)
                documentSeed = editorState.toJson()
            }
            hydrated = true
        }
    }

    LaunchedEffect(editorState.lastMarks, editorState.lastListItem, editorState.lastEmbedType) {
        toolbarState.syncFrom(editorState.lastMarks, editorState.lastListItem, editorState.lastEmbedType)
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        uris.forEach { uri ->
            scope.launch {
                onAddAttachment(uri)?.let { attachment ->
                    attachments = attachments + attachment
                    val contentUri = onAttachmentContentUri(attachment)
                    if (contentUri != null && attachment.mimeType.startsWith("image/")) {
                        val raw = JSONObject()
                            .put("type", "image")
                            .put("attrs", JSONObject().put("url", contentUri).put("name", attachment.displayName).put("attachmentId", attachment.id).put("mimeType", attachment.mimeType))
                            .toString()
                        editorState.insertEmbed(IMAGE_EMBED_TYPE, raw, attachment.displayName)
                    }
                }
            }
        }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        uris.forEach { uri ->
            scope.launch {
                onAddAttachment(uri)?.let { attachment ->
                    attachments = attachments + attachment
                    val contentUri = onAttachmentContentUri(attachment)
                    if (contentUri != null) {
                        val raw = JSONObject()
                            .put("type", "document")
                            .put("attrs", JSONObject().put("url", contentUri).put("name", attachment.displayName).put("attachmentId", attachment.id).put("mimeType", attachment.mimeType))
                            .toString()
                        editorState.insertEmbed(DOCUMENT_EMBED_TYPE, raw, attachment.displayName)
                    }
                }
            }
        }
    }

    val currentJson = editorState.toJson()
    val taskProjection = AkiTextKitCompatibilityBridge.toEditorEnvelope(akiSnapshot).tasks
    val serializedDocument = AkiTextKitCompatibilityBridge.encode(currentJson, taskProjection)
    LaunchedEffect(noteId, editorState) {
        var previous = EditorSnapshot(
            title = title,
            markdown = editorState.toMarkdown(),
            json = AkiTextKitCompatibilityBridge.encode(editorState.toJson(), AkiTextKitCompatibilityBridge.toEditorEnvelope(akiSnapshot).tasks),
            collectionId = collectionId,
            attachments = attachments,
        )
        snapshotFlow {
            // AKI's ordered document snapshot is the authoritative source for task mutations.
            akiSnapshot
            editorState.textFieldValue.text
            editorState.lastMarks
            editorState.lastListItem
            editorState.activeEmbed
            EditorSnapshot(
                title = title,
                markdown = editorState.toMarkdown(),
                json = AkiTextKitCompatibilityBridge.encode(editorState.toJson(), AkiTextKitCompatibilityBridge.toEditorEnvelope(akiSnapshot).tasks),
                collectionId = collectionId,
                attachments = attachments,
            )
        }.distinctUntilChanged().debounce(700).collect { snapshot ->
            if (hydrated && snapshot != previous) {
                previous = snapshot
                saveState = "Saving…"
                onAutosave(snapshot.title, snapshot.markdown, snapshot.json, snapshot.collectionId, snapshot.attachments)
                saveState = "Autosaved on this device"
            }
        }
    }

    TextKitTheme(darkTheme = isSystemInDarkTheme()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = {
                    onAutosave(title, editorState.toMarkdown(), serializedDocument, collectionId, attachments)
                    onCancel()
                }) { Text("Close") }
                Column(horizontalAlignment = Alignment.End) {
                    Text("AKI SMART NOTES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(saveState, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                    onClick = {
                        onSave(title, editorState.toMarkdown(), serializedDocument, collectionId, attachments)
                    },
                    enabled = title.isNotBlank() || editorState.textFieldValue.text.isNotBlank() || attachments.isNotEmpty(),
                ) { Text("Done") }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.headlineSmall,
                placeholder = { Text("Note title") },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
            )
            Spacer(Modifier.height(8.dp))
            TextKitFormattingBar(
                barState = toolbarState,
                onBoldClick = { selected -> editorState.applyBold(selected) },
                onItalicClick = { selected -> editorState.applyItalic(selected) },
                onUnderlineClick = { selected -> editorState.applyUnderline(selected) },
                onStrikeThroughClick = { selected -> editorState.applyStrikeThrough(selected) },
                onHighlightClick = { selected -> editorState.applyHighlight(selected) },
                onLinkClick = { editorState.applyLink() },
                onTextAndColorClick = editorState::openColorPicker,
                onTextAlignClick = editorState::openAlignPicker,
                onOrderedListClick = { selected -> editorState.toggleOrderedList(selected) },
                onBulletedListClick = { selected -> editorState.toggleUnorderedList(selected) },
                onBlockquoteClick = { editorState.applyBlockquote() },
                isBlockquoteActive = editorState.isBlockquoteActive,
                onImageClick = { selected -> if (selected) imagePicker.launch(arrayOf("image/*")) },
                onDocumentClick = { selected -> if (selected) filePicker.launch(arrayOf("*/*")) },
                onTableClick = { selected -> if (selected) editorState.insertEmbed(TABLE_EMBED_TYPE, emptyTableJson(), "Table") },
                onUndoClick = { editorState.undo() },
                onRedoClick = { editorState.redo() },
                canUndo = editorState.canUndo,
                canRedo = editorState.canRedo,
            )
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextButton(onClick = { editorState.applyHeading(1) }) { Text("H1") }
                TextButton(onClick = { editorState.applyHeading(2) }) { Text("H2") }
                TextButton(
                    onClick = { if (akiEngine.undo()) akiSnapshot = akiEngine.snapshot },
                    enabled = akiEngine.canUndo,
                ) { Text("Undo task") }
                TextButton(
                    onClick = { if (akiEngine.redo()) akiSnapshot = akiEngine.snapshot },
                    enabled = akiEngine.canRedo,
                ) { Text("Redo task") }
                TextButton(onClick = {
                    val paragraph = akiEngine.snapshot.document.blocks.filterIsInstance<AkiParagraphBlock>().lastOrNull()
                    if (paragraph != null) {
                        akiEngine.setCaret(paragraph.id, paragraph.text.length)
                        val result = akiEngine.insertChecklistAtCaret()
                        if (result.changed) akiSnapshot = result.snapshot
                    }
                }) { Text("Checklist") }
            }
            AkiDocumentTaskEditor(
                snapshot = akiSnapshot,
                onTextChange = { blockId, oldText, newText, selectionStart ->
                    var prefix = 0
                    while (prefix < oldText.length && prefix < newText.length && oldText[prefix] == newText[prefix]) prefix++
                    var oldEnd = oldText.length
                    var newEnd = newText.length
                    while (oldEnd > prefix && newEnd > prefix && oldText[oldEnd - 1] == newText[newEnd - 1]) { oldEnd--; newEnd-- }
                    akiEngine.setCaret(blockId, selectionStart.coerceIn(0, newText.length))
                    akiEngine.replaceText(blockId, prefix, oldEnd, newText.substring(prefix, newEnd))
                    akiEngine.setCaret(blockId, selectionStart.coerceIn(0, newText.length))
                    akiSnapshot = akiEngine.snapshot
                },
                onToggle = { blockId ->
                    akiSnapshot = akiEngine.toggleTask(blockId).snapshot
                },
                onEnter = { blockId, cursor ->
                    akiEngine.setCaret(blockId, cursor)
                    akiSnapshot = akiEngine.enter(blockId).snapshot
                },
                onBackspace = { blockId, cursor ->
                    akiEngine.setCaret(blockId, cursor)
                    val result = akiEngine.backspaceAtTaskStart(blockId)
                    if (result.changed) akiSnapshot = result.snapshot
                    result.changed
                },
            )
            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Box(Modifier.fillMaxSize().padding(8.dp)) {
                    TextKitEditor(state = editorState, modifier = Modifier.fillMaxSize(), onUrlClicked = { url, _, _ ->
                        runCatching { uriHandler.openUri(url) }
                    })
                    TextKitEmbedPopup(
                        state = editorState,
                        onOpenDocument = { url ->
                            val attachment = attachments.firstOrNull { onAttachmentContentUri(it) == url }
                            if (attachment != null) {
                                attachmentOpenError = onOpenAttachment(attachment)
                            } else {
                                runCatching { uriHandler.openUri(url) }
                                    .onFailure { attachmentOpenError = "Unable to open this embedded file." }
                            }
                        },
                    )
                    TextKitLinkPopup(state = editorState)
                    TextKitColorsPopup(state = editorState, colors = toolbarState.colors)
                    TextKitAlignPopup(state = editorState)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ATTACHMENTS", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text("${attachments.size} stored offline", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (attachments.isNotEmpty()) {
                Column(
                    Modifier.heightIn(max = 132.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    attachments.forEach { attachment ->
                        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (attachment.mimeType.startsWith("image/")) {
                                    val bitmap by produceState<Bitmap?>(null, attachment.id) { value = onLoadImage(attachment) }
                                    if (bitmap != null) {
                                        Image(bitmap!!.asImageBitmap(), attachment.displayName, Modifier.size(42.dp), contentScale = ContentScale.Crop)
                                    } else {
                                        Surface(Modifier.size(42.dp), color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {}
                                    }
                                    Spacer(Modifier.width(10.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(attachment.displayName, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                    Text(if (attachment.mimeType.startsWith("image/")) "Image · local" else "File · local",
                                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = { attachmentOpenError = onOpenAttachment(attachment) }) { Text("Open") }
                                TextButton(onClick = {
                                    scope.launch {
                                        val uri = onAttachmentContentUri(attachment)
                                        val originalJson = editorState.toJson()
                                        val cleaned = removeAttachmentEmbedJson(originalJson, uri, attachment.id)
                                        var cleanedMarkdown = editorState.toMarkdown()
                                        if (!uri.isNullOrBlank()) {
                                            cleanedMarkdown = cleanedMarkdown.replace(
                                                Regex("!?\\[[^]]*]\\(${Regex.escape(uri)}\\)"),
                                                "",
                                            )
                                        }
                                        cleanedMarkdown = cleanedMarkdown.replace(
                                            Regex("!?\\[[^]]*]\\(attachment:${Regex.escape(attachment.id)}\\)"),
                                            "",
                                        )
                                        if (cleaned != originalJson) documentSeed = cleaned
                                        val updatedDocument = AkiTextKitCompatibilityBridge.encode(cleaned, AkiTextKitCompatibilityBridge.toEditorEnvelope(akiSnapshot).tasks)
                                        onRemoveAttachment(attachment)
                                        val remainingAttachments = attachments.filterNot { it.id == attachment.id }
                                        attachments = remainingAttachments
                                        onAutosave(title, cleanedMarkdown, updatedDocument, collectionId, remainingAttachments)
                                    }
                                }) { Text("Remove") }
                            }
                        }
                    }
                }
            }
            attachmentOpenError?.let { message ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(message, Modifier.weight(1f), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { attachmentOpenError = null }) { Text("Dismiss") }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("COLLECTION", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(selected = collectionId == null, onClick = { collectionId = null }, label = { Text("None") })
                collections.forEach { collection ->
                    FilterChip(selected = collectionId == collection.id, onClick = { collectionId = collection.id }, label = { Text(collection.name) })
                }
            }
        }
    }
}

private fun emptyTableJson(): String {
    fun cell(type: String, text: String) = JSONObject()
        .put("type", type)
        .put("attrs", JSONObject().put("colspan", 1).put("rowspan", 1).put("colwidth", JSONObject.NULL))
        .put("content", JSONArray().put(JSONObject().put("type", "paragraph")
            .put("content", JSONArray().put(JSONObject().put("type", "text").put("text", text)))))
    val header = JSONObject().put("type", "tableRow").put("content", JSONArray()
        .put(cell("tableHeader", "Column 1")).put(cell("tableHeader", "Column 2")))
    val row = JSONObject().put("type", "tableRow").put("content", JSONArray()
        .put(cell("tableCell", "")).put(cell("tableCell", "")))
    return JSONObject().put("type", "table").put("content", JSONArray().put(header).put(row)).toString()
}

private fun removeAttachmentEmbedJson(rawJson: String, contentUri: String?, attachmentId: String): String {
    val legacyUrl = "attachment:$attachmentId"
    return runCatching {
        val root = JSONObject(rawJson)
        fun clean(node: JSONObject) {
            val children = node.optJSONArray("content") ?: return
            for (index in children.length() - 1 downTo 0) {
                val child = children.optJSONObject(index) ?: continue
                val attrs = child.optJSONObject("attrs")
                val url = attrs?.optString("url").orEmpty()
                if (child.optString("type") in setOf("image", "document") && (url == contentUri || url == legacyUrl || attrs?.optString("attachmentId") == attachmentId)) {
                    children.remove(index)
                } else {
                    clean(child)
                }
            }
        }
        clean(root)
        root.toString()
    }.getOrDefault(rawJson)
}
