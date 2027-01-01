package de.maucon.mauconframework.runtime_scope

import de.maucon.mauconframework.MauConFramework
import de.maucon.mauconframework.di.RuntimeScope
import de.maucon.mauconframework.di.exception.DuplicateBindingException
import de.maucon.mauconframework.di.exception.UnresolvedDependencyException
import de.maucon.mauconframework.runtime_scope.test004.Test004
import de.maucon.mauconframework.runtime_scope.test004.Token
import de.maucon.mauconframework.runtime_scope.test004.TokenConsumer
import de.maucon.mauconframework.testutil.FrameworkTest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("Runtime scope concurrency")
class RuntimeScopeConcurrencyTest : FrameworkTest() {
    private fun consumer(): TokenConsumer =
        MauConFramework.start(Test004::class.java).filterIsInstance<TokenConsumer>().single()

    @Test
    fun duplicateBindingsAreAtomicAcrossThreads() {
        val consumer = consumer()
        val scope = RuntimeScope.open("duplicates")
        val threads = 8
        val executor = Executors.newFixedThreadPool(threads)
        val ready = CountDownLatch(threads)
        val start = CountDownLatch(1)
        val successes = AtomicInteger()
        val duplicates = AtomicInteger()
        val winner = AtomicInteger(-1)
        val unexpected = ConcurrentLinkedQueue<Throwable>()

        try {
            val futures = (0 until threads).map { index ->
                executor.submit {
                    ready.countDown()
                    start.await()
                    try {
                        scope.bind(Token::class, Token(index))
                        successes.incrementAndGet()
                        winner.set(index)
                    } catch (e: DuplicateBindingException) {
                        duplicates.incrementAndGet()
                    } catch (t: Throwable) {
                        unexpected.add(t)
                    }
                }
            }

            assertTrue(ready.await(5, TimeUnit.SECONDS))
            start.countDown()
            futures.forEach { it.get(10, TimeUnit.SECONDS) }

            assertTrue(unexpected.isEmpty(), unexpected.joinToString())
            assertEquals(1, successes.get())
            assertEquals(threads - 1, duplicates.get())
            assertEquals(winner.get(), consumer.token.get().value)
        } finally {
            executor.shutdownNow()
            scope.close()
        }
    }

    @Test
    fun providerReadsStayConsistentWhileBindingsChange() {
        val consumer = consumer()
        val scope = RuntimeScope.open("reads")
        scope.bind<Token>(Token(0))
        val executor = Executors.newFixedThreadPool(5)
        val running = AtomicBoolean(true)
        val failures = ConcurrentLinkedQueue<Throwable>()
        val seen = ConcurrentHashMap.newKeySet<Int>()

        try {
            val readers = (0 until 4).map {
                executor.submit {
                    while (running.get()) {
                        try {
                            seen.add(consumer.token.get().value)
                        } catch (e: UnresolvedDependencyException) {
                            // The writer may be between unbind and bind.
                        } catch (t: Throwable) {
                            failures.add(t)
                        }
                    }
                }
            }
            val writer = executor.submit {
                repeat(500) { index ->
                    check(scope.unbind<Token>())
                    scope.bind<Token>(Token(index + 1))
                    Thread.yield()
                }
            }

            writer.get(20, TimeUnit.SECONDS)
            running.set(false)
            readers.forEach { it.get(20, TimeUnit.SECONDS) }

            assertTrue(failures.isEmpty(), failures.joinToString())
            assertEquals(500, consumer.token.get().value)
            assertTrue(seen.isNotEmpty())
        } finally {
            executor.shutdownNow()
            scope.close()
        }
    }

    @Test
    fun openCloseCyclesDoNotLeaveStaleValues() {
        val consumer = consumer()
        val executor = Executors.newFixedThreadPool(5)
        val running = AtomicBoolean(true)
        val failures = ConcurrentLinkedQueue<Throwable>()
        val current = AtomicReference<RuntimeScope?>()

        try {
            val readers = (0 until 4).map {
                executor.submit {
                    while (running.get()) {
                        try {
                            consumer.token.get()
                        } catch (e: UnresolvedDependencyException) {
                            // The scope may be between close and open.
                        } catch (t: Throwable) {
                            failures.add(t)
                        }
                    }
                }
            }
            val writer = executor.submit {
                repeat(150) { index ->
                    current.get()?.close()
                    val scope = RuntimeScope.open("cycle")
                    current.set(scope)
                    scope.bind<Token>(Token(index + 1))
                    Thread.yield()
                }
            }

            writer.get(20, TimeUnit.SECONDS)
            running.set(false)
            readers.forEach { it.get(20, TimeUnit.SECONDS) }

            assertTrue(failures.isEmpty(), failures.joinToString())
            val finalScope = assertNotNull(current.get())
            assertTrue(finalScope.isOpen)
            assertEquals(150, consumer.token.get().value)
            finalScope.close()
            assertThrows<UnresolvedDependencyException> { consumer.token.get() }
        } finally {
            executor.shutdownNow()
            RuntimeScope.closeAll()
        }
    }
}
