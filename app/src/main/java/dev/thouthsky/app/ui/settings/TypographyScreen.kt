package dev.thouthsky.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thouthsky.app.domain.Adjustment
import dev.thouthsky.app.domain.Settings
import dev.thouthsky.app.domain.TextFont
import dev.thouthsky.app.domain.canDecrease
import dev.thouthsky.app.domain.canIncrease
import dev.thouthsky.app.domain.stepFontSize
import dev.thouthsky.app.domain.stepLineHeight
import dev.thouthsky.app.domain.stepMargin
import dev.thouthsky.app.ui.theme.ThouthskyIcons
import dev.thouthsky.app.ui.theme.ThouthskyTheme
import dev.thouthsky.app.ui.theme.family
import java.util.Locale

const val TYPOGRAPHY_PREVIEW_TAG = "settings:typography:preview"
const val TYPOGRAPHY_PREVIEW_BOX_TAG = "settings:typography:previewBox"
const val RESTORE_DEFAULTS = "Restaurar padrões"

/** Test tag of the current value of [adjustment]. */
fun adjustmentValueTag(adjustment: Adjustment) = "settings:value:${adjustment.name}"

/** Label of each − + adjustment. */
val Adjustment.label: String
    get() = when (this) {
        Adjustment.FONT_SIZE -> "Tamanho da fonte"
        Adjustment.LINE_HEIGHT -> "Altura da linha"
        Adjustment.MARGIN -> "Margens laterais"
    }

/** Content description of the − and + buttons of [adjustment]. */
fun decreaseDescription(adjustment: Adjustment) = "Diminuir ${adjustment.label.lowercase()}"
fun increaseDescription(adjustment: Adjustment) = "Aumentar ${adjustment.label.lowercase()}"

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

/** The value shown for [adjustment]: `17`, `1,6`, `16`. */
// SPEC_DEVIATION: the spec does not define how the values are written; sizes and margins are bare numbers, the line height uses the Brazilian decimal comma.
// Reason: spec-precision gap; matches the spec's own notation (1,2 a 2,0).
fun Settings.display(adjustment: Adjustment): String = when (adjustment) {
    Adjustment.FONT_SIZE -> fontSize.toString()
    Adjustment.LINE_HEIGHT -> String.format(PT_BR, "%.1f", lineHeight)
    Adjustment.MARGIN -> margin.toString()
}

private fun Settings.step(adjustment: Adjustment, steps: Int) = when (adjustment) {
    Adjustment.FONT_SIZE -> stepFontSize(steps)
    Adjustment.LINE_HEIGHT -> stepLineHeight(steps)
    Adjustment.MARGIN -> stepMargin(steps)
}

/** Text of the preview, long enough to wrap so the line height shows. */
const val TYPOGRAPHY_PREVIEW_TEXT =
    "O vento passa pela janela aberta e leva as folhas soltas. Uma nota guarda a ideia antes que ela vá embora."

/**
 * "Tipografia": the note font (each name in its own font), size, line height and margins with
 * − and + that stop at the limits, a live preview and "Restaurar padrões" (photo 7).
 */
@Composable
fun TypographyScreen(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = ThouthskyTheme.colors
    SettingsScaffold(SettingsSection.TYPOGRAPHY.title, onBack, onClose) {
        SettingsGroup(TEXT_FONT_LABEL) {
            TextFont.entries.forEachIndexed { index, font ->
                if (index > 0) GroupDivider()
                ChoiceRow(font.label, settings.font == font, { onUpdate { it.copy(font = font) } }, fontFamily = font.family())
            }
        }
        SettingsGroup("Tamanho e espaçamento") {
            Adjustment.entries.forEachIndexed { index, adjustment ->
                if (index > 0) GroupDivider()
                AdjustmentRow(
                    adjustment,
                    settings.display(adjustment),
                    canDecrease = settings.canDecrease(adjustment),
                    canIncrease = settings.canIncrease(adjustment),
                    onStep = { steps -> onUpdate { it.step(adjustment, steps) } },
                )
            }
        }
        SettingsGroup("Prévia") {
            Box(Modifier.fillMaxWidth().background(colors.background).testTag(TYPOGRAPHY_PREVIEW_BOX_TAG).padding(vertical = 16.dp)) {
                Text(
                    TYPOGRAPHY_PREVIEW_TEXT,
                    color = colors.text,
                    fontFamily = settings.font.family(),
                    fontSize = settings.fontSize.sp,
                    lineHeight = (settings.fontSize * settings.lineHeight).sp,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = settings.margin.dp).testTag(TYPOGRAPHY_PREVIEW_TAG),
                )
            }
        }
        SettingsGroup {
            Text(
                RESTORE_DEFAULTS,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colors.accent,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .findable(RESTORE_DEFAULTS)
                    .clickable {
                        onUpdate {
                            val d = Settings()
                            it.copy(font = d.font, fontSize = d.fontSize, lineHeight = d.lineHeight, margin = d.margin)
                        }
                    }
                    .padding(vertical = 16.dp),
            )
        }
    }
}

@Composable
private fun AdjustmentRow(
    adjustment: Adjustment,
    value: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onStep: (Int) -> Unit,
) {
    val colors = ThouthskyTheme.colors
    Row(
        Modifier.fillMaxWidth().findable(adjustment.label).heightIn(min = 56.dp).padding(start = 16.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(adjustment.label, fontSize = 15.sp, color = colors.text, modifier = Modifier.weight(1f))
        StepButton(ThouthskyIcons.Minus, decreaseDescription(adjustment), canDecrease) { onStep(-1) }
        Text(
            value,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.text,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 44.dp).testTag(adjustmentValueTag(adjustment)),
        )
        StepButton(ThouthskyIcons.Plus, increaseDescription(adjustment), canIncrease) { onStep(1) }
    }
}

/** Round − or + button; disabled at the limit. */
@Composable
private fun StepButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = ThouthskyTheme.colors
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(36.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = colors.background,
            contentColor = colors.text,
            disabledContainerColor = colors.background,
            disabledContentColor = colors.syntax,
        ),
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(16.dp))
    }
}
