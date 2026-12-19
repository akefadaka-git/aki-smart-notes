package com.akitech.akismartnotes.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp

/**
 * Renders AKI-owned task nodes directly from the ordered document snapshot.
 * Every mutation is delegated to AkiDocumentEngine by the parent; this component owns no
 * detached checklist state and cannot bypass the document transaction history.
 */
@Composable
internal fun AkiDocumentTaskEditor(
    snapshot: AkiEditorSnapshot,
    onTextChange: (String, String, String, Int) -> Unit,
    onToggle: (String) -> Unit,
    onEnter: (String, Int) -> Unit,
    onBackspace: (String, Int) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val editableBlocks = snapshot.document.blocks.filter { it is AkiParagraphBlock || it is AkiTaskBlock }
    if (editableBlocks.isEmpty()) return

    val focusRequesters = remember(editableBlocks.map { it.id }) {
        editableBlocks.associate { it.id to FocusRequester() }
    }
    LaunchedEffect(snapshot.caret.blockId) {
        focusRequesters[snapshot.caret.blockId]?.requestFocus()
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        editableBlocks.forEach { block ->
            val task = block as? AkiTaskBlock
            var field by remember(block.id) {
                mutableStateOf(TextFieldValue(block.text, TextRange(block.text.length)))
            }
            LaunchedEffect(block.text) {
                if (field.text != block.text) field = TextFieldValue(block.text, TextRange(block.text.length))
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (task != null) {
                    Checkbox(checked = task.checked, onCheckedChange = { onToggle(task.id) })
                }
                BasicTextField(
                    value = field,
                    onValueChange = { next ->
                        val previous = field.text
                        field = next
                        onTextChange(block.id, previous, next.text, next.selection.start)
                    },
                    modifier = Modifier.weight(1f)
                        .focusRequester(focusRequesters.getValue(block.id))
                        .onKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                        when {
                            event.key == Key.Enter && task != null && field.selection.collapsed -> {
                                onEnter(task.id, field.selection.start)
                                true
                            }
                            event.key == Key.Backspace && task != null && field.selection.collapsed && field.selection.start == 0 ->
                                onBackspace(task.id, field.selection.start)
                            else -> false
                        }
                    },
                    singleLine = false,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = if (task?.checked == true) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface,
                    ),
                    decorationBox = { inner ->
                        if (field.text.isEmpty()) {
                            Text(if (task != null) "Task" else "Text", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        inner()
                    },
                )
            }
        }
    }
}
