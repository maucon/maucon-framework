package de.maucon.mauconframework.edge_cases.optional_ambiguity

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.exception.AmbiguousDependencyException
import de.maucon.mauconframework.di.exception.ResolveComponentException
import de.maucon.mauconframework.edge_cases.optional_ambiguity.test001.Test001
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertEquals
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Optional dependencies with ambiguous candidates")
class OptionalAmbiguityTest : FrameworkTest() {
    @Test
    fun doesNotUseDefaultWhenOptionalDependencyIsAmbiguous() {
        val exception = assertThrows<ResolveComponentException> {
            MauConFramework.start(Test001::class.java)
        }

        assertEquals(AmbiguousDependencyException::class, exception.cause!!::class)
    }
}
