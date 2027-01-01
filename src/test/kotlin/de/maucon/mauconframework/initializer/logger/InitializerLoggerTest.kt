package de.maucon.mauconframework.initializer.logger

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.exception.InvalidLoggerException
import de.maucon.mauconframework.initializer.logger.test001.Test001
import de.maucon.mauconframework.initializer.logger.test002.Test002
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

@DisplayName("Initializer logger injection")
class InitializerLoggerTest : FrameworkTest() {
    @Test
    fun injectsLoggerIntoInitializer() {
        assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

        assertTrue(Test001.initialized)
    }

    @Test
    fun rejectsInvalidLoggerParameterInInitializer() {
        assertThrows<InvalidLoggerException> { MauConFramework.start(Test002::class.java) }
    }
}
