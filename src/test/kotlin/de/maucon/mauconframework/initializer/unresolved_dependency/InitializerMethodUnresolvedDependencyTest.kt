package de.maucon.mauconframework.initializer.unresolved_dependency

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.initializer.exception.InitializeMethodUnresolvedDependencyException
import de.maucon.mauconframework.initializer.unresolved_dependency.test001.Test001
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertContains
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Initializer dependency resolution")
class InitializerMethodUnresolvedDependencyTest : FrameworkTest() {
    @Test
    fun failsWhenInitializerDependencyMissing() {
        val exception = assertThrows<InitializeMethodUnresolvedDependencyException> {
            MauConFramework.start(Test001::class.java)
        }

        assertContains(exception.message!!, "Unresolved dependency")
    }
}
