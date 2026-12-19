package com.akitech.akismartnotes.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Compose surface for the AKI-owned document engine.
 *
 * Task rows and paragraphs are rendered from the same ordered document snapshot. Every text edit,
 * checkbox toggle, Enter transition, and Backspace transition is committed through the engine.
 */
@Composable
fun AkiDocumentEditor(
    initialSnapshot: AkiEditorSnapshot,
    onDocumentChanged: (AkiEditorSnapshot) -> Unit,
    modifier: Modifier = Modifier,
) {
    val engine = remember(initialSnapshot) { AkiDocumentEngine(initialSnapshot) }
    var revision by remember(engine) { mutableIntStateOf(0) }
    val snapshot = engine.snapshot.also { revision }

    LaunchedEffect(snapshot) {
        delay(700)
        onDocumentChanged(snapshot)
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(onClick = { if (engine.undo()) revision++ }, enabled = engine.canUndo) { Text("Undo") }
            Button(onClick = { if (engine.redo()) revision++ }, enabled = engine.canRedo) { Text("Redo") }
        }
        snapshot.document.blocks.forEach { block ->
            key(block.id) {
                when (block) {
                    is AkiTaskBlock -> {
                        var field by remember(block.id) {
                            mutableStateOf(TextFieldValue(block.text, TextRange(
                                if (snapshot.caret.blockId == block.id) snapshot.caret.offset else block.text.length,
                            )))
                        }
                        LaunchedEffect(block.text, snapshot.caret) {
                            if (field.text != block.text) {
                                field = TextFieldValue(block.text, TextRange(
                                    if (snapshot.caret.blockId == block.id) snapshot.caret.offset.coerceIn(0, block.text.length) else block.text.length,
                                ))
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = block.checked, onCheckedChange = {
                                engine.toggleTask(block.id)
                                revision++
                            })
                            BasicTextField(
                                value = field,
                                onValueChange = { next ->
                                    val (start, end, replacement) = changedRange(field.text, next.text)
                                    engine.replaceText(block.id, start, end, replacement)
                                    engine.setCaret(block.id, next.selection.start)
                                    field = next
                                    revision++
                                },
                                modifier = Modifier.fillMaxWidth().onKeyEvent { event ->
                                    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                                    when (event.key) {
                                        Key.Enter -> {
                                            engine.setCaret(block.id, field.selection.start)
                                            engine.enter(block.id)
                                            revision++
                                            true
                                        }
                                        Key.Backspace -> {
                                            if (field.selection.start == 0 && field.selection.collapsed) {
                                                engine.setCaret(block.id, 0)
                                                val result = engine.backspaceAtTaskStart(block.id)
                                                if (result.changed) revision++
                                                result.changed
                                            } else false
                                        }
                                        else -> false
                                    }
                                },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = if (block.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                ),
                            )
                        }
                    }
                    is AkiParagraphBlock -> {
                        var field by remember(block.id) {
                            mutableStateOf(TextFieldValue(block.text, TextRange(
                                if (snapshot.caret.blockId == block.id) snapshot.caret.offset else block.text.length,
                            )))
                        }
                        LaunchedEffect(block.text, snapshot.caret) {
                            if (field.text != block.text) {
                                field = TextFieldValue(block.text, TextRange(
                                    if (snapshot.caret.blockId == block.id) snapshot.caret.offset.coerceIn(0, block.text.length) else block.text.length,
                                ))
                            }
                        }
                        BasicTextField(
                            value = field,
                            onValueChange = { next ->
                                val (start, end, replacement) = changedRange(field.text, next.text)
                                engine.replaceText(block.id, start, end, replacement)
                                engine.setCaret(block.id, next.selection.start)
                                field = next
                                revision++
                            },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            textStyle = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    is AkiEmbedBlock -> Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(block.label, style = MaterialTheme.typography.labelLarge)
                            Text(block.embedType, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

private fun changedRange(before: String, after: String): Triple<Int, Int, String> {
    var prefix = 0
    val shared = minOf(before.length, after.length)
    while (prefix < shared && before[prefix] == after[prefix]) prefix++
    var suffix = 0
    while (suffix < before.length - prefix && suffix < after.length - prefix &&
        before[before.length - 1 - suffix] == after[after.length - 1 - suffix]
    ) suffix++
    return Triple(prefix, before.length - suffix, after.substring(prefix, after.length - suffix))
}
