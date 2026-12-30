package de.maucon.mauconframework.startup.explicit

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.startup.explicit.test001.ConfigurationA
import de.maucon.mauconframework.startup.explicit.test001.Excluded
import de.maucon.mauconframework.startup.explicit.test001.Included
import de.maucon.mauconframework.startup.explicit.test001.Product
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import kotlin.test.assertTrue

@DisplayName("Explicit component list startup")
class ExplicitComponentListTest {
    @Test
    fun test001() {
        try {
            val components = assertDoesNotThrow {
                MauConFramework.start(listOf<Class<*>>(Included::class.java, ConfigurationA::class.java))
            }

            assertTrue(components.any { it is Included })
            assertTrue(components.any { it is ConfigurationA })
            assertTrue(components.any { it is Product })
            assertTrue(components.none { it is Excluded })
        } finally {
            MauConFramework.stop()
        }
    }
}
