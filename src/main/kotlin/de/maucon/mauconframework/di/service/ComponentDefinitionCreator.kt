package de.maucon.mauconframework.di.service

import de.maucon.mauconframework.di.Provider
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.annotation.Logging
import de.maucon.mauconframework.di.annotation.Qualifier
import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.di.data.DependencyQualifier
import de.maucon.mauconframework.di.exception.InvalidInjectableConstructorException
import de.maucon.mauconframework.di.exception.InvalidProviderTypeException
import de.maucon.mauconframework.reflection.ReflectiveInvoker
import java.lang.reflect.*
import kotlin.reflect.KFunction
import kotlin.reflect.KParameter
import kotlin.reflect.full.primaryConstructor
import kotlin.reflect.jvm.javaConstructor
import kotlin.reflect.jvm.kotlinFunction

/** Maps annotated classes and factory methods to [ComponentDefinition]s. */
internal object ComponentDefinitionCreator {
    internal fun mapInjectableClassesToComponentDefinition(injectableClasses: Set<Class<*>>) =
        injectableClasses.map { mapInjectableClassToComponentDefinition(it) }

    internal fun mapConfigurationClassesToComponentDefinition(
        configurationClasses: Set<Class<*>>,
        injectableClasses: Set<Class<*>> = emptySet()
    ) = configurationClasses.flatMap {
        mapConfigurationClassToComponentDefinition(it, includeClassComponent = it !in injectableClasses)
    }

    internal fun mapParameterToDependencyQualifier(
        parameter: Parameter,
        isOptional: Boolean = false
    ): DependencyQualifier {
        val name = parameter.getAnnotation(Qualifier::class.java)?.name?.lowercase()
        val isLogger = parameter.getAnnotation(Logging::class.java) != null
        val isProvider = parameter.type == Provider::class.java

        if (!isProvider) {
            return DependencyQualifier(parameter.type, name, isLogger, isOptional)
        }

        if (isLogger) {
            throw InvalidProviderTypeException(
                "Provider parameter '${parameter.name}' in ${parameter.declaringExecutable} cannot use @Logging"
            )
        }

        return DependencyQualifier(
            type = providerValueType(parameter),
            name = name,
            isProvider = true,
            isOptional = isOptional
        )
    }

    private fun providerValueType(parameter: Parameter): Class<*> {
        val parameterizedType = parameter.parameterizedType as? ParameterizedType
            ?: throw invalidProvider(parameter)
        val argument = parameterizedType.actualTypeArguments.singleOrNull()
        val valueType = when (argument) {
            is Class<*> -> argument
            is WildcardType -> argument.upperBounds.singleOrNull() as? Class<*>
            else -> null
        }

        if (
            parameterizedType.rawType != Provider::class.java ||
            valueType == null ||
            valueType == Any::class.java ||
            valueType == Provider::class.java
        ) {
            throw invalidProvider(parameter)
        }

        return valueType
    }

    private fun invalidProvider(parameter: Parameter) = InvalidProviderTypeException(
        "Provider parameter '${parameter.name}' in ${parameter.declaringExecutable} must declare a concrete value type, for example Provider<Service>"
    )

    private fun mapInjectableClassToComponentDefinition(clazz: Class<*>): ComponentDefinition {
        val injectable = requireNotNull(clazz.getAnnotation(Injectable::class.java)) {
            "Class ${clazz.name} is not annotated with @${Injectable::class.simpleName}"
        }

        return mapClassToComponentDefinition(clazz, componentName(injectable.name, clazz.simpleName))
    }

    private fun mapConfigurationClassToComponentDefinition(
        clazz: Class<*>,
        includeClassComponent: Boolean
    ): List<ComponentDefinition> {
        val classComponentDefinition = mapClassToComponentDefinition(clazz, componentName("", clazz.simpleName))
        val methodComponentDefinitions = clazz.methods
            .filterNot { it.isBridge || it.isSynthetic }
            .filter { it.isAnnotationPresent(Injectable::class.java) }
            .map { mapMethodToComponentDefinition(it, classComponentDefinition) }

        return if (includeClassComponent) {
            listOf(classComponentDefinition) + methodComponentDefinitions
        } else {
            methodComponentDefinitions
        }
    }

