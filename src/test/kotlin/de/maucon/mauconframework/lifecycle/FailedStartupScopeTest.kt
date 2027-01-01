package de.maucon.mauconframework.lifecycle

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.RuntimeScope
import de.maucon.mauconframework.di.exception.ComponentInstantiationException
import de.maucon.mauconframework.di.exception.ResolveComponentException
import de.maucon.mauconframework.initializer.exception.InitializeMethodInvocationException
import de.maucon.mauconframework.lifecycle.failed_constructor_scope.test001.Test001 as ConstructorFailureTest
import de.maucon.mauconframework.lifecycle.failed_start_scope.test001.Test001 as ScopeFailureTest
import de.maucon.mauconframework.runtime_scope.test001.Server
import de.maucon.mauconframework.runtime_scope.test001.ServerConsumer
import de.maucon.mauconframework.runtime_scope.test001.Test001 as RuntimeScopeTest
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Failed startup runtime scope cleanup")
class FailedStartupScopeTest : FrameworkTest() {
    @Test
    fun failedStartupClosesScopesOpenedDuringAttempt() {
        val exception = assertThrows<InitializeMethodInvocationException> {
            MauConFramework.start(ScopeFailureTest::class.java)
        }
        assertEquals(IllegalStateException::class, exception.cause!!::class)

        assertNull(RuntimeScope.find("constructor-scope"))
        assertNull(RuntimeScope.find("initializer-scope"))
        assertTrue(RuntimeScope.activeScopes().isEmpty())

        val consumer = MauConFramework.start(RuntimeScopeTest::class.java)
            .filterIsInstance<ServerConsumer>()
            .single()
        assertEquals("component", consumer.current())
    }

    @Test
    fun failedStartupKeepsScopesOpenedBeforeAttempt() {
        val existing = RuntimeScope.open("existing")
        existing.bind<Server>(Server("existing"))

        assertThrows<InitializeMethodInvocationException> {
            MauConFramework.start(ScopeFailureTest::class.java)
        }

        assertTrue(existing.isOpen)
        assertSame(existing, RuntimeScope.find("existing"))
        assertNull(RuntimeScope.find("constructor-scope"))
        assertNull(RuntimeScope.find("initializer-scope"))
        existing.close()
        assertFalse(existing.isOpen)
    }

    @Test
    fun failedInstantiationClosesScopesOpenedByConstructor() {
        val exception = assertThrows<ResolveComponentException> {
            MauConFramework.start(ConstructorFailureTest::class.java)
        }
        assertEquals(ComponentInstantiationException::class, exception.cause!!::class)

        assertNull(RuntimeScope.find("constructor-failure"))
        assertTrue(RuntimeScope.activeScopes().isEmpty())

        val consumer = MauConFramework.start(RuntimeScopeTest::class.java)
            .filterIsInstance<ServerConsumer>()
            .single()
        assertEquals("component", consumer.current())
    }
}
