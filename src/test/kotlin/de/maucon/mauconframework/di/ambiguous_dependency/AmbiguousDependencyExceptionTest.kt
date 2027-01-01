package de.maucon.mauconframework.di.ambiguous_dependency

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.ambiguous_dependency.test001.Test001
import de.maucon.mauconframework.di.exception.AmbiguousDependencyException
import de.maucon.mauconframework.di.exception.ResolveComponentException
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Ambiguous dependency detection")
class AmbiguousDependencyExceptionTest : FrameworkTest() {
    @Test
    fun failsWhenTwoComponentsMatchSameType() {
        val exception = assertThrows<ResolveComponentException> { MauConFramework.start(Test001::class.java) }
        assertEquals(AmbiguousDependencyException::class, exception.cause!!::class)
    }
}
