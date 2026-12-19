package com.akitech.akismartnotes.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp

/** Compose task rows backed by TaskListEditorEngine; checkbox taps are real state mutations. */
@Composable
internal fun InteractiveTaskList(
    document: TaskListDocument,
    onDocumentChange: (TaskListDocument) -> Unit,
    modifier: Modifier = Modifier,
) {
    var focusId by remember { mutableStateOf<String?>(null) }
    val requesters = remember(document.items.map { it.id }) {
        document.items.associate { it.id to FocusRequester() }
    }
    LaunchedEffect(focusId) {
        focusId?.let { requesters[it]?.requestFocus() }
        focusId = null
    }

    if (document.items.isNotEmpty()) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            document.items.forEach { item ->
                var field by remember(item.id) {
                    mutableStateOf(TextFieldValue(item.text, TextRange(item.text.length)))
                }
                LaunchedEffect(item.text) {
                    if (field.text != item.text) {
                        field = TextFieldValue(item.text, TextRange(item.text.length))
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.isChecklistItem) {
                        Checkbox(
                            checked = item.checked,
                            onCheckedChange = {
                                onDocumentChange(TaskListEditorEngine.toggle(document, item.id))
                            },
                        )
                    }
                    BasicTextField(
                        value = field,
                        onValueChange = { next ->
                            field = next
                            onDocumentChange(TaskListEditorEngine.updateText(document, item.id, next.text))
                        },
                        modifier = Modifier.weight(1f)
                            .then(requesters[item.id]?.let { Modifier.focusRequester(it) } ?: Modifier)
                            .onKeyEvent { event ->
                                if (event.type == KeyEventType.KeyUp && event.key == Key.Backspace && field.selection.start == 0) {
                                    val result = TaskListEditorEngine.backspace(document, item.id, field.selection.start)
                                    if (result.document != document) onDocumentChange(result.document)
                                    result.exitChecklist || result.document != document
                                } else {
                                    false
                                }
                            },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = {
                                val result = TaskListEditorEngine.enter(document, item.id)
                                onDocumentChange(result.document)
                                focusId = result.focusTaskId
                            },
                        ),
                        decorationBox = { inner ->
                            if (field.text.isEmpty()) {
                                Text(
                                    if (item.isChecklistItem) "Task" else "Paragraph",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                            inner()
                        },
                    )
                }
            }
        }
    }
}
