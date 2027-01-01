package de.maucon.mauconframework.query.service

import de.maucon.mauconframework.di.data.ComponentDefinition

internal data class QueryHandlerInfo(
    val componentDefinition: ComponentDefinition,
    val methodName: String,
    val queryType: Class<*>,
    val registerHandler: () -> Unit,
)
