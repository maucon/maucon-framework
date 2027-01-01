package de.maucon.mauconframework.di.exception

/** Thrown when a runtime scope already contains a binding for the same type and qualifier. */
class DuplicateBindingException(
    message: String,
    cause: Throwable? = null
) : MauConFrameworkException(message, cause)
