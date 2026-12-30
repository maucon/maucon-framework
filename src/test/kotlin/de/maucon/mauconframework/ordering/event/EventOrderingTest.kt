package de.maucon.mauconframework.ordering.event

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.ordering.event.test001.Test001
import de.maucon.mauconframework.ordering.event.test001.TestEvent
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import kotlin.test.assertEquals

@DisplayName("Deterministic event subscriber ordering")
class EventOrderingTest {
    @Test
    fun test001() {
        Test001.order.clear()

        try {
            assertDoesNotThrow { MauConFramework.start(Test001::class.java) }
            EventGateway.publish(TestEvent())

            assertEquals(listOf(1, 2), Test001.order)
        } finally {
            MauConFramework.stop()
        }
    }
}
