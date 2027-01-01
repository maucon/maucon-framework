package de.maucon.mauconframework.query.exception

import de.maucon.mauconframework.di.exception.MauConFrameworkException

class InvalidQueryHandlerReturnTypeException(
    message: String,
    cause: Throwable? = null
) : MauConFrameworkException(message, cause)
