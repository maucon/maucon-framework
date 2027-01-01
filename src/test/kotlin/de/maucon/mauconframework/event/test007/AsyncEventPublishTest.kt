package de.maucon.mauconframework.event.test007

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

@DisplayName("Asynchronous event publication")
object AsyncEventPublishTest : FrameworkTest() {
    var callCounter = AtomicInteger(0)

    @Test
    fun deliversEventAsynchronously() {
        val components = assertDoesNotThrow { MauConFramework.start(AsyncEventPublishTest::class.java) }
        val componentClasses = components.map { it.javaClass }
        assertContains<Class<*>>(componentClasses, EventSub::class.java)

        repeat(3) { i ->
            EventGateway.publish(TestEvent("Test001 $i"))
            awaitCondition(description = "event ${i + 1}") { callCounter.get() == i + 1 }
        }

        assertEquals(3, callCounter.get())
    }
}

@Injectable
class EventSub {
    @EventSubscriber(async = true)
    fun on(event: TestEvent) {
        AsyncEventPublishTest.callCounter.incrementAndGet()
    }
}

data class TestEvent(val name: String)
