package de.maucon.mauconframework.runtime_scope

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.RuntimeScope
import de.maucon.mauconframework.di.exception.AmbiguousDependencyException
import de.maucon.mauconframework.di.exception.DuplicateBindingException
import de.maucon.mauconframework.di.exception.UnresolvedDependencyException
import de.maucon.mauconframework.runtime_scope.test002.AmbiguousType
import de.maucon.mauconframework.runtime_scope.test002.MissingType
import de.maucon.mauconframework.runtime_scope.test002.ProviderConsumer
import de.maucon.mauconframework.runtime_scope.test002.Test002
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Runtime scope binding errors")
class RuntimeScopeErrorTest : FrameworkTest() {
    @Test
    fun missingBindingsAndComponentsThrowFrameworkException() {
        val consumer = MauConFramework.start(Test002::class.java)
            .filterIsInstance<ProviderConsumer>()
            .single()

        assertThrows<UnresolvedDependencyException> { consumer.missing.get() }
        assertThrows<UnresolvedDependencyException> { consumer.absent.get() }

        val scope = RuntimeScope.open("missing")
        scope.bind(MissingType::class, MissingType())
        consumer.missing.get()
        assertThrows<UnresolvedDependencyException> { consumer.absent.get() }
        scope.close()
        assertThrows<UnresolvedDependencyException> { consumer.missing.get() }
    }

    @Test
    fun duplicateOpenNamesAndBindingsFail() {
        assertThrows<IllegalArgumentException> { RuntimeScope.open(" ") }
        val scope = RuntimeScope.open("duplicates")
        assertThrows<IllegalStateException> { RuntimeScope.open("duplicates") }

        scope.bind<AmbiguousType>(AmbiguousType("first"))
        assertThrows<DuplicateBindingException> {
            scope.bind<AmbiguousType>(AmbiguousType("second"))
        }
        scope.bind<AmbiguousType>(AmbiguousType("named"), "named")
        assertThrows<DuplicateBindingException> {
            scope.bind<AmbiguousType>(AmbiguousType("named-again"), "named")
        }

        assertTrue(scope.unbind<AmbiguousType>())
        assertFalse(scope.unbind<AmbiguousType>())
        scope.close()
        assertTrue(RuntimeScope.open("duplicates").isOpen)
    }

    @Test
    fun ambiguousComponentsAndRuntimeBindingsThrow() {
        val consumer = MauConFramework.start(Test002::class.java)
            .filterIsInstance<ProviderConsumer>()
            .single()

        assertEquals("one", consumer.one.get().name)
        assertEquals("two", consumer.two.get().name)
        assertThrows<AmbiguousDependencyException> { consumer.ambiguous.get() }

        val scope = RuntimeScope.open("ambiguous")
        scope.bind<AmbiguousType>(AmbiguousType("runtime-one"), "one")
        scope.bind<AmbiguousType>(AmbiguousType("runtime-two"), "two")

        assertThrows<AmbiguousDependencyException> { consumer.ambiguous.get() }
        assertEquals("runtime-one", consumer.one.get().name)
        assertEquals("runtime-two", consumer.two.get().name)
        scope.close()
    }
}
