package dev.thoughtsky.app.ui.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thoughtsky.app.R
import dev.thoughtsky.app.domain.NoteTemplate
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme
import dev.thoughtsky.app.ui.trash.ConfirmDialog

const val TEMPLATE_PICKER_TAG = "template_picker"

/** Test tag of the row of the template [name]. */
fun templateRowTag(name: String) = "template:$name"

/**
 * "Novo a partir de modelo" (MOD-02), opened by holding ✎: one row per template ([templates], null while
 * loading); a tap [onChoose]s it, the trash icon asks and then [onDelete]s it (MOD-03).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatePicker(
    templates: List<NoteTemplate>?,
    onChoose: (NoteTemplate) -> Unit,
    onDelete: (NoteTemplate) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ThoughtskyTheme.colors
    var deleting by remember { mutableStateOf<NoteTemplate?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surface, modifier = Modifier.testTag(TEMPLATE_PICKER_TAG)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp).verticalScroll(rememberScrollState())) {
            Text(
                stringResource(R.string.templates_title),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
            )
            if (templates != null && templates.isEmpty()) {
                Text(
                    stringResource(R.string.templates_empty),
                    fontSize = 15.sp,
                    color = colors.secondary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                )
            }
            templates.orEmpty().forEach { template ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable { onChoose(template) }
                        .padding(start = 24.dp, end = 12.dp)
                        .testTag(templateRowTag(template.name)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(ThoughtskyIcons.Document, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(20.dp))
                    Text(template.name, fontSize = 16.sp, color = colors.text, modifier = Modifier.weight(1f).padding(start = 14.dp))
                    IconButton(onClick = { deleting = template }) {
                        Icon(
                            ThoughtskyIcons.Trash,
                            contentDescription = stringResource(R.string.delete_template, template.name),
                            tint = colors.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
    deleting?.let { template ->
        ConfirmDialog(
            title = stringResource(R.string.delete_template_question, template.name),
            text = null,
            confirmLabel = stringResource(R.string.delete_confirm),
            onConfirm = {
                deleting = null
                onDelete(template)
            },
            onDismiss = { deleting = null },
        )
    }
}
