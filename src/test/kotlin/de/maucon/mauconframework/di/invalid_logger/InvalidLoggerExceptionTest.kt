package de.maucon.mauconframework.di.invalid_logger

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.exception.InvalidLoggerException
import de.maucon.mauconframework.di.exception.ResolveComponentException
import de.maucon.mauconframework.di.invalid_logger.test001.Test001
import de.maucon.mauconframework.di.invalid_logger.test002.Test002
import de.maucon.mauconframework.di.invalid_logger.test003.Test003
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Invalid logger injection")
class InvalidLoggerExceptionTest : FrameworkTest() {
    @Test
    fun failsWhenLoggingAnnotatesNonLoggerComponent() {
        val exception = assertThrows<ResolveComponentException> { MauConFramework.start(Test001::class.java) }
        assertEquals(InvalidLoggerException::class, exception.cause!!::class)
    }

    @Test
    fun failsWhenLoggingAnnotatesString() {
        val exception = assertThrows<ResolveComponentException> { MauConFramework.start(Test002::class.java) }
        assertEquals(InvalidLoggerException::class, exception.cause!!::class)
    }

    @Test
    fun failsWhenLoggingAnnotatesFactoryMethodParameter() {
        val exception = assertThrows<ResolveComponentException> { MauConFramework.start(Test003::class.java) }
        assertEquals(InvalidLoggerException::class, exception.cause!!::class)
    }
}
