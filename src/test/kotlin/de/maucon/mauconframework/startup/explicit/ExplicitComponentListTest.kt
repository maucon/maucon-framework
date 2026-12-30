package de.maucon.mauconframework.startup.explicit

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.startup.explicit.test001.ConfigurationA
import de.maucon.mauconframework.startup.explicit.test001.Excluded
import de.maucon.mauconframework.startup.explicit.test001.Included
import de.maucon.mauconframework.startup.explicit.test001.Product
import de.maucon.mauconframework.startup.explicit.test001.Test001
import de.maucon.mauconframework.testutil.FrameworkTest
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow

@DisplayName("Explicit component list startup")
class ExplicitComponentListTest : FrameworkTest() {
    @Test
    fun usesOnlyExplicitComponentClasses() {
        val components = assertDoesNotThrow {
            MauConFramework.start(
                listOf<Class<*>>(Included::class.java, ConfigurationA::class.java, Test001::class.java)
            )
        }

        assertTrue(components.any { it is Included })
        assertTrue(components.any { it is ConfigurationA })
        assertTrue(components.any { it is Product })
        assertTrue(components.none { it is Excluded })
        assertTrue(components.none { it is Test001 })
    }

    @Test
    fun startsWithAnEmptyComponentList() {
        val components = assertDoesNotThrow {
            MauConFramework.start(emptyList<Class<*>>())
        }

        assertTrue(components.isEmpty())
    }
}
