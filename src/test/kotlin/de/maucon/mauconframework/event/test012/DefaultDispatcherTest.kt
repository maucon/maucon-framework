package de.maucon.mauconframework.event.test012

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.annotation.Injectable
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.event.EventSubscriber
import de.maucon.mauconframework.testutil.FrameworkTest
import de.maucon.mauconframework.testutil.awaitCondition
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Configurable default event dispatcher")
object DefaultDispatcherTest : FrameworkTest() {
    @Test
    fun usesConfiguredDefaultDispatcher() {
        Test012.received.set(0)
        Test012.threadName.set(null)

        val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "custom-event-dispatcher")
        }
        val dispatcher = executor.asCoroutineDispatcher()

        try {
            EventGateway.setDefaultDispatcher(dispatcher)
            MauConFramework.stop()

            assertDoesNotThrow { MauConFramework.start(Test012::class.java) }
            EventGateway.publish(TestEvent())

            awaitCondition(description = "custom dispatcher delivery") {
                Test012.received.get() == 1
            }
            assertTrue(Test012.threadName.get()!!.startsWith("custom-event-dispatcher"))
        } finally {
            EventGateway.setDefaultDispatcher(Dispatchers.IO)
            dispatcher.close()
            executor.shutdownNow()
        }
    }
}

object Test012 {
    val received = AtomicInteger(0)
    val threadName = AtomicReference<String?>(null)
}

@Injectable
class DefaultDispatcherSubscriber {
    @EventSubscriber(async = true)
    fun on(event: TestEvent) {
        Test012.threadName.set(Thread.currentThread().name)
        Test012.received.incrementAndGet()
    }
}

class TestEvent
