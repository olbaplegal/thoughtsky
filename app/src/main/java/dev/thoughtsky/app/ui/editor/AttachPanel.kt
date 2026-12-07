package dev.thoughtsky.app.ui.editor

import dev.thoughtsky.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.thoughtsky.app.platform.AttachmentSource
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

const val ATTACH_PANEL_TAG = "attach_panel"

/** Items of the attach card, in order, with their names. */
val ATTACH_ITEMS = listOf(
    AttachmentSource.IMAGE to R.string.attach_image,
    AttachmentSource.CAMERA to R.string.attach_camera,
    AttachmentSource.FILE to R.string.attach_file,
)

/** Card above the bar opened by "Anexar": gallery, camera or any file. */
@Composable
fun AttachPanel(onChoose: (AttachmentSource) -> Unit) {
    val tint = ThoughtskyTheme.colors.text
    PanelCard(Modifier.testTag(ATTACH_PANEL_TAG)) {
        Row(Modifier.fillMaxWidth()) {
            ATTACH_ITEMS.forEach { (source, name) ->
                val icon = when (source) {
                    AttachmentSource.IMAGE -> ThoughtskyIcons.Image
                    AttachmentSource.CAMERA -> ThoughtskyIcons.Camera
                    AttachmentSource.FILE -> ThoughtskyIcons.Document
                }
                PanelItem(stringResource(name), Modifier.weight(1f), onClick = { onChoose(source) }) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
