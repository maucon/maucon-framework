package de.maucon.mauconframework.event.test011

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.testutil.FrameworkTest
import de.maucon.mauconframework.testutil.awaitCondition
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Synchronous event subscriber dispatch")
object SyncEventDispatchTest : FrameworkTest() {
    var callCounter = AtomicInteger(0)
    val syncThreadNames = CopyOnWriteArrayList<String>()
    val asyncThreadNames = CopyOnWriteArrayList<String>()
    val callOrder = CopyOnWriteArrayList<Pair<Long, String>>() // (timestamp, "sync"/"async")

    @Test
    fun runsSyncSubscriberOnPublisherThread() {
        callCounter.set(0)
        syncThreadNames.clear()
        asyncThreadNames.clear()
        callOrder.clear()

        val components = assertDoesNotThrow { MauConFramework.start(SyncEventDispatchTest::class.java) }
        val componentClasses = components.map { it.javaClass }
        assertContains<Class<*>>(componentClasses, EventSub1::class.java)

        repeat(2) { i ->
            EventGateway.publish(TestEvent("launchPublish Test001 $i"))
            awaitCondition(description = "event ${i + 1}") { callCounter.get() == 2 * (i + 1) }
        }

        assertEquals(4, callCounter.get())

        syncThreadNames.forEach { thread ->
            assertEquals(Thread.currentThread().name, thread, "Sync handler should run on main thread")
        }

        asyncThreadNames.forEach { thread ->
            assertNotEquals(Thread.currentThread().name, thread, "Async handler should not run on main thread")
        }
        assertEquals(listOf("sync", "async", "sync", "async"), callOrder.map { it.second })
    }
}

@Injectable
class EventSub1 {
    @EventSubscriber
    fun on(event: TestEvent) {
        val threadName = Thread.currentThread().name
        SyncEventDispatchTest.syncThreadNames.add(threadName)
        SyncEventDispatchTest.callOrder.add(System.currentTimeMillis() to "sync")
        SyncEventDispatchTest.callCounter.incrementAndGet()
    }

    @EventSubscriber(async = true)
    fun on2(event: TestEvent) {
        val threadName = Thread.currentThread().name
        SyncEventDispatchTest.asyncThreadNames.add(threadName)
        SyncEventDispatchTest.callOrder.add(System.currentTimeMillis() to "async")
        SyncEventDispatchTest.callCounter.incrementAndGet()
    }
}

data class TestEvent(val name: String)
