package de.maucon.mauconframework.ordering.initializer

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.ordering.initializer.test001.Test001
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Deterministic initializer ordering")
class InitializerOrderingTest : FrameworkTest() {
    @Test
    fun ordersEqualPriorityInitializersByMethodName() {
        Test001.order.clear()
        assertDoesNotThrow { MauConFramework.start(Test001::class.java) }

        assertEquals(listOf(1, 2), Test001.order)
    }
}
