package de.maucon.mauconframework.testutil

import de.maucon.mauconframework.MauConFramework
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach

/**
 * Base class for tests that touch the framework's process-wide registrations.
 *
 * The framework intentionally keeps registrations in global state. Resetting it
 * before and after each test prevents ordering effects between tests.
 */
abstract class FrameworkTest {
    @BeforeEach
    fun resetFrameworkBeforeTest() {
        MauConFramework.stop()
    }

    @AfterEach
    fun resetFrameworkAfterTest() {
        MauConFramework.stop()
    }
}
