package de.maucon.mauconframework.ordering.initializer

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.ordering.initializer.test001.Test001
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import kotlin.test.assertEquals

@DisplayName("Deterministic initializer ordering")
class InitializerOrderingTest {
    @Test
    fun test001() {
        Test001.order.clear()

        try {
            assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

            assertEquals(listOf(1, 2), Test001.order)
        } finally {
            MauConFramework.stop()
        }
    }
}
