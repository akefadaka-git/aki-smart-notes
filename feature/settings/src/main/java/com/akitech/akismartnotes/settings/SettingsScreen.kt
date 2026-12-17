package com.akitech.akismartnotes.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.akitech.akismartnotes.designsystem.AkiPageHeader
import com.akitech.akismartnotes.designsystem.AkiSectionCard
import com.akitech.akismartnotes.designsystem.AkiSettingRow

@Composable
fun SettingsScreen(contentPadding: PaddingValues = PaddingValues(0.dp)) {
    Column(
        Modifier.fillMaxSize().padding(contentPadding).verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AkiPageHeader(
            title = "Settings & configuration",
            subtitle = "Control your writing environment, local data and privacy.",
            eyebrow = "AKI SMART NOTES",
        )
        AkiSectionCard(title = "Appearance", subtitle = "A consistent interface across every workspace.") {
            AkiSettingRow("Color theme", "Light and dark palettes follow your device theme.", "System")
            Spacer(Modifier.height(4.dp))
            AkiSettingRow("Design system", "Unified headers, cards, dialogs, spacing and typography.", "Active")
        }
        AkiSectionCard(title = "Editor", subtitle = "Structured editing, not Markdown-only preview.") {
            AkiSettingRow("Rich-text editing", "Formatting, headings, links, lists and block quotes.", "Enabled")
            AkiSettingRow("Tables", "Editable cells, rows, columns, headers and table history.", "Enabled")
            AkiSettingRow("Checklists", "Editable task blocks with persistent checked state.", "Enabled")
            AkiSettingRow("Undo and redo", "Formatting-aware editor history.", "Enabled")
            AkiSettingRow("Autosave", "Local autosave with a 700 ms quiet period.", "Enabled")
        }
        AkiSectionCard(title = "Privacy & security", subtitle = "Private content remains local unless you explicitly choose otherwise.") {
            AkiSettingRow("Local storage", "Notes and attachments are stored on this device.", "On-device")
            AkiSettingRow("Secure Vault", "Separate notes and attachments use AES-GCM encryption with an Android Keystore-wrapped data key and strong biometric/device authentication. Key-invalidation recovery is not yet available.", "Vault tab")
            AkiSettingRow("Cloud AI", "No note or attachment is sent to a cloud AI service automatically.", "Off")
            AkiSettingRow("Cloud sync", "No cloud synchronization is connected in this build.", "Not connected")
        }
        AkiSectionCard(title = "Storage & configuration") {
            AkiSettingRow("Attachment storage", "App-private files with content-URI access controls.", "Private")
            AkiSettingRow("Document format", "Versioned structured JSON with Markdown retained for compatibility.", "Versioned")
            AkiSettingRow("Language", "English and Amharic product direction; localization work continues.", "EN / አማ")
        }
        AkiSectionCard(title = "About") {
            AkiSettingRow("Product", "AKI SMART NOTES", "0.1.0")
            AkiSettingRow("Publisher", "Aki Tech PLC")
        }
    }
}
