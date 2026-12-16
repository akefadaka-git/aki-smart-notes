package com.akitech.akismartnotes.editor

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.akitech.akismartnotes.core.domain.model.NoteAttachment

@Composable
internal fun MarkdownPreview(body: String, attachments: List<NoteAttachment>, onToggleChecklist: (Int, Boolean) -> Unit) {
    val lines = body.lines()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        var index = 0
        while (index < lines.size) {
            val line = lines[index]
            when {
                line.trim().startsWith("|") -> {
                    val rows = mutableListOf<List<String>>()
                    while (index < lines.size && lines[index].trim().startsWith("|")) {
                        val cells = lines[index].trim().trim('|').split("|").map { it.trim() }
                        if (!cells.all { it.matches(Regex("[: -]+")) }) rows += cells
                        index++
                    }
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(8.dp)) {
                            rows.forEachIndexed { rowIndex, cells ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    cells.forEach { cell ->
                                        Text(inlineMarkdown(cell), modifier = Modifier.weight(1f), fontWeight = if (rowIndex == 0) FontWeight.Bold else FontWeight.Normal)
                                    }
                                }
                                if (rowIndex < rows.lastIndex) HorizontalDivider()
                            }
                        }
                    }
                    continue
                }
                line.trimStart().startsWith("- [ ]") || line.trimStart().startsWith("- [x]", true) -> {
                    val checked = line.trimStart().startsWith("- [x]", true)
                    val text = line.trimStart().drop(5).trim()
                    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(checked = checked, onCheckedChange = { onToggleChecklist(index, it) })
                        Text(inlineMarkdown(text), modifier = Modifier.weight(1f),
                            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None)
                    }
                }
                line.startsWith("# ") -> Text(inlineMarkdown(line.drop(2)), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                line.startsWith("## ") -> Text(inlineMarkdown(line.drop(3)), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                line.startsWith("### ") -> Text(inlineMarkdown(line.drop(4)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                line.startsWith("- ") || line.startsWith("* ") -> Row {
                    Text("•  ")
                    Text(inlineMarkdown(line.drop(2)))
                }
                line.matches(Regex("\\d+\\. .*")) -> Row {
                    Text(line.substringBefore(" ") + "  ")
                    Text(inlineMarkdown(line.substringAfter(" ")))
                }
                line.startsWith("![") -> {
                    val id = Regex("attachment:([^)]*)").find(line)?.groupValues?.getOrNull(1)
                    val attachment = attachments.firstOrNull { it.id == id }
                    Text(attachment?.displayName ?: line, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                line.isBlank() -> Spacer(Modifier.height(2.dp))
                else -> Text(inlineMarkdown(line))
            }
            index++
        }
        if (attachments.isNotEmpty()) {
            HorizontalDivider()
            Text("Attached files", style = MaterialTheme.typography.titleSmall)
            attachments.forEach { Text("• ${it.displayName}", style = MaterialTheme.typography.bodySmall) }
        }
    }
}

private fun inlineMarkdown(source: String) = buildAnnotatedString {
    val pattern = Regex("\\*\\*.+?\\*\\*|~~.+?~~|_.+?_")
    var cursor = 0
    pattern.findAll(source).forEach { match ->
        append(source.substring(cursor, match.range.first))
        val raw = match.value
        when {
            raw.startsWith("**") -> pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
            raw.startsWith("~~") -> pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
            else -> pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
        }
        append(raw.removeSurrounding("**").removeSurrounding("~~").removeSurrounding("_"))
        pop()
        cursor = match.range.last + 1
    }
    append(source.substring(cursor))
}
