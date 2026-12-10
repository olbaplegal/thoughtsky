package dev.thoughtsky.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsTest {

    private val defaults = Settings()

    /** Valid stored values (all different from the defaults), with [key] replaced by [value]. */
    private fun storedWith(key: String, value: Any?): Map<String, Any?> = changed.toRaw() + (key to value)

    private val changed = Settings(
        titleIcon = TitleIconChoice.H1_TEXT,
        newNoteStart = NewNoteStart.DATE_TIME_ISO,
        hideMarkdown = false,
        autocompleteTags = false,
        autoPairs = false,
        foldHeadings = false,
        isoDates = true,
        moveDoneTasks = true,
        lineNumbers = true,
        font = TextFont.INTER,
        fontSize = 20,
        lineHeight = 1.8f,
        margin = 32,
        theme = ThemeId.ARDOSIA,
        relockAfter = RelockAfter.FIVE_MINUTES,
        lockApp = true,
        noteSort = NoteSort.TITLE,
        tagOrder = TagOrder.RECENT,
        keepTagsOnExport = false,
        importUseFileName = true,
        importAvoidAccidentalTags = true,
        openAtStart = OpenAtStart.LAST_NOTE,
        titleCheck = TitleCheck.WHILE_TYPING,
    )

    // Spec Assumptions: padrões de cada opção ("Ocultar markdown" ligada desde a LIVE-01 AC 6)
    @Test
    fun defaultsAreTheSpecDefaults() {
        assertEquals(TitleIconChoice.THIN_BARS, defaults.titleIcon)
        assertEquals(NewNoteStart.EMPTY, defaults.newNoteStart)
        assertTrue(defaults.hideMarkdown)
        assertTrue(defaults.autocompleteTags)
        // PAR-01: "Pares automáticos" começa ligada
        assertTrue(defaults.autoPairs)
        // DOBRA-01: "Recolher seções" começa ligada
        assertTrue(defaults.foldHeadings)
        assertFalse(defaults.isoDates)
        assertFalse(defaults.moveDoneTasks)
        assertFalse(defaults.lineNumbers)
        assertEquals(TextFont.LITERATA, defaults.font)
        assertEquals(17, defaults.fontSize)
        assertEquals(1.6f, defaults.lineHeight)
        assertEquals(16, defaults.margin)
        assertEquals(ThemeId.PAPEL, defaults.theme)
        assertEquals(RelockAfter.IMMEDIATELY, defaults.relockAfter)
        // APP-LOCK-01: "Bloquear o app" começa desligada
        assertFalse(defaults.lockApp)
        // visual-bear: SORT-01, VIS-06 AC 5, GER-08 AC 6
        assertEquals(NoteSort.MODIFIED, defaults.noteSort)
        assertEquals(TagOrder.TITLE, defaults.tagOrder)
        assertTrue(defaults.keepTagsOnExport)
        // dados IMP-01 AC 7: as duas chaves de importação começam desligadas
        assertFalse(defaults.importUseFileName)
        assertFalse(defaults.importAvoidAccidentalTags)
        // INI-01: "Ao abrir o app" começa em "Mostrar a lista"
        assertEquals(OpenAtStart.LIST, defaults.openAtStart)
        // TITULO-01 AC 4: "Avisar sobre título" começa em "Ao sair da nota"
        assertEquals(TitleCheck.ON_LEAVE, defaults.titleCheck)
    }

    // IMP-01 AC 7: cada chave de importação volta igual depois de guardada
    @Test
    fun importOptionsRoundTrip() {
        assertEquals(true, settingsFrom(Settings(importUseFileName = true).toRaw()).importUseFileName)
        assertEquals(false, settingsFrom(Settings(importUseFileName = true).toRaw()).importAvoidAccidentalTags)
        assertEquals(true, settingsFrom(Settings(importAvoidAccidentalTags = true).toRaw()).importAvoidAccidentalTags)
        assertEquals(false, settingsFrom(Settings(importAvoidAccidentalTags = true).toRaw()).importUseFileName)
    }

    // APP-LOCK-01: "Bloquear o app" volta igual depois de guardada; valor inválido vira desligada
    @Test
    fun lockAppRoundTripsAndMistypedIsOff() {
        assertTrue(settingsFrom(Settings(lockApp = true).toRaw()).lockApp)
        assertEquals(changed.copy(lockApp = false), settingsFrom(storedWith(SettingsKeys.LOCK_APP, "true")))
    }

    // IMP-01 AC 7: valor inválido de cada chave vira o padrão (desligada), só daquela opção
    @Test
    fun mistypedImportUseFileNameIsOff() {
        assertEquals(changed.copy(importUseFileName = false), settingsFrom(storedWith(SettingsKeys.IMPORT_USE_FILE_NAME, "true")))
    }

    @Test
    fun mistypedImportAvoidAccidentalTagsIsOff() {
        assertEquals(changed.copy(importAvoidAccidentalTags = false), settingsFrom(storedWith(SettingsKeys.IMPORT_AVOID_ACCIDENTAL_TAGS, 1)))
    }

    // ADV-01 AC 3: excluir os dados do aplicativo volta todas as opções ao padrão
    @Test
    fun resetReturnsEveryOptionToDefault() {
        assertEquals(Settings(), changed.reset())
        assertEquals(ThemeId.PAPEL, changed.reset().theme)
        assertEquals(TextFont.LITERATA, changed.reset().font)
        assertEquals(Settings(), Settings().reset())
    }

    // GER-07 AC 1: as 5 opções (o título é texto puro, sem Título 1–4), nesta ordem
    @Test
    fun newNoteStartHasTheFiveSpecOptionsInOrder() {
        assertEquals(
            listOf("DATE", "DATE_ISO", "DATE_TIME", "DATE_TIME_ISO", "EMPTY"),
            NewNoteStart.entries.map { it.name },
        )
    }

    // GER-07 AC 10: quem tinha "Texto" fica com Vazio; quem tinha um Título 1–4 também (o título é texto puro)
    @Test
    fun oldTextStartReadsAsEmpty() {
        assertEquals(changed.copy(newNoteStart = NewNoteStart.EMPTY), settingsFrom(storedWith(SettingsKeys.NEW_NOTE_START, "TEXT")))
    }

    @Test
    fun oldTitleStartsReadAsEmpty() {
        listOf("HEADING1", "H1", "H2", "H3", "H4").forEach { old ->
            assertEquals(old, changed.copy(newNoteStart = NewNoteStart.EMPTY), settingsFrom(storedWith(SettingsKeys.NEW_NOTE_START, old)))
        }
    }

    @Test
    fun eachNewNoteStartRoundTrips() {
        NewNoteStart.entries.forEach { start ->
            assertEquals(start, settingsFrom(Settings(newNoteStart = start).toRaw()).newNoteStart)
        }
    }

    // TITULO-01 AC 4: cada opção de "Avisar sobre título" volta igual; um valor desconhecido vira "Ao sair da nota"
    @Test
    fun titleCheckRoundTripsAndUnknownIsOnLeave() {
        TitleCheck.entries.forEach { assertEquals(it, settingsFrom(Settings(titleCheck = it).toRaw()).titleCheck) }
        assertEquals(changed.copy(titleCheck = TitleCheck.ON_LEAVE), settingsFrom(storedWith(SettingsKeys.TITLE_CHECK, "X")))
    }

    // INI-01: cada opção de "Ao abrir o app" volta igual; um valor desconhecido vira "Mostrar a lista"
    @Test
    fun openAtStartRoundTripsAndUnknownIsList() {
        OpenAtStart.entries.forEach { assertEquals(it, settingsFrom(Settings(openAtStart = it).toRaw()).openAtStart) }
        assertEquals(changed.copy(openAtStart = OpenAtStart.LIST), settingsFrom(storedWith(SettingsKeys.OPEN_AT_START, "X")))
    }

    @Test
    fun mistypedNewNoteStartIsDefault() {
        assertEquals(changed.copy(newNoteStart = NewNoteStart.EMPTY), settingsFrom(storedWith(SettingsKeys.NEW_NOTE_START, 1)))
    }

    // SORT-01 edge case: ordem guardada inválida → "Data de modificação"
    @Test
    fun unknownNoteSortIsModified() {
        assertEquals(changed.copy(noteSort = NoteSort.MODIFIED), settingsFrom(storedWith(SettingsKeys.NOTE_SORT, "SIZE")))
    }

    @Test
    fun mistypedNoteSortIsModified() {
        assertEquals(changed.copy(noteSort = NoteSort.MODIFIED), settingsFrom(storedWith(SettingsKeys.NOTE_SORT, 2)))
    }

    @Test
    fun unknownTagOrderIsTitle() {
        assertEquals(changed.copy(tagOrder = TagOrder.TITLE), settingsFrom(storedWith(SettingsKeys.TAG_ORDER, "ALPHA")))
    }

    @Test
    fun mistypedKeepTagsOnExportIsOn() {
        assertEquals(changed.copy(keepTagsOnExport = true), settingsFrom(storedWith(SettingsKeys.KEEP_TAGS_ON_EXPORT, "false")))
    }

    // ANX-07 AC 5: um addTagsAt salvo por uma versão antiga é lido sem erro e ignorado
    @Test
    fun oldAddTagsAtValueIsIgnored() {
        assertEquals(changed, settingsFrom(storedWith("addTagsAt", "END")))
        assertFalse(changed.toRaw().containsKey("addTagsAt"))
    }

    // SORT-01 AC 6, VIS-06 AC 6, GER-07..09 AC 10: cada valor novo volta igual
    @Test
    fun eachNewChoiceRoundTrips() {
        NoteSort.entries.forEach { assertEquals(it, settingsFrom(Settings(noteSort = it).toRaw()).noteSort) }
        TagOrder.entries.forEach { assertEquals(it, settingsFrom(Settings(tagOrder = it).toRaw()).tagOrder) }
        assertEquals(false, settingsFrom(Settings(keepTagsOnExport = false).toRaw()).keepTagsOnExport)
    }

    // Spec Assumptions: listas de opções, rótulos e tempos de rebloqueio
    @Test
    fun choicesHaveTheSpecLabelsInOrder() {
        assertEquals(listOf(0L, 60_000L, 300_000L, 900_000L), RelockAfter.entries.map { it.millis })
    }

    // CFG-02 AC 6: o que é guardado volta igual
    @Test
    fun rawRoundTripKeepsEveryValue() {
        assertEquals(changed, settingsFrom(changed.toRaw()))
        assertEquals(defaults, settingsFrom(defaults.toRaw()))
    }

    // CFG-02 AC 7: nada guardado → padrões
    @Test
    fun emptyRawIsDefaults() {
        assertEquals(defaults, settingsFrom(emptyMap()))
    }

    @Test
    fun unknownKeysAreIgnored() {
        assertEquals(changed, settingsFrom(changed.toRaw() + ("removida" to 3)))
    }

    // CFG-02 AC 7: cada valor inválido vira o padrão só daquela opção (os outros continuam)

    @Test
    fun unknownTitleIconIsDefault() {
        assertEquals(changed.copy(titleIcon = TitleIconChoice.THIN_BARS), settingsFrom(storedWith(SettingsKeys.TITLE_ICON, "H2")))
    }

    @Test
    fun unknownNewNoteStartIsDefault() {
        assertEquals(changed.copy(newNoteStart = NewNoteStart.EMPTY), settingsFrom(storedWith(SettingsKeys.NEW_NOTE_START, "heading1")))
    }

    @Test
    fun mistypedHideMarkdownIsDefault() {
        assertEquals(changed.copy(hideMarkdown = true), settingsFrom(storedWith(SettingsKeys.HIDE_MARKDOWN, "false")))
    }

    @Test
    fun mistypedAutocompleteTagsIsDefault() {
        assertEquals(changed.copy(autocompleteTags = true), settingsFrom(storedWith(SettingsKeys.AUTOCOMPLETE_TAGS, 0)))
    }

    @Test
    fun mistypedIsoDatesIsDefault() {
        assertEquals(changed.copy(isoDates = false), settingsFrom(storedWith(SettingsKeys.ISO_DATES, null)))
    }

    @Test
    fun mistypedMoveDoneTasksIsDefault() {
        assertEquals(changed.copy(moveDoneTasks = false), settingsFrom(storedWith(SettingsKeys.MOVE_DONE_TASKS, 1)))
    }

    // LIN-01 AC 1: "Mostrar números das linhas" is stored; a mistyped value is the default (off)
    @Test
    fun mistypedLineNumbersIsDefault() {
        assertEquals(true, changed.toRaw()[SettingsKeys.LINE_NUMBERS])
        assertEquals(changed.copy(lineNumbers = false), settingsFrom(storedWith(SettingsKeys.LINE_NUMBERS, "sim")))
    }

    @Test
    fun unknownFontIsDefault() {
        assertEquals(changed.copy(font = TextFont.LITERATA), settingsFrom(storedWith(SettingsKeys.FONT, "COMIC")))
    }

    @Test
    fun fontSizeAboveLimitIsDefault() {
        assertEquals(changed.copy(fontSize = 17), settingsFrom(storedWith(SettingsKeys.FONT_SIZE, 25)))
    }

    @Test
    fun fontSizeBelowLimitIsDefault() {
        assertEquals(changed.copy(fontSize = 17), settingsFrom(storedWith(SettingsKeys.FONT_SIZE, 11)))
    }

    @Test
    fun fontSizeAtLimitsIsKept() {
        assertEquals(12, settingsFrom(storedWith(SettingsKeys.FONT_SIZE, 12)).fontSize)
        assertEquals(24, settingsFrom(storedWith(SettingsKeys.FONT_SIZE, 24)).fontSize)
    }

    @Test
    fun mistypedFontSizeIsDefault() {
        assertEquals(changed.copy(fontSize = 17), settingsFrom(storedWith(SettingsKeys.FONT_SIZE, "20")))
    }

    @Test
    fun lineHeightAboveLimitIsDefault() {
        assertEquals(changed.copy(lineHeight = 1.6f), settingsFrom(storedWith(SettingsKeys.LINE_HEIGHT, 2.1f)))
    }

    @Test
    fun lineHeightBelowLimitIsDefault() {
        assertEquals(changed.copy(lineHeight = 1.6f), settingsFrom(storedWith(SettingsKeys.LINE_HEIGHT, 1.1f)))
    }

    @Test
    fun lineHeightOffStepIsDefault() {
        assertEquals(changed.copy(lineHeight = 1.6f), settingsFrom(storedWith(SettingsKeys.LINE_HEIGHT, 1.65f)))
    }

    @Test
    fun lineHeightAtLimitsIsKept() {
        assertEquals(1.2f, settingsFrom(storedWith(SettingsKeys.LINE_HEIGHT, 1.2f)).lineHeight)
        assertEquals(2.0f, settingsFrom(storedWith(SettingsKeys.LINE_HEIGHT, 2.0f)).lineHeight)
    }

    @Test
    fun mistypedLineHeightIsDefault() {
        assertEquals(changed.copy(lineHeight = 1.6f), settingsFrom(storedWith(SettingsKeys.LINE_HEIGHT, "1.8")))
    }

    @Test
    fun marginAboveLimitIsDefault() {
        assertEquals(changed.copy(margin = 16), settingsFrom(storedWith(SettingsKeys.MARGIN, 52)))
    }

    @Test
    fun marginBelowLimitIsDefault() {
        assertEquals(changed.copy(margin = 16), settingsFrom(storedWith(SettingsKeys.MARGIN, 4)))
    }

    @Test
    fun marginOffStepIsDefault() {
        assertEquals(changed.copy(margin = 16), settingsFrom(storedWith(SettingsKeys.MARGIN, 30)))
    }

    @Test
    fun marginAtLimitsIsKept() {
        assertEquals(8, settingsFrom(storedWith(SettingsKeys.MARGIN, 8)).margin)
        assertEquals(48, settingsFrom(storedWith(SettingsKeys.MARGIN, 48)).margin)
    }

    @Test
    fun mistypedMarginIsDefault() {
        assertEquals(changed.copy(margin = 16), settingsFrom(storedWith(SettingsKeys.MARGIN, 32L)))
    }

    // TEMA-02 AC 2: tema inválido → Papel
    @Test
    fun unknownThemeIsPapel() {
        assertEquals(changed.copy(theme = ThemeId.PAPEL), settingsFrom(storedWith(SettingsKeys.THEME, "SEPIA")))
    }

    @Test
    fun mistypedThemeIsPapel() {
        assertEquals(changed.copy(theme = ThemeId.PAPEL), settingsFrom(storedWith(SettingsKeys.THEME, 2)))
    }

    @Test
    fun missingThemeIsPapel() {
        assertEquals(changed.copy(theme = ThemeId.PAPEL), settingsFrom(changed.toRaw() - SettingsKeys.THEME))
    }

    // AD-005: as chaves antigas "lightTheme"/"darkTheme" são ignoradas → Papel
    @Test
    fun oldLightAndDarkThemeKeysAreIgnored() {
        val old = mapOf("lightTheme" to "ARDOSIA", "darkTheme" to "ALTO_CONTRASTE")
        assertEquals(Settings(), settingsFrom(old))
        assertEquals(ThemeId.PAPEL, settingsFrom(old).theme)
    }

    @Test
    fun eachThemeRoundTrips() {
        ThemeId.entries.forEach { theme ->
            assertEquals(theme, settingsFrom(Settings(theme = theme).toRaw()).theme)
        }
    }

    @Test
    fun unknownRelockAfterIsDefault() {
        assertEquals(
            changed.copy(relockAfter = RelockAfter.IMMEDIATELY),
            settingsFrom(storedWith(SettingsKeys.RELOCK_AFTER, "TEN_MINUTES")),
        )
    }

    // TIP-01 AC 2: passos de 1, 0,1 e 4

    @Test
    fun fontSizeStepsByOne() {
        assertEquals(18, defaults.stepFontSize(1).fontSize)
        assertEquals(16, defaults.stepFontSize(-1).fontSize)
    }

    @Test
    fun lineHeightStepsByATenth() {
        assertEquals(1.7f, defaults.stepLineHeight(1).lineHeight)
        assertEquals(1.5f, defaults.stepLineHeight(-1).lineHeight)
        assertEquals(2.0f, defaults.stepLineHeight(4).lineHeight)
    }

    @Test
    fun marginStepsByFour() {
        assertEquals(20, defaults.stepMargin(1).margin)
        assertEquals(12, defaults.stepMargin(-1).margin)
    }

    // TIP-01 edge case: os passos param nos limites e + / − desabilitam neles

    @Test
    fun fontSizeStopsAtLimits() {
        val max = Settings(fontSize = 24)
        assertEquals(24, max.stepFontSize(1).fontSize)
        assertFalse(max.canIncrease(Adjustment.FONT_SIZE))
        assertTrue(max.canDecrease(Adjustment.FONT_SIZE))
        val min = Settings(fontSize = 12)
        assertEquals(12, min.stepFontSize(-1).fontSize)
        assertFalse(min.canDecrease(Adjustment.FONT_SIZE))
        assertTrue(min.canIncrease(Adjustment.FONT_SIZE))
    }

    @Test
    fun lineHeightStopsAtLimits() {
        val max = Settings(lineHeight = 2.0f)
        assertEquals(2.0f, max.stepLineHeight(1).lineHeight)
        assertFalse(max.canIncrease(Adjustment.LINE_HEIGHT))
        assertTrue(max.canDecrease(Adjustment.LINE_HEIGHT))
        val min = Settings(lineHeight = 1.2f)
        assertEquals(1.2f, min.stepLineHeight(-1).lineHeight)
        assertFalse(min.canDecrease(Adjustment.LINE_HEIGHT))
        assertTrue(min.canIncrease(Adjustment.LINE_HEIGHT))
    }

    @Test
    fun marginStopsAtLimits() {
        val max = Settings(margin = 48)
        assertEquals(48, max.stepMargin(1).margin)
        assertFalse(max.canIncrease(Adjustment.MARGIN))
        assertTrue(max.canDecrease(Adjustment.MARGIN))
        val min = Settings(margin = 8)
        assertEquals(8, min.stepMargin(-1).margin)
        assertFalse(min.canDecrease(Adjustment.MARGIN))
        assertTrue(min.canIncrease(Adjustment.MARGIN))
    }

    @Test
    fun defaultsCanGoBothWays() {
        for (a in Adjustment.entries) {
            assertTrue(defaults.canIncrease(a))
            assertTrue(defaults.canDecrease(a))
        }
    }

    // Stepping many times from the default stays on exact tenths (no float drift)
    @Test
    fun lineHeightStepsLandOnExactTenths() {
        var s = Settings(lineHeight = 1.2f)
        repeat(8) { s = s.stepLineHeight(1) }
        assertEquals(2.0f, s.lineHeight)
        assertEquals(s, settingsFrom(s.toRaw()))
    }
}
