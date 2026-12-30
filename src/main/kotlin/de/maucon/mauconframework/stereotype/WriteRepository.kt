package de.maucon.mauconframework.stereotype

/** Write repository operations. */
interface WriteRepository<ID, ENTITY : Entity<ID>> {
    /** Saves [entity] and returns it. */
    fun save(entity: ENTITY): ENTITY

    /** Saves all [entities] and returns them. */
    fun saveAll(entities: Collection<ENTITY>): List<ENTITY>

    /** Deletes the entity with [id], returning it when present. */
    fun deleteById(id: ID): ENTITY?

    /** Deletes [entity], returning it when present. */
    fun delete(entity: ENTITY): ENTITY?
}
