package dev.thouthsky.app.ui.editor

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

const val ATTACH_PANEL_TAG = "attach_panel"

/** Card above the bar opened by "Anexar"; its items (Imagem, Câmera, Arquivo) come with the picker. */
@Composable
fun AttachPanel() {
    PanelCard(Modifier.testTag(ATTACH_PANEL_TAG)) {
        Spacer(Modifier.height(48.dp))
    }
}
