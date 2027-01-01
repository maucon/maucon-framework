package de.maucon.mauconframework.query.service

import de.maucon.mauconframework.query.Query
import java.lang.reflect.GenericArrayType
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.TypeVariable
import java.lang.reflect.WildcardType
import kotlin.jvm.kotlin
import kotlin.reflect.KClass
import kotlin.reflect.KType
import kotlin.reflect.KTypeParameter
import kotlin.reflect.KTypeProjection
import kotlin.reflect.KVariance
import kotlin.reflect.full.createType
import kotlin.reflect.full.isSubtypeOf
import kotlin.reflect.full.withNullability

internal object QueryResultTypeResolver {
    fun resolve(queryType: Type): Type? {
        val querySupertype = findQuerySupertype(queryType, emptyMap()) ?: return null
        return (querySupertype as? ParameterizedType)?.actualTypeArguments?.firstOrNull()
    }

    fun resolve(queryType: KType): KType? {
        val querySupertype = findQuerySupertype(queryType, emptyMap()) ?: return null
        return querySupertype.arguments.firstOrNull()?.type
    }

    fun isAssignable(expected: Type, actual: Type): Boolean {
        val expectedType = expected.toKType() ?: return false
        val actualType = actual.toKType() ?: return false
        return runCatching { actualType.isSubtypeOf(expectedType) }.getOrDefault(false)
    }

    fun isAssignable(expected: KType, actual: KType): Boolean =
        runCatching { actual.isSubtypeOf(expected) }.getOrDefault(false)

    private fun findQuerySupertype(
        type: Type,
        substitutions: Map<TypeVariable<*>, Type>
    ): Type? = when (val resolved = substitute(type, substitutions)) {
        is ParameterizedType -> {
            val raw = resolved.rawType as? Class<*> ?: return null
            if (raw == Query::class.java) {
                resolved
            } else {
                val arguments = resolved.actualTypeArguments.map { substitute(it, substitutions) }
                val next: Map<TypeVariable<*>, Type> = raw.typeParameters.zip(arguments)
                    .associate { (parameter, argument) -> parameter as TypeVariable<*> to argument }
                (listOfNotNull(raw.genericSuperclass) + raw.genericInterfaces)
                    .firstNotNullOfOrNull { findQuerySupertype(it, next) }
            }
        }
        is Class<*> -> {
            if (resolved == Query::class.java) return resolved
            (listOfNotNull(resolved.genericSuperclass) + resolved.genericInterfaces)
                .firstNotNullOfOrNull { findQuerySupertype(it, emptyMap()) }
        }
        else -> null
    }

    private fun substitute(type: Type, substitutions: Map<TypeVariable<*>, Type>): Type = when (type) {
        is TypeVariable<*> -> substitutions[type]?.let { substitute(it, substitutions) } ?: type
        is WildcardType -> ResolvedWildcardType(
            type.upperBounds.map { substitute(it, substitutions) }.toTypedArray(),
            type.lowerBounds.map { substitute(it, substitutions) }.toTypedArray()
        )
        is ParameterizedType -> ResolvedParameterizedType(
            type.rawType,
            type.ownerType?.let { substitute(it, substitutions) },
            type.actualTypeArguments.map { substitute(it, substitutions) }.toTypedArray()
        )
        is GenericArrayType -> ResolvedGenericArrayType(substitute(type.genericComponentType, substitutions))
        else -> type
    }

    private fun findQuerySupertype(
        type: KType,
        substitutions: Map<KTypeParameter, KTypeProjection>
    ): KType? {
        val resolved = substitute(type, substitutions) ?: return null
        val kclass = resolved.classifier as? KClass<*> ?: return null
        if (kclass == Query::class) return resolved
        val next = kclass.typeParameters.zip(resolved.arguments).toMap()
        return kclass.supertypes.firstNotNullOfOrNull { findQuerySupertype(it, next) }
    }

    private fun substitute(
        type: KType,
        substitutions: Map<KTypeParameter, KTypeProjection>
    ): KType? {
        val classifier = type.classifier
        if (classifier is KTypeParameter) {
            val replacementType = substitutions[classifier]?.type ?: return null
            return if (type.isMarkedNullable) replacementType.withNullability(true) else replacementType
        }
        val kclass = classifier as? KClass<*> ?: return null
        val arguments = type.arguments.map { projection ->
            val argument = projection.type ?: return@map KTypeProjection.STAR
            val substituted = substitute(argument, substitutions) ?: return null
            when (projection.variance) {
                KVariance.INVARIANT -> KTypeProjection.invariant(substituted)
                KVariance.IN -> KTypeProjection.contravariant(substituted)
                KVariance.OUT -> KTypeProjection.covariant(substituted)
                null -> KTypeProjection.STAR
            }
        }
        return kclass.createType(arguments, type.isMarkedNullable)
    }

    private fun Type.toKType(): KType? = when (this) {
        is Class<*> -> if (isArray) toArrayKType() else boxed(this).kotlin.createType()
        is ParameterizedType -> {
            val raw = rawType as? Class<*> ?: return null
            val arguments = actualTypeArguments.map { it.toKTypeProjection() ?: return null }
            raw.kotlin.createType(arguments)
        }
        is WildcardType -> upperBounds.firstOrNull()?.toKType()
        is GenericArrayType -> genericComponentType.toKType()?.let {
            Array::class.createType(listOf(KTypeProjection.invariant(it)))
        }
        else -> null
    }

    private fun Class<*>.toArrayKType(): KType? {
        val component = componentType ?: return null
        if (component.isPrimitive) return boxed(this).kotlin.createType()
        val componentType = component.toKType() ?: return null
        return Array::class.createType(listOf(KTypeProjection.invariant(componentType)))
    }

    private fun Type.toKTypeProjection(): KTypeProjection? = when (this) {
        is WildcardType -> {
            val lower = lowerBounds.firstOrNull()
            val upper = upperBounds.firstOrNull()
            when {
                lower != null -> lower.toKType()?.let { KTypeProjection.contravariant(it) }
                upper != null && upper != Any::class.java -> upper.toKType()?.let { KTypeProjection.covariant(it) }
                else -> KTypeProjection.STAR
            }
        }
        else -> toKType()?.let { KTypeProjection.invariant(it) }
    }

    private fun boxed(type: Class<*>): Class<*> = when (type) {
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

    private class ResolvedParameterizedType(
        private val raw: Type,
        private val owner: Type?,
        private val arguments: Array<Type>
    ) : ParameterizedType {
        override fun getActualTypeArguments(): Array<Type> = arguments
        override fun getRawType(): Type = raw
        override fun getOwnerType(): Type? = owner
        override fun toString(): String = "${(raw as? Class<*>)?.name ?: raw}<${arguments.joinToString()}>"
    }

    private class ResolvedWildcardType(
        private val upper: Array<Type>,
        private val lower: Array<Type>
    ) : WildcardType {
        override fun getUpperBounds(): Array<Type> = upper
        override fun getLowerBounds(): Array<Type> = lower
        override fun toString(): String =
            if (lower.isNotEmpty()) "? super ${lower.joinToString()}" else "? extends ${upper.joinToString()}"
    }

    private class ResolvedGenericArrayType(private val component: Type) : GenericArrayType {
        override fun getGenericComponentType(): Type = component
        override fun toString(): String = "$component[]"
    }
}
