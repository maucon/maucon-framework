package de.maucon.mauconframework.context

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.MauConFrameworkContext
import de.maucon.mauconframework.context.test001.Test001
import de.maucon.mauconframework.context.test001.TestCommand
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@DisplayName("Framework context lifecycle")
class FrameworkContextTest {
    @Test
    fun testIndependentContexts() {
        val first = assertDoesNotThrow { MauConFramework.start(Test001::class.java) }
        val second = assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

        try {
            assertEquals(1, first.dispatch(TestCommand()).count)
            assertEquals(1, second.dispatch(TestCommand()).count)

            first.stop()
            assertTrue(first.isClosed)
            assertThrows<IllegalStateException> { first.dispatch(TestCommand()) }
            assertEquals(0, first.commandBus.dispatch(TestCommand()).count)

            val secondCommand = second.dispatch(TestCommand())
            assertEquals(1, secondCommand.count)

            first.close()
            assertTrue(first.isClosed)
        } finally {
            first.close()
            second.close()
        }
    }

    @Test
    fun testUseClosesContext() {
        lateinit var context: MauConFrameworkContext

        MauConFramework.start(Test001::class.java).use {
            context = it
            assertEquals(1, it.dispatch(TestCommand()).count)
        }

        assertTrue(context.isClosed)
        assertThrows<IllegalStateException> { context.dispatch(TestCommand()) }
    }
}
