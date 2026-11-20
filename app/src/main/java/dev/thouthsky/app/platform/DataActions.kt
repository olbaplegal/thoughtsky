package dev.thouthsky.app.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Shown by [ComingSoonDataActions] until the `dados` feature provides the real flows. */
const val COMING_SOON_MESSAGE = "Disponível em breve"

private val NOTHING_PENDING: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()

/**
 * The data flows started from the drawer ⋮ menu (VIS-06 AC 7): "Fazer backup de todas as notas",
 * "Restaurar backup" and "Importar notas". [show] puts a message in the list's snackbar.
 */
interface DataActions {
    fun backup(show: (String) -> Unit)
    fun restore(show: (String) -> Unit)
    fun import(show: (String) -> Unit)

    /** True while a chosen backup waits for the confirmation the UI shows (BKP-02 AC 2). */
    val restorePending: StateFlow<Boolean> get() = NOTHING_PENDING

    /** "Restaurar" of the confirmation: restores the chosen backup. */
    fun confirmRestore(show: (String) -> Unit) {}

    /** "Cancelar" of the confirmation: forgets the chosen backup. */
    fun cancelRestore() {}
}

/** Default until the `dados` feature: every flow only says it is coming soon. */
object ComingSoonDataActions : DataActions {
    override fun backup(show: (String) -> Unit) = show(COMING_SOON_MESSAGE)
    override fun restore(show: (String) -> Unit) = show(COMING_SOON_MESSAGE)
    override fun import(show: (String) -> Unit) = show(COMING_SOON_MESSAGE)
}
