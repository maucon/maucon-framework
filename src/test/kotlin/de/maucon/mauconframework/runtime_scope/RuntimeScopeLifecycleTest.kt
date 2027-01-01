package de.maucon.mauconframework.runtime_scope

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.command.CommandGateway
import de.maucon.mauconframework.di.RuntimeScope
import de.maucon.mauconframework.di.exception.UnresolvedDependencyException
import de.maucon.mauconframework.event.EventGateway
import de.maucon.mauconframework.runtime_scope.test001.LifecycleComponent
import de.maucon.mauconframework.runtime_scope.test001.ProviderInitializer
import de.maucon.mauconframework.runtime_scope.test001.Server
import de.maucon.mauconframework.runtime_scope.test001.ServerConsumer
import de.maucon.mauconframework.runtime_scope.test001.ServerHolder
import de.maucon.mauconframework.runtime_scope.test001.Test001
import de.maucon.mauconframework.runtime_scope.test001.TestCommand
import de.maucon.mauconframework.runtime_scope.test001.TestEvent
import de.maucon.mauconframework.testutil.FrameworkTest
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

@DisplayName("Runtime scope lifecycle and lazy providers")
class RuntimeScopeLifecycleTest : FrameworkTest() {
    @Test
    fun providersSeeLateBindingsAndFallBackToComponents() {
        val components = MauConFramework.start(Test001::class.java)
        val consumer = components.filterIsInstance<ServerConsumer>().single()
        val holder = components.filterIsInstance<ServerHolder>().single()
        val initializer = components.filterIsInstance<ProviderInitializer>().single()

        assertEquals("component", consumer.current())
        assertEquals("component", holder.server.get().name)
        assertEquals("component", initializer.current())

        val scope = RuntimeScope.open("runtime")
        scope.bind(Server::class, Server("runtime"))

        assertEquals("runtime", consumer.current())
        assertEquals("runtime", holder.server.get().name)
        assertEquals("runtime", initializer.current())

        assertTrue(scope.unbind<Server>())
        assertFalse(scope.unbind<Server>())
        assertEquals("component", consumer.current())

        scope.bind<Server>(Server("again"))
        assertEquals("again", consumer.current())
        scope.close()
        assertEquals("component", consumer.current())
        assertTrue(scope.isClosed)
        assertDoesNotThrow { scope.close() }
    }

    @Test
    fun closingScopeKeepsFrameworkRegistrationsAlive() {
        val components = MauConFramework.start(Test001::class.java)
        val consumer = components.filterIsInstance<ServerConsumer>().single()
        val lifecycle = components.filterIsInstance<LifecycleComponent>().single()
        val scope = RuntimeScope.open("registrations")
        scope.bind<Server>(Server("runtime"))

        assertTrue(lifecycle.initialized)
        assertEquals("runtime", consumer.current())
        scope.close()

        assertTrue(MauConFramework.diagnostics().commandHandlers.any { it.commandType == TestCommand::class.java })
        assertTrue(MauConFramework.diagnostics().eventSubscribers.any { it.eventType == TestEvent::class.java })
        val command = TestCommand()
        assertTrue(CommandGateway.apply(command).handled)
        EventGateway.publish(TestEvent())
        assertEquals(1, lifecycle.eventCount)
        assertEquals("component", consumer.current())
    }

    @Test
    fun closedScopesRejectWritesAndCanBeReopened() {
        val consumer = MauConFramework.start(Test001::class.java)
            .filterIsInstance<ServerConsumer>()
            .single()
        val scope = RuntimeScope.open("reopen")
        scope.bind<Server>(Server("first"))
        assertEquals("first", consumer.current())

        scope.close()
        assertNull(RuntimeScope.find("reopen"))
        assertThrows<IllegalStateException> { scope.bind<Server>(Server("rejected")) }
        assertThrows<IllegalStateException> { scope.unbind<Server>() }

        val reopened = RuntimeScope.open("reopen")
        reopened.bind<Server>(Server("second"))
        assertNotEquals(scope, reopened)
        assertEquals("second", consumer.current())
        reopened.close()
    }

    @Test
    fun concurrentStopLeavesProvidersUnavailableAfterCompletion() {
        val executor = Executors.newFixedThreadPool(5)

        try {
            repeat(10) {
                val consumer = MauConFramework.start(Test001::class.java)
                    .filterIsInstance<ServerConsumer>()
                    .single()
                val running = AtomicBoolean(true)
                val failures = ConcurrentLinkedQueue<Throwable>()
                val readers = (0 until 4).map {
                    executor.submit {
                        while (running.get()) {
                            try {
                                consumer.current()
                            } catch (e: UnresolvedDependencyException) {
                                // Expected once the session is deactivated.
                            } catch (t: Throwable) {
                                failures.add(t)
                            }
                        }
                    }
                }

                Thread.yield()
                MauConFramework.stop()
                running.set(false)
                readers.forEach { it.get(10, TimeUnit.SECONDS) }

                assertTrue(failures.isEmpty(), failures.joinToString())
                assertThrows<UnresolvedDependencyException> { consumer.current() }
            }
        } finally {
            executor.shutdownNow()
            MauConFramework.stop()
        }
    }

    @Test
    fun stopClosesScopesAndInvalidatesProvidersAcrossRestart() {
        val consumer = MauConFramework.start(Test001::class.java)
            .filterIsInstance<ServerConsumer>()
            .single()
        val scope = RuntimeScope.open("runtime")
        scope.bind<Server>(Server("before-stop"))
        assertEquals("before-stop", consumer.current())

        MauConFramework.stop()

        assertTrue(scope.isClosed)
        assertNull(RuntimeScope.find("runtime"))
        assertThrows<UnresolvedDependencyException> { consumer.current() }

        val restarted = MauConFramework.start(Test001::class.java)
            .filterIsInstance<ServerConsumer>()
            .single()
        val restartedScope = RuntimeScope.open("runtime")
        restartedScope.bind<Server>(Server("after-restart"))

        assertEquals("after-restart", restarted.current())
        assertThrows<UnresolvedDependencyException> { consumer.current() }
        restartedScope.close()
    }
}
