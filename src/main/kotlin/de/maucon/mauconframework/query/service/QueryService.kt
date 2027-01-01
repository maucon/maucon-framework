package de.maucon.mauconframework.query.service

import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.query.Query
import de.maucon.mauconframework.query.QueryBus
import de.maucon.mauconframework.query.QueryHandler
import de.maucon.mauconframework.query.QueryHandlerData
import de.maucon.mauconframework.query.exception.InvalidQueryHandlerParameterSizeException
import de.maucon.mauconframework.query.exception.InvalidQueryHandlerParameterTypeException
import de.maucon.mauconframework.query.exception.InvalidQueryHandlerReturnTypeException
import de.maucon.mauconframework.reflection.ReflectiveInvoker
import org.slf4j.LoggerFactory
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap
import kotlin.reflect.full.valueParameters
import kotlin.reflect.jvm.kotlinFunction

internal object QueryService {
    private val log = LoggerFactory.getLogger(QueryService::class.java)
    private val methodCache = ConcurrentHashMap<Class<*>, List<QueryHandlerMethod>>()

    internal fun registerQueries(components: Map<ComponentDefinition, Any>) {
        val handlerInfos = gatherQueryHandlerInfos(components)
        log.debug("Registering ${handlerInfos.size} query handlers")

        handlerInfos.forEach { info ->
            log.debug(
                "Register handler for '{}' in '{}' of {}",
                info.queryType.simpleName,
                info.methodName,
                info.componentDefinition
            )
            info.registerHandler()
        }
    }

    internal fun clearCache() {
        methodCache.clear()
    }

    private fun gatherQueryHandlerInfos(components: Map<ComponentDefinition, Any>): List<QueryHandlerInfo> =
        components.flatMap { (componentDefinition, instance) ->
            queryHandlerMethods(componentDefinition.type).map {
                mapToQueryHandlerInfo(it, componentDefinition, instance)
            }
        }

    private fun queryHandlerMethods(componentType: Class<*>): List<QueryHandlerMethod> =
        methodCache.computeIfAbsent(componentType) { type ->
            type.methods
                .filterNot { it.isBridge || it.isSynthetic }
                .filter { it.isAnnotationPresent(QueryHandler::class.java) }
                .map { mapToQueryHandlerMethod(it, type) }
        }

    private fun mapToQueryHandlerMethod(
        method: Method,
        componentType: Class<*>
    ): QueryHandlerMethod {
        val annotation = requireNotNull(method.getAnnotation(QueryHandler::class.java)) {
            "Method ${method.name} is not annotated with @${QueryHandler::class.simpleName}"
        }

        val parameters = method.parameterTypes
        if (parameters.size != 1) {
            throw InvalidQueryHandlerParameterSizeException(
                "Query handler '${method}' of ${componentType.simpleName} (${componentType}) must have exactly one parameter, but has ${parameters.size}"
            )
        }

        @Suppress("UNCHECKED_CAST")
        val queryType = parameters.first() as Class<Any>
        if (!Query::class.java.isAssignableFrom(queryType)) {
            throw InvalidQueryHandlerParameterTypeException(
                "Query handler '${method}' of ${componentType.simpleName} (${componentType}) must take a parameter implementing ${Query::class.java.name}, but takes ${queryType.name}"
            )
        }
        if (queryType.typeParameters.isNotEmpty()) {
            throw InvalidQueryHandlerParameterTypeException(
                "Query handler '${method}' of ${componentType.simpleName} (${componentType}) must take a concrete query type without generic parameters, but takes ${queryType.name}"
            )
        }

        validateReturnType(method, queryType, componentType)

        return QueryHandlerMethod(
            method = method,
            queryType = queryType,
            priority = annotation.priority
        )
    }

    private fun validateReturnType(
        method: Method,
        queryType: Class<*>,
        componentType: Class<*>
    ) {
        if (method.returnType == Void.TYPE || method.returnType == Void::class.java) {
            throw InvalidQueryHandlerReturnTypeException(
                "Query handler '${method}' of ${componentType.simpleName} (${componentType}) must return a value"
            )
        }

        val expected = QueryResultTypeResolver.resolve(method.genericParameterTypes.first())
            ?: throw InvalidQueryHandlerReturnTypeException(
                "Query handler '${method}' of ${componentType.simpleName} (${componentType}) must declare a concrete query result type"
            )
        val actual = method.genericReturnType
        if (!QueryResultTypeResolver.isAssignable(expected, actual)) {
            throw InvalidQueryHandlerReturnTypeException(
                "Query handler '${method}' of ${componentType.simpleName} (${componentType}) must return ${expected.typeName} for ${queryType.name}, but returns ${actual.typeName}"
            )
        }

        val kotlinFunction = runCatching { method.kotlinFunction }.getOrNull() ?: return
        val parameter = kotlinFunction.valueParameters.singleOrNull() ?: return
        val expectedKType = QueryResultTypeResolver.resolve(parameter.type) ?: return
        val actualKType = kotlinFunction.returnType
        if (!QueryResultTypeResolver.isAssignable(expectedKType, actualKType)) {
            throw InvalidQueryHandlerReturnTypeException(
                "Query handler '${method}' of ${componentType.simpleName} (${componentType}) must return $expectedKType for ${queryType.name}, but returns $actualKType"
            )
        }
    }

    private fun mapToQueryHandlerInfo(
        method: QueryHandlerMethod,
        componentDefinition: ComponentDefinition,
        instance: Any
    ): QueryHandlerInfo {
        val invoker = ReflectiveInvoker(method.method, instance)

        val registerHandler = {
            val handlerData = QueryHandlerData(
                componentDefinition.type,
                method.method.name,
                method.queryType,
                method.method.returnType,
                method.priority
            ) { query -> invoker.invoke(arrayOf<Any?>(query)) }

            QueryBus.register(handlerData)
        }

        return QueryHandlerInfo(componentDefinition, method.method.name, method.queryType, registerHandler)
    }

    private data class QueryHandlerMethod(
        val method: Method,
        val queryType: Class<Any>,
        val priority: Int
    )
}
