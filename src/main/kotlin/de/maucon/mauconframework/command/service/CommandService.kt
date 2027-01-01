package de.maucon.mauconframework.command.service

import de.maucon.mauconframework.command.CommandBus
import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.command.CommandHandlerData
import de.maucon.mauconframework.command.exception.InvalidCommandHandlerParameterSizeException
import de.maucon.mauconframework.di.data.ComponentDefinition
import de.maucon.mauconframework.reflection.ReflectiveInvoker
import org.slf4j.LoggerFactory
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap

internal object CommandService {
    private val log = LoggerFactory.getLogger(CommandService::class.java)
    private val methodCache = ConcurrentHashMap<Class<*>, List<CommandHandlerMethod>>()

    internal fun registerCommands(components: Map<ComponentDefinition, Any>) {
        val handlerInfos = gatherCommandHandlerInfos(components)
        log.debug("Registering ${handlerInfos.size} command handlers")

        handlerInfos.forEach { info ->
            log.debug(
                "Register handler for '{}' in '{}' of {}",
                info.commandType.simpleName,
                info.methodName,
                info.componentDefinition
            )

            info.registerHandler()
        }
    }

    internal fun clearCache() {
        methodCache.clear()
    }

    private fun gatherCommandHandlerInfos(components: Map<ComponentDefinition, Any>): List<CommandHandlerInfo> =
        components.flatMap { (componentDefinition, instance) ->
            commandHandlerMethods(componentDefinition.type).map {
                mapToCommandHandlerInfo(it, componentDefinition, instance)
            }
        }

    private fun commandHandlerMethods(componentType: Class<*>): List<CommandHandlerMethod> =
        methodCache.computeIfAbsent(componentType) { type ->
            type.methods
                .filterNot { it.isBridge || it.isSynthetic }
                .filter { it.isAnnotationPresent(CommandHandler::class.java) }
                .map { mapToCommandHandlerMethod(it, type) }
        }

    private fun mapToCommandHandlerMethod(
        method: Method,
        componentType: Class<*>
    ): CommandHandlerMethod {
        val annotation = requireNotNull(method.getAnnotation(CommandHandler::class.java)) {
            "Method ${method.name} is not annotated with @${CommandHandler::class.simpleName}"
        }

        val parameters = method.parameterTypes
        if (parameters.size != 1) {
            throw InvalidCommandHandlerParameterSizeException(
                "Command handler '${method}' of ${componentType.simpleName} (${componentType}) must have exactly one parameter, but has ${parameters.size}"
            )
        }

        @Suppress("UNCHECKED_CAST")
        val commandType = parameters.first() as Class<Any>

        return CommandHandlerMethod(
            method = method,
            commandType = commandType,
            priority = annotation.priority,
            ignoreCancelled = annotation.ignoreCancelled
        )
    }

    private fun mapToCommandHandlerInfo(
        method: CommandHandlerMethod,
        componentDefinition: ComponentDefinition,
        instance: Any
    ): CommandHandlerInfo {
        val invoker = ReflectiveInvoker(method.method, instance)

        val registerHandler = {
            val handlerData = CommandHandlerData(
                componentDefinition.type,
                method.method.name,
                method.commandType,
                method.priority,
                method.ignoreCancelled
            ) { command -> invoker.invoke(arrayOf<Any?>(command)) }

            CommandBus.register(handlerData)
        }

        return CommandHandlerInfo(componentDefinition, method.method.name, method.commandType, registerHandler)
    }

    private data class CommandHandlerMethod(
        val method: Method,
        val commandType: Class<Any>,
        val priority: Int,
        val ignoreCancelled: Boolean
    )
}
