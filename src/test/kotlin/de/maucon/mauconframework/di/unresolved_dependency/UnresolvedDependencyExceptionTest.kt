package de.maucon.mauconframework.di.unresolved_dependency

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.exception.ResolveComponentException
import de.maucon.mauconframework.di.exception.UnresolvedDependencyException
import de.maucon.mauconframework.di.unresolved_dependency.test001.Test001
import de.maucon.mauconframework.di.unresolved_dependency.test002.Test002
import de.maucon.mauconframework.di.unresolved_dependency.test003.Test003
import de.maucon.mauconframework.di.unresolved_dependency.test004.Test004
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Unresolved dependency exceptions")
class UnresolvedDependencyExceptionTest : FrameworkTest() {
    @Test
    fun failsWhenQualifierDoesNotMatchAnyComponent() {
        val exception = assertThrows<ResolveComponentException> { MauConFramework.start(Test001::class.java) }
        assertEquals(UnresolvedDependencyException::class, exception.cause!!::class)
    }

    @Test
    fun failsWhenRequiredTypeIsMissing() {
        val exception = assertThrows<ResolveComponentException> { MauConFramework.start(Test002::class.java) }
        assertEquals(UnresolvedDependencyException::class, exception.cause!!::class)
    }

    @Test
    fun failsWhenQualifierDoesNotMatchEitherOfTwoCandidates() {
        val exception = assertThrows<ResolveComponentException> { MauConFramework.start(Test003::class.java) }
        assertEquals(UnresolvedDependencyException::class, exception.cause!!::class)
    }

    @Test
    fun failsWhenQualifierDoesNotMatchSingleCandidate() {
        val exception = assertThrows<ResolveComponentException> { MauConFramework.start(Test004::class.java) }
        assertEquals(UnresolvedDependencyException::class, exception.cause!!::class)
    }
}
