package de.maucon.mauconframework.stereotype.extension

import de.maucon.mauconframework.stereotype.Entity
import de.maucon.mauconframework.stereotype.Repository
import java.util.concurrent.ConcurrentHashMap

/**
 * Thread-safe in-memory [Repository] implementation.
 *
 * Entity identifiers must be non-null.
 *
 * ```kotlin
 * class UserRepository : InMemoryMapRepository<Int, User>()
 * ```
 */
abstract class InMemoryMapRepository<ID, ENTITY : Entity<ID>> : Repository<ID, ENTITY> {
    /** Backing map keyed by entity ID. */
    protected val map: ConcurrentHashMap<ID, ENTITY> = ConcurrentHashMap()

    override fun findAll(): List<ENTITY> = map.values.toList()
    override fun findById(id: ID): ENTITY? = map[id]

    /**
     * @param id entity identifier.
     * @return the matching entity.
     */
    override fun getById(id: ID): ENTITY = findById(id)!!

    override fun exists(id: ID): Boolean = map.containsKey(id)

    override fun save(entity: ENTITY): ENTITY = entity.also { map[entity.id] = entity }
    override fun saveAll(entities: Collection<ENTITY>): List<ENTITY> = entities.map { save(it) }

    override fun deleteById(id: ID): ENTITY? = map.remove(id)
    override fun delete(entity: ENTITY): ENTITY? = map.remove(entity.id)
}
