package de.maucon.mauconframework.event.test009

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.testutil.FrameworkTest
import de.maucon.mauconframework.testutil.awaitCondition
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertContains
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Repeated event publication")
object SharedEventPublishTest : FrameworkTest() {
    var callCounter = AtomicInteger(0)

    @Test
    fun deliversEventsFromBothPublishCalls() {
        val components = assertDoesNotThrow { MauConFramework.start(SharedEventPublishTest::class.java) }
        val componentClasses = components.map { it.javaClass }
        assertContains<Class<*>>(componentClasses, EventSub1::class.java)

        repeat(2) { i ->
            EventGateway.publish(TestEvent("publish Test001 $i"))
            awaitCondition(description = "publish ${i + 1}") { callCounter.get() == 2 * i + 1 }

            EventGateway.publish(TestEvent("launchPublish Test001 $i"))
            awaitCondition(description = "launchPublish ${i + 1}") { callCounter.get() == 2 * i + 2 }
        }

        assertEquals(4, callCounter.get())
    }
}

@Injectable
class EventSub1 {
    @EventSubscriber
    fun on(event: TestEvent) {
        SharedEventPublishTest.callCounter.incrementAndGet()
    }
}

data class TestEvent(val name: String)
