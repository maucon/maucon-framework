package de.maucon.mauconframework.di.service

import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.annotation.Logging
import de.maucon.mauconframework.di.annotation.Qualifier
import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.di.data.DependencyQualifier
import de.maucon.mauconframework.di.exception.InvalidInjectableConstructorException
import de.maucon.mauconframework.reflection.ReflectiveInvoker
import java.lang.reflect.Constructor
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.lang.reflect.Parameter
import kotlin.reflect.KFunction
import kotlin.reflect.KParameter
import kotlin.reflect.full.primaryConstructor
import kotlin.reflect.jvm.javaConstructor
import kotlin.reflect.jvm.kotlinFunction

/**
 * Turns annotated classes and factory methods into [ComponentDefinition]s.
 *
 * All component names are normalized to lowercase so that names declared on
 * [Injectable] and requested through [Qualifier] are compared consistently.
 * Kotlin default parameter values are honored when no component matches an
 * optional constructor or factory-method parameter.
 */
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

        return DependencyQualifier(parameter.type, name, isLogger, isOptional)
    }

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

    /**
     * Prefers a public Kotlin primary constructor. This avoids accidentally
     * selecting the synthetic constructor Kotlin generates when a primary
     * constructor has default parameters.
     */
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
