package de.maucon.mauconframework.stereotype.in_memory

import de.maucon.mauconframework.stereotype.in_memory.test001.TestEntity
import de.maucon.mauconframework.stereotype.in_memory.test001.TestRepository
import de.maucon.mauconframework.testutil.FrameworkTest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Thread-safe in-memory repository")
class InMemoryMapRepositoryTest : FrameworkTest() {
    @Test
    fun supportsConcurrentSavesAndDeletes() {
        val repository = TestRepository()
        val threadCount = 8
        val entriesPerThread = 250
        val executor = Executors.newFixedThreadPool(threadCount)

        try {
            val start = CountDownLatch(1)
            val saves = (0 until threadCount).map { thread ->
                executor.submit {
                    start.await()
                    repeat(entriesPerThread) { index ->
                        val id = thread * entriesPerThread + index
                        repository.save(TestEntity(id, index))
                    }
                }
            }

            start.countDown()
            saves.forEach { it.get(10, TimeUnit.SECONDS) }

            val expectedSize = threadCount * entriesPerThread
            assertEquals(expectedSize, repository.findAll().size)
            for (thread in 0 until threadCount) {
                val id = thread * entriesPerThread
                assertEquals(id, repository.getById(id).id)
            }

            val deleteStart = CountDownLatch(1)
            val deletes = (0 until threadCount).map { thread ->
                executor.submit {
                    deleteStart.await()
                    repeat(entriesPerThread) { index ->
                        val id = thread * entriesPerThread + index
                        repository.deleteById(id)
                    }
                }
            }

            deleteStart.countDown()
            deletes.forEach { it.get(10, TimeUnit.SECONDS) }

            assertTrue(repository.findAll().isEmpty())
        } finally {
            executor.shutdownNow()
        }
    }
}
