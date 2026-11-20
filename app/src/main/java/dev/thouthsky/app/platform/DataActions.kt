package dev.thouthsky.app.platform

/** Shown by [ComingSoonDataActions] until the `dados` feature provides the real flows. */
const val COMING_SOON_MESSAGE = "Disponível em breve"

/**
 * The data flows started from the drawer ⋮ menu (VIS-06 AC 7): "Fazer backup de todas as notas",
 * "Restaurar backup" and "Importar notas". [show] puts a message in the list's snackbar.
 */
interface DataActions {
    fun backup(show: (String) -> Unit)
    fun restore(show: (String) -> Unit)
    fun import(show: (String) -> Unit)
}

/** Default until the `dados` feature: every flow only says it is coming soon. */
object ComingSoonDataActions : DataActions {
    override fun backup(show: (String) -> Unit) = show(COMING_SOON_MESSAGE)
    override fun restore(show: (String) -> Unit) = show(COMING_SOON_MESSAGE)
    override fun import(show: (String) -> Unit) = show(COMING_SOON_MESSAGE)
}
