package de.maucon.mauconframework.event.test007

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.testutil.awaitCondition
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.slf4j.LoggerFactory
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertContains
import kotlin.test.assertEquals

private val log = LoggerFactory.getLogger(Test007::class.java)

@DisplayName("Using async launch publish")
object Test007 {
    var callCounter = AtomicInteger(0)

    @Test
    fun test001() {
        val components = assertDoesNotThrow { MauConFramework.start(Test007::class.java) }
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
    @EventSubscriber
    fun on(event: TestEvent) {
        log.info("got event: $event")
        Test007.callCounter.incrementAndGet()
    }
}

data class TestEvent(val name: String)
