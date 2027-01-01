package de.maucon.mauconframework.command.cancellable

/** A cancellable operation. */
interface Cancellable {
    /** @return whether this operation is cancelled. */
    fun isCancelled(): Boolean

    /**
     * Sets the cancelled state.
     *
     * @param cancel true to cancel.
     */
    fun setCancelled(cancel: Boolean)
}
