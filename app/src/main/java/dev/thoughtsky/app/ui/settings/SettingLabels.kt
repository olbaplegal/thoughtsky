package dev.thoughtsky.app.ui.settings

import dev.thoughtsky.app.domain.OpenAtStart
import dev.thoughtsky.app.domain.TitleCheck
import dev.thoughtsky.app.R
import dev.thoughtsky.app.domain.Adjustment
import dev.thoughtsky.app.domain.NewNoteStart
import dev.thoughtsky.app.domain.RelockAfter
import dev.thoughtsky.app.domain.TextFont
import dev.thoughtsky.app.domain.ThemeId
import dev.thoughtsky.app.ui.Txt

/** Name of each option of "Criar novas notas com" (GER-07 AC 1). */
val NewNoteStart.label: Txt
    get() = Txt.res(
        when (this) {
            NewNoteStart.DATE -> R.string.new_note_date
            NewNoteStart.DATE_ISO -> R.string.new_note_date_iso
            NewNoteStart.DATE_TIME -> R.string.new_note_date_time
            NewNoteStart.DATE_TIME_ISO -> R.string.new_note_date_time_iso
            NewNoteStart.EMPTY -> R.string.new_note_empty
        },
    )

/** Name of each option of "Ao abrir o app" (INI-01). */
val OpenAtStart.label: Txt
    get() = Txt.res(
        when (this) {
            OpenAtStart.LIST -> R.string.open_at_start_list
            OpenAtStart.LAST_NOTE -> R.string.open_at_start_last_note
            OpenAtStart.NEW_NOTE -> R.string.open_at_start_new_note
        },
    )

/** Name of each option of "Avisar sobre título" (TITULO-01 AC 4). */
val TitleCheck.label: Txt
    get() = Txt.res(
        when (this) {
            TitleCheck.ON_LEAVE -> R.string.title_check_on_leave
            TitleCheck.WHILE_TYPING -> R.string.title_check_while_typing
        },
    )

/** Name of each font; Literata and Inter are names, the same in every language. */
val TextFont.label: Txt
    get() = when (this) {
        TextFont.LITERATA -> Txt.raw("Literata")
        TextFont.INTER -> Txt.raw("Inter")
        TextFont.SYSTEM_SANS -> Txt.res(R.string.font_system_sans)
        TextFont.SYSTEM_SERIF -> Txt.res(R.string.font_system_serif)
        TextFont.SYSTEM_MONO -> Txt.res(R.string.font_system_mono)
    }

val ThemeId.label: Txt
    get() = Txt.res(
        when (this) {
            ThemeId.PAPEL -> R.string.theme_papel
            ThemeId.NOITE -> R.string.theme_noite
            ThemeId.ARDOSIA -> R.string.theme_ardosia
            ThemeId.ALTO_CONTRASTE -> R.string.theme_alto_contraste
        },
    )

val RelockAfter.label: Txt
    get() = Txt.res(
        when (this) {
            RelockAfter.IMMEDIATELY -> R.string.relock_immediately
            RelockAfter.ONE_MINUTE -> R.string.relock_one_minute
            RelockAfter.FIVE_MINUTES -> R.string.relock_five_minutes
            RelockAfter.FIFTEEN_MINUTES -> R.string.relock_fifteen_minutes
        },
    )

/** Name of each − + adjustment of Tipografia. */
val Adjustment.label: Txt
    get() = Txt.res(
        when (this) {
            Adjustment.FONT_SIZE -> R.string.font_size
            Adjustment.LINE_HEIGHT -> R.string.line_height
            Adjustment.MARGIN -> R.string.margins
        },
    )
