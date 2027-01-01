package de.maucon.mauconframework.query.service

import de.maucon.mauconframework.query.Query
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.TypeVariable
import java.lang.reflect.WildcardType

internal object QueryResultTypeResolver {
    fun resolve(queryType: Type): Class<*>? {
        val result = findQueryResultType(queryType, emptyMap())
        return when (result) {
            is Class<*> -> boxed(result)
            is ParameterizedType -> (result.rawType as? Class<*>)?.let(::boxed)
            else -> null
        }
    }

    fun boxed(type: Class<*>): Class<*> = when (type) {
        Boolean::class.java -> Boolean::class.javaObjectType
        Byte::class.java -> Byte::class.javaObjectType
        Char::class.java -> Char::class.javaObjectType
        Short::class.java -> Short::class.javaObjectType
        Int::class.java -> Int::class.javaObjectType
        Long::class.java -> Long::class.javaObjectType
        Float::class.java -> Float::class.javaObjectType
        Double::class.java -> Double::class.javaObjectType
        else -> type
    }

    private fun findQueryResultType(
        type: Type,
        substitutions: Map<TypeVariable<*>, Type>
    ): Type? = when (val resolved = resolve(type, substitutions)) {
        is ParameterizedType -> {
            val raw = resolved.rawType as? Class<*> ?: return null
            if (raw == Query::class.java) {
                resolved.actualTypeArguments.firstOrNull()?.let { resolve(it, substitutions) }
            } else {
                val arguments = resolved.actualTypeArguments.map { resolve(it, substitutions) }
                val next: Map<TypeVariable<*>, Type> = raw.typeParameters.zip(arguments)
                    .associate { (parameter, argument) -> parameter as TypeVariable<*> to argument }
                (listOfNotNull(raw.genericSuperclass) + raw.genericInterfaces)
                    .firstNotNullOfOrNull { findQueryResultType(it, next) }
            }
        }
        is Class<*> -> {
            if (resolved == Query::class.java) return null
            (listOfNotNull(resolved.genericSuperclass) + resolved.genericInterfaces)
                .firstNotNullOfOrNull { findQueryResultType(it, emptyMap()) }
        }
        else -> null
    }

    private fun resolve(type: Type, substitutions: Map<TypeVariable<*>, Type>): Type = when (type) {
        is TypeVariable<*> -> substitutions[type]?.let { resolve(it, substitutions) } ?: type
        is WildcardType -> type.upperBounds.firstOrNull()?.let { resolve(it, substitutions) } ?: type
        else -> type
    }
}
