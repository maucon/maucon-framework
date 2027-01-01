package de.maucon.mauconframework.event.test008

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

@DisplayName("Asynchronous subscriber failure")
object AsyncSubscriberExceptionTest : FrameworkTest() {
    var callCounter = AtomicInteger(0)

    @Test
    fun logsAsyncSubscriberFailure() {
        val components = assertDoesNotThrow { MauConFramework.start(AsyncSubscriberExceptionTest::class.java) }
        val componentClasses = components.map { it.javaClass }
        assertContains<Class<*>>(componentClasses, EventSub1::class.java)
        assertContains<Class<*>>(componentClasses, EventSub2::class.java)

        repeat(2) { i ->
            EventGateway.publish(TestEvent("Test001 $i"))
            awaitCondition(description = "event ${i + 1}") { callCounter.get() == i + 1 }
        }

        assertEquals(2, callCounter.get())
    }
}

@Injectable
class EventSub1 {
    @EventSubscriber(async = true)
    fun on(event: TestEvent) {
        throw RuntimeException("EventSub1 exception")
        AsyncSubscriberExceptionTest.callCounter.incrementAndGet()
    }
}

@Injectable
class EventSub2 {
    @EventSubscriber(async = true)
    fun on(event: TestEvent) {
        AsyncSubscriberExceptionTest.callCounter.incrementAndGet()
    }
}

data class TestEvent(val name: String)