    private fun mapClassToComponentDefinition(clazz: Class<*>, name: String): ComponentDefinition {
        clazz.kotlin.objectInstance?.let { instance ->
            return ComponentDefinition(
                type = clazz,
                name = name,
                dependencies = emptyList(),
                constructor = { _: Array<Any?> -> instance }
            )
        }

        val classConstructor = findConstructor(clazz)
            ?: throw InvalidInjectableConstructorException("Error finding suitable constructor for $name ($clazz)")

        val kotlinConstructor = clazz.kotlin.constructors
            .firstOrNull { it.javaConstructor == classConstructor }
        val kotlinValueParameters = kotlinConstructor
            ?.parameters
            ?.filter { it.kind == KParameter.Kind.VALUE }

        val optionalParameters = if (
            kotlinValueParameters != null &&
            kotlinValueParameters.size == classConstructor.parameterTypes.size
        ) {
            kotlinValueParameters.map { it.isOptional }
        } else {
            List(classConstructor.parameterTypes.size) { false }
        }

        val dependencies = mapParametersToDependencyQualifier(
            classConstructor.parameters.toList(),
            optionalParameters
        )

        val constructor: (Array<Any?>) -> Any =
            if (
                kotlinConstructor != null &&
                kotlinValueParameters != null &&
                kotlinConstructor.parameters.size == dependencies.size &&
                optionalParameters.any { it }
            ) {
                { args -> invokeKotlinCallable(kotlinConstructor, args) }
            } else {
                { args -> newInstance(classConstructor, args) }
            }

        return ComponentDefinition(clazz, name, dependencies, constructor)
    }

    /** Prefers a public Kotlin primary constructor. */
    private fun findConstructor(clazz: Class<*>): Constructor<*>? {
        val primaryConstructor = clazz.kotlin.primaryConstructor?.javaConstructor

        if (primaryConstructor != null && Modifier.isPublic(primaryConstructor.modifiers)) {
            return primaryConstructor
        }

        return clazz.constructors.firstOrNull { !it.isSynthetic } ?: clazz.constructors.firstOrNull()
    }

    private fun mapMethodToComponentDefinition(
        method: Method,
        classComponentDefinition: ComponentDefinition
    ): ComponentDefinition {
        val injectable = requireNotNull(method.getAnnotation(Injectable::class.java)) {
            "Method ${method.name} is not annotated with @${Injectable::class.simpleName}"
        }
        val name = componentName(injectable.name, method.name)
        val classDependency = DependencyQualifier(classComponentDefinition.type, name = null)
        val kotlinFunction = method.kotlinFunction
        val kotlinValueParameters = kotlinFunction
            ?.parameters
            ?.filter { it.kind == KParameter.Kind.VALUE }
        val functionMatchesMethod =
            kotlinFunction != null &&
                    kotlinValueParameters != null &&
                    kotlinValueParameters.size == method.parameterTypes.size &&
                    kotlinFunction.parameters.size == method.parameterTypes.size + 1

        val optionalParameters = if (functionMatchesMethod) {
            kotlinValueParameters.map { it.isOptional }
        } else {
            List(method.parameterTypes.size) { false }
        }

        val dependencies = listOf(classDependency) +
                mapParametersToDependencyQualifier(method.parameters.toList(), optionalParameters)

        val constructor: (Array<Any?>) -> Any =
            if (kotlinFunction != null && functionMatchesMethod && optionalParameters.any { it }) {
                { args -> invokeKotlinCallable(kotlinFunction, args) }
            } else {
                { args ->
                    val classObject = requireNotNull(args[0]) { "Configuration instance is missing" }
                    val methodArguments = args.drop(1).toTypedArray()
                    requireNotNull(ReflectiveInvoker(method, classObject).invoke(methodArguments)) {
                        "Factory method '${method.name}' of ${method.declaringClass.name} returned null"
                    }
                }
            }

        return ComponentDefinition(
            type = method.returnType,
            name = name,
            dependencies = dependencies,
            constructor = constructor,
            loggerType = classComponentDefinition.type
        )
    }

    private fun newInstance(constructor: Constructor<*>, arguments: Array<Any?>): Any =
        try {
            constructor.newInstance(*arguments)
        } catch (e: InvocationTargetException) {
            throw e.targetException
        }

    private fun invokeKotlinCallable(function: KFunction<*>, arguments: Array<Any?>): Any {
        val callArguments = LinkedHashMap<KParameter, Any?>()

        function.parameters.forEachIndexed { index, parameter ->
            val argument = arguments.getOrNull(index)

            if (argument != null) {
                callArguments[parameter] = argument
            } else if (!parameter.isOptional) {
                throw IllegalArgumentException(
                    "Missing required argument '${parameter.name}' for ${function.name}"
                )
            }
        }

        return try {
            requireNotNull(function.callBy(callArguments)) {
                "Kotlin callable ${function.name} returned null"
            }
        } catch (e: InvocationTargetException) {
            throw e.targetException
        }
    }

    private fun mapParametersToDependencyQualifier(
        parameters: List<Parameter>,
        optionalParameters: List<Boolean>
    ): List<DependencyQualifier> {
        require(optionalParameters.size == parameters.size) {
            "Optional parameter flags must match the parameter list"
        }

        return parameters.mapIndexed { index, parameter ->
            mapParameterToDependencyQualifier(parameter, optionalParameters[index])
        }
    }

    private fun componentName(annotatedName: String, fallback: String) =
        annotatedName.ifEmpty { fallback }.lowercase()
}
