package de.maucon.mauconframework.command.cancellable

/** A cancellable operation. */
interface Cancellable {
    /** Returns whether this operation is cancelled. */
    fun isCancelled(): Boolean

    /** Sets the cancelled state. */
    fun setCancelled(cancel: Boolean)
}
