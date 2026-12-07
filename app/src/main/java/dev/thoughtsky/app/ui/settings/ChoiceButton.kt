package dev.thoughtsky.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.thoughtsky.app.ui.theme.ThoughtskyIcons
import dev.thoughtsky.app.ui.theme.ThoughtskyTheme

/** A setting's name and, below it, what it does. */
@Composable
fun Heading(title: String, description: String) {
    val colors = ThoughtskyTheme.colors
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.text)
        Text(description, fontSize = 13.sp, color = colors.secondary, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Rounded full-width button of a setting, like the ones of the Obsidian "Sobre". */
@Composable
fun PillButton(modifier: Modifier, onClick: () -> Unit, centered: Boolean = false, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(ThoughtskyTheme.colors.background)
            .clickable(role = Role.Button, onClick = onClick)
            .then(modifier)
            .padding(horizontal = 18.dp),
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * A button with the [selected] option and ⇕; tapping it opens the list of [options], with the selected
 * one marked. Choosing one closes the list and calls [onChoose]; tapping outside closes it unchanged.
 */
@Composable
fun <T> ChoiceButton(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onChoose: (T) -> Unit,
    buttonTag: String,
    optionTag: (T) -> String,
    /** The font each option's name is written in (null: the app's); a font's name in its own font. */
    fontFamily: (T) -> FontFamily? = { null },
) {
    val colors = ThoughtskyTheme.colors
    var open by remember { mutableStateOf(false) }
    PillButton(Modifier.testTag(buttonTag), onClick = { open = true }) {
        Text(label(selected), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.text, fontFamily = fontFamily(selected), modifier = Modifier.weight(1f))
        Icon(ThoughtskyIcons.ChevronUpDown, contentDescription = null, tint = colors.secondary, modifier = Modifier.size(16.dp))
    }
    if (!open) return
    Dialog(onDismissRequest = { open = false }) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surface).padding(vertical = 8.dp)) {
            options.forEachIndexed { index, option ->
                if (index > 0) GroupDivider()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(selected = option == selected, role = Role.RadioButton, onClick = {
                            open = false
                            onChoose(option)
                        })
                        .testTag(optionTag(option))
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label(option), fontSize = 17.sp, color = colors.text, fontFamily = fontFamily(option), modifier = Modifier.weight(1f))
                    RadioButton(
                        selected = option == selected,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(selectedColor = colors.accent, unselectedColor = colors.secondary),
                    )
                }
            }
        }
    }
}
