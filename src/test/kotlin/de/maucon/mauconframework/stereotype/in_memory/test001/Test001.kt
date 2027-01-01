package de.maucon.mauconframework.stereotype.in_memory.test001

import de.maucon.mauconframework.stereotype.Entity
import de.maucon.mauconframework.stereotype.extension.InMemoryMapRepository

data class TestEntity(
    override var id: Int,
    val value: Int
) : Entity<Int>

class TestRepository : InMemoryMapRepository<Int, TestEntity>()
