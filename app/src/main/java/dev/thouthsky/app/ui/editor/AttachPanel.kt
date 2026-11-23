package dev.thouthsky.app.ui.editor

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.thouthsky.app.platform.AttachmentSource
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val ATTACH_PANEL_TAG = "attach_panel"
const val ATTACH_FAILED_MESSAGE = "Não foi possível anexar o arquivo"
const val NO_CAMERA_MESSAGE = "Nenhum app de câmera"

/** Items of the attach card, in order, with their names. */
val ATTACH_ITEMS = listOf(
    AttachmentSource.IMAGE to "Imagem",
    AttachmentSource.CAMERA to "Câmera",
    AttachmentSource.FILE to "Arquivo",
)

/** Card above the bar opened by "Anexar": gallery, camera or any file. */
@Composable
fun AttachPanel(onChoose: (AttachmentSource) -> Unit) {
    val tint = ThouthskyTheme.colors.text
    PanelCard(Modifier.testTag(ATTACH_PANEL_TAG)) {
        Row(Modifier.fillMaxWidth()) {
            ATTACH_ITEMS.forEach { (source, name) ->
                val icon = when (source) {
                    AttachmentSource.IMAGE -> ThouthskyIcons.Image
                    AttachmentSource.CAMERA -> ThouthskyIcons.Camera
                    AttachmentSource.FILE -> ThouthskyIcons.Document
                }
                PanelItem(name, Modifier.weight(1f), onClick = { onChoose(source) }) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
