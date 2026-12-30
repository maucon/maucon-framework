package de.maucon.mauconframework.command.service

import de.maucon.mauconframework.command.CommandBus
import de.maucon.mauconframework.command.CommandHandler
import de.maucon.mauconframework.command.CommandHandlerData
import de.maucon.mauconframework.command.exception.InvalidCommandHandlerParameterSizeException
import de.maucon.mauconframework.di.data.ComponentDefinition
import org.slf4j.LoggerFactory
import java.lang.reflect.Method

internal object CommandService {
    private val log = LoggerFactory.getLogger(CommandService::class.java)

    internal fun registerCommands(
        commandBus: CommandBus,
        components: Map<ComponentDefinition, Any>
    ) {
        val handlerInfos = gatherCommandHandlerInfos(commandBus, components)
        log.debug("Registering ${handlerInfos.size} command handler")

        handlerInfos.forEach { info ->
            log.debug("Register handler for '{}' in '{}' of {}", info.commandType.simpleName, info.methodName, info.componentDefinition)

            info.registerHandler()
        }
    }

    private fun gatherCommandHandlerInfos(
        commandBus: CommandBus,
        components: Map<ComponentDefinition, Any>
    ): List<CommandHandlerInfo> =
        components.flatMap { (componentDefinition, instance) ->
            componentDefinition.type.methods
                .filter { it.isAnnotationPresent(CommandHandler::class.java) }
                .map { mapToCommandHandlerInfo(commandBus, it, componentDefinition, instance) }
        }

    private fun mapToCommandHandlerInfo(
        commandBus: CommandBus,
        method: Method,
        componentDefinition: ComponentDefinition,
        instance: Any
    ): CommandHandlerInfo {
        val annotation = requireNotNull(method.getAnnotation(CommandHandler::class.java)) {
            "Method ${method.name} is not annotated with @${CommandHandler::class.simpleName}"
        }

        val parameters = method.parameterTypes
        if (parameters.size != 1) {
            throw InvalidCommandHandlerParameterSizeException(
                "Command handler '${method}' of ${componentDefinition.type.simpleName} (${componentDefinition.type}) must have exactly one parameter, but has ${parameters.size}"
            )
        }

        @Suppress("UNCHECKED_CAST")
        val commandType = parameters.first() as Class<Any>

        method.isAccessible = true

        val registerHandler = {
            val handlerData = CommandHandlerData(
                componentDefinition.type,
                method.name,
                commandType,
                annotation.priority,
                annotation.ignoreCancelled
            ) { method.invoke(instance, it) }

            commandBus.register(handlerData)
        }

        return CommandHandlerInfo(componentDefinition, method.name, commandType, registerHandler)
    }
}
