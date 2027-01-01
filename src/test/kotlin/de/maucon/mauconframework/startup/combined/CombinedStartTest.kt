package de.maucon.mauconframework.startup.combined

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.startup.combined.extra.ExtraComponent
import de.maucon.mauconframework.startup.combined.test001.ScannedComponent
import de.maucon.mauconframework.startup.combined.test001.Test001
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Combined scanning and explicit component startup")
class CombinedStartTest : FrameworkTest() {
    @Test
    fun includesScannedAndExtraClasses() {
        val components = assertDoesNotThrow {
            MauConFramework.start(Test001::class.java, listOf(ExtraComponent::class.java))
        }

        assertTrue(components.any { it is ScannedComponent })
        assertTrue(components.any { it is ExtraComponent })
    }
}
