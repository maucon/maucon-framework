package de.maucon.mauconframework.runtime_scope

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.RuntimeScope
import de.maucon.mauconframework.di.exception.UnresolvedDependencyException
import de.maucon.mauconframework.runtime_scope.test003.Resource
import de.maucon.mauconframework.runtime_scope.test003.ResourceConsumer
import de.maucon.mauconframework.runtime_scope.test003.Test003
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Runtime scope precedence")
class RuntimeScopePrecedenceTest : FrameworkTest() {
    private fun consumer(): ResourceConsumer =
        MauConFramework.start(Test003::class.java).filterIsInstance<ResourceConsumer>().single()

    @Test
    fun mostRecentScopeWinsAndQualifiersFallThrough() {
        val consumer = consumer()
        val outer = RuntimeScope.open("outer")
        outer.bind<Resource>(Resource("outer-default"))
        outer.bind<Resource>(Resource("outer-primary"), "primary")
        outer.bind<Resource>(Resource("outer-secondary"), "secondary")

        assertEquals("outer-default", consumer.unqualified.get().name)
        assertEquals("outer-primary", consumer.primary.get().name)
        assertEquals("outer-secondary", consumer.secondary.get().name)

        val inner = RuntimeScope.open("inner")
        inner.bind<Resource>(Resource("inner-default"))
        inner.bind<Resource>(Resource("inner-primary"), "primary")

        assertEquals("inner-default", consumer.unqualified.get().name)
        assertEquals("inner-primary", consumer.primary.get().name)
        assertEquals("outer-secondary", consumer.secondary.get().name)

        inner.unbind<Resource>("primary")
        assertEquals("outer-primary", consumer.primary.get().name)
        inner.close()

        assertEquals("outer-default", consumer.unqualified.get().name)
        assertEquals("outer-primary", consumer.primary.get().name)
        outer.close()
        assertThrows<UnresolvedDependencyException> { consumer.primary.get() }
    }

    @Test
    fun overlappingScopesUseOpenOrder() {
        val consumer = consumer()
        val first = RuntimeScope.open("first")
        first.bind<Resource>(Resource("first"))
        val second = RuntimeScope.open("second")
        second.bind<Resource>(Resource("second"))

        assertEquals("second", consumer.unqualified.get().name)
        second.close()
        assertEquals("first", consumer.unqualified.get().name)
        first.close()
        assertThrows<UnresolvedDependencyException> { consumer.unqualified.get() }
    }

    @Test
    fun qualifiedBindingsDoNotMatchUnqualifiedLookup() {
        val consumer = consumer()
        val scope = RuntimeScope.open("qualified")
        scope.bind<Resource>(Resource("primary"), "primary")
        scope.bind<Resource>(Resource("secondary"), "secondary")

        assertThrows<UnresolvedDependencyException> { consumer.unqualified.get() }
        assertEquals("primary", consumer.primary.get().name)
        assertEquals("secondary", consumer.secondary.get().name)
    }

    @Test
    fun reopenedScopeBecomesMostRecent() {
        val consumer = consumer()
        val first = RuntimeScope.open("same")
        first.bind<Resource>(Resource("first"))
        assertEquals("first", consumer.unqualified.get().name)
        first.close()

        val reopened = RuntimeScope.open("same")
        reopened.bind<Resource>(Resource("reopened"))
        assertEquals("reopened", consumer.unqualified.get().name)
        reopened.close()
    }
}
