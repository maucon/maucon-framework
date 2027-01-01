package de.maucon.mauconframework.testutil

import kotlin.test.fail

/**
 * Polls [condition] until it becomes true or the timeout expires.
 *
 * Event subscribers run asynchronously, so tests must wait for their side
 * effects instead of relying on fixed delays.
 */
internal fun awaitCondition(
    timeoutMillis: Long = 5_000,
    description: String = "condition",
    condition: () -> Boolean
) {
    val deadline = System.nanoTime() + timeoutMillis * 1_000_000

    while (!condition()) {
        if (System.nanoTime() >= deadline) {
            fail("Timed out after ${timeoutMillis}ms waiting for $description")
        }
        Thread.sleep(10)
    }
}
