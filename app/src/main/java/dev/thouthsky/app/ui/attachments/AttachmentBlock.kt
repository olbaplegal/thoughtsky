package dev.thouthsky.app.ui.attachments

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme

const val ATTACHMENT_IMAGE_TAG = "attachment_image:"
const val ATTACHMENT_CARD_TAG = "attachment_card:"
const val ATTACHMENT_MISSING_TAG = "attachment_missing:"
const val MISSING_FILE_LABEL = "Arquivo não encontrado"
const val OPEN_ATTACHMENT_LABEL = "Abrir"
const val REMOVE_ATTACHMENT_LABEL = "Remover da nota"

/** Tallest an image is drawn. */
val MAX_IMAGE_HEIGHT = 400.dp

/** Height of the file card (and of the "not found" card). */
val ATTACHMENT_CARD_HEIGHT = 56.dp

/** Height of the block of [kind] drawn [width] wide: the image keeps its proportion up to 400dp; a card is 56dp. */
fun attachmentBlockHeight(kind: AttachmentKind, width: Dp): Dp = when (kind) {
    is AttachmentKind.Image -> minOf(width * (kind.height.toFloat() / kind.width), MAX_IMAGE_HEIGHT)
    else -> ATTACHMENT_CARD_HEIGHT
}

/**
 * An attachment drawn in the note: the image (as wide as the space, its proportion kept, at most 400dp
 * high, centered), the file card (clip and [name]) or the "Arquivo não encontrado" card.
 * A tap calls [onOpen] (never on the "not found" card). A long press opens a menu with "Abrir" and
 * "Remover da nota", only when [onRemove] is given. [bitmap] decodes the image at the given width in px;
 * an image it cannot decode is drawn as the file card.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AttachmentBlock(
    kind: AttachmentKind,
    name: String,
    bitmap: suspend (targetWidthPx: Int) -> ImageBitmap?,
    onOpen: (() -> Unit)?,
    onRemove: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val missing = kind == AttachmentKind.Missing
    val gestures = Modifier.combinedClickable(
        onClick = { if (!missing) onOpen?.invoke() },
        onLongClick = if (onRemove != null) ({ menuOpen = true }) else null,
    )
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = maxWidth
        val widthPx = with(LocalDensity.current) { width.roundToPx() }
        val image by produceState<ImageState>(ImageState.Loading, kind, name, widthPx) {
            value = if (kind is AttachmentKind.Image) bitmap(widthPx)?.let(ImageState::Ready) ?: ImageState.Failed else ImageState.Failed
        }
        val current = image
        when {
            missing -> Card(name, MISSING_FILE_LABEL, gestures.testTag(ATTACHMENT_MISSING_TAG + name))
            kind is AttachmentKind.Image && current !is ImageState.Failed -> Box(
                gestures.fillMaxWidth().height(attachmentBlockHeight(kind, width)).testTag(ATTACHMENT_IMAGE_TAG + name),
                contentAlignment = Alignment.Center,
            ) {
                if (current is ImageState.Ready) {
                    Image(current.bitmap, contentDescription = name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                }
            }
            else -> Card(name, null, gestures.testTag(ATTACHMENT_CARD_TAG + name))
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = ThouthskyTheme.colors.surface) {
            if (!missing) MenuItem(OPEN_ATTACHMENT_LABEL) { menuOpen = false; onOpen?.invoke() }
            MenuItem(REMOVE_ATTACHMENT_LABEL) { menuOpen = false; onRemove?.invoke() }
        }
    }
}

private sealed interface ImageState {
    data object Loading : ImageState
    data object Failed : ImageState
    data class Ready(val bitmap: ImageBitmap) : ImageState
}

@Composable
private fun MenuItem(label: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(label, fontSize = 15.sp, color = ThouthskyTheme.colors.text) }, onClick = onClick)
}

/** The 56dp card: clip icon and [name], with [label] above it ("Arquivo não encontrado") when given. */
@Composable
private fun Card(name: String, label: String?, modifier: Modifier) {
    val colors = ThouthskyTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(ATTACHMENT_CARD_HEIGHT)
            .background(colors.surface, shape)
            .border(1.dp, colors.divider, shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(ThouthskyIcons.Paperclip, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(20.dp))
        Column {
            if (label != null) Text(label, color = colors.secondary, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 1)
            Text(name, color = colors.text, fontSize = 15.sp, lineHeight = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
