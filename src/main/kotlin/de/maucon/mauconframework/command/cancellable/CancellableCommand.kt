package de.maucon.mauconframework.command.cancellable

/** Base class for commands that can be cancelled. */
abstract class CancellableCommand : Cancellable {
    private var isCancelled = false

    override fun isCancelled() = isCancelled

    override fun setCancelled(cancel: Boolean) {
        isCancelled = cancel
    }

    /** Cancels this command. */
    fun cancel() {
        isCancelled = true
    }
}