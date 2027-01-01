package de.maucon.mauconframework.stereotype

/** Write repository operations. */
interface WriteRepository<ID, ENTITY : Entity<ID>> {
    /**
     * @param entity entity to save.
     * @return the saved entity.
     */
    fun save(entity: ENTITY): ENTITY

    /**
     * @param entities entities to save.
     * @return the saved entities.
     */
    fun saveAll(entities: Collection<ENTITY>): List<ENTITY>

    /**
     * @param id entity identifier.
     * @return the deleted entity, or null.
     */
    fun deleteById(id: ID): ENTITY?

    /**
     * @param entity entity to delete.
     * @return the deleted entity, or null.
     */
    fun delete(entity: ENTITY): ENTITY?
}
