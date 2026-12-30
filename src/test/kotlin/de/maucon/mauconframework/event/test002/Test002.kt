package de.maucon.mauconframework.event.test002

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.testutil.awaitCondition
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertContains
import kotlin.test.assertEquals

@DisplayName("Multiple event subscriber")
object Test002 {
    var callCounter1 = AtomicInteger(0)
    var callCounter2 = AtomicInteger(0)
    var callCounter3 = AtomicInteger(0)

    @Test
    fun test002() {
        val components = assertDoesNotThrow { MauConFramework.start(Test002::class.java) }
        val componentClasses = components.map { it.javaClass }
        assertContains<Class<*>>(componentClasses, EventSub1::class.java)
        assertContains<Class<*>>(componentClasses, EventSub2::class.java)

        repeat(3) { i ->
            EventGateway.publish(TestEvent("test$i"))
            awaitCondition(description = "event ${i + 1}") {
                callCounter1.get() == i + 1 &&
                        callCounter2.get() == i + 1 &&
                        callCounter3.get() == i + 1
            }
        }

        assertEquals(3, callCounter1.get())
        assertEquals(3, callCounter2.get())
        assertEquals(3, callCounter3.get())
    }
}

@Injectable
class EventSub1 {
    @EventSubscriber
    fun on(event: TestEvent) {
        println("EventSub1: got event: $event ${Thread.currentThread().name}")
        Test002.callCounter1.incrementAndGet()
    }
}

@Injectable
class EventSub2 {
    @EventSubscriber
    fun on(event: TestEvent) {
        println("EventSub2: got event: $event ${Thread.currentThread().name}")
        Test002.callCounter2.incrementAndGet()
    }
}

@Injectable
class EventSub3 {
    @EventSubscriber
    fun on(event: TestEvent) {
        println("EventSub3: got event: $event ${Thread.currentThread().name}")
        Test002.callCounter3.incrementAndGet()
    }
}

data class TestEvent(val name: String)
