package de.maucon.mauconframework.di.factory_logger

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.factory_logger.test001.ConfigurationA
import de.maucon.mauconframework.di.factory_logger.test001.ServiceA
import de.maucon.mauconframework.di.factory_logger.test001.Test001
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Factory method logger injection")
class FactoryLoggerTest : FrameworkTest() {
    @Test
    fun namesLoggerAfterConfigurationClass() {
        val components = assertDoesNotThrow { MauConFramework.start(Test001::class.java) }
        val serviceA = components.filterIsInstance<ServiceA>().single()

        assertEquals(ConfigurationA::class.java.name, serviceA.loggerName)
    }
}
