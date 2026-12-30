package de.maucon.mauconframework.di.service

import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.di.annotation.Logging
import de.maucon.mauconframework.di.annotation.Qualifier
import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.di.data.DependencyQualifier
import de.maucon.mauconframework.di.exception.InvalidInjectableConstructorException
import java.lang.reflect.Constructor
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.lang.reflect.Parameter
import kotlin.reflect.full.primaryConstructor
import kotlin.reflect.jvm.javaConstructor

/**
 * Turns annotated classes and factory methods into [ComponentDefinition]s.
 *
 * All component names are normalized to lowercase so that names declared on
 * [Injectable] and requested through [Qualifier] are compared consistently.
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

    internal fun mapParameterToDependencyQualifier(parameter: Parameter): DependencyQualifier {
        val name = parameter.getAnnotation(Qualifier::class.java)?.name?.lowercase()
        val isLogger = parameter.getAnnotation(Logging::class.java) != null

        return DependencyQualifier(parameter.type, name, isLogger)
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
                constructor = { _: Array<*> -> instance }
            )
        }

        val classConstructor = findConstructor(clazz)
            ?: throw InvalidInjectableConstructorException("Error finding suitable constructor for $name ($clazz)")

        val dependencies = mapParametersToDependencyQualifier(classConstructor.parameters.asList())
        val constructor = { args: Array<*> -> classConstructor.newInstance(*args) }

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
        val classDependency = DependencyQualifier(classComponentDefinition.type, classComponentDefinition.name)
        val dependencies = listOf(classDependency) +
                mapParametersToDependencyQualifier(method.parameters.asList())

        val constructor = { args: Array<*> ->
            val classObject = args[0]
            val methodArguments = args.drop(1).toTypedArray()
            method.invoke(classObject, *methodArguments)
        }

        return ComponentDefinition(
            type = method.returnType,
            name = name,
            dependencies = dependencies,
            constructor = constructor,
            loggerType = classComponentDefinition.type
        )
    }

    private fun mapParametersToDependencyQualifier(parameters: List<Parameter>) =
        parameters.map { mapParameterToDependencyQualifier(it) }

    private fun componentName(annotatedName: String, fallback: String) =
        annotatedName.ifEmpty { fallback }.lowercase()
}
