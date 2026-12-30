package de.maucon.mauconframework.event.test004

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

@DisplayName("Event subscriber failure")
object EventSubscriberExceptionTest : FrameworkTest() {
    var callCounter = AtomicInteger(0)

    @Test
    fun logsSubscriberFailureAndContinues() {
        val components = assertDoesNotThrow { MauConFramework.start(EventSubscriberExceptionTest::class.java) }
        val componentClasses = components.map { it.javaClass }
        assertContains<Class<*>>(componentClasses, EventSub1::class.java)
        assertContains<Class<*>>(componentClasses, EventSub2::class.java)

        repeat(3) { i ->
            EventGateway.publish(TestEvent("test$i"))
            awaitCondition(description = "event ${i + 1}") { callCounter.get() == 2 * (i + 1) }
        }

        assertEquals(6, callCounter.get())
    }
}

@Injectable
class EventSub1 {
    @EventSubscriber
    fun on(event: TestEvent) {
        EventSubscriberExceptionTest.callCounter.incrementAndGet()

        throw RuntimeException("EventSub throws exception")
    }
}

@Injectable
class EventSub2 {
    @EventSubscriber
    fun on(event: TestEvent) {
        EventSubscriberExceptionTest.callCounter.incrementAndGet()
    }
}

data class TestEvent(val name: String)
