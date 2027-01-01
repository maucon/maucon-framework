package de.maucon.mauconframework.stereotype

/** Read-only repository operations. */
interface ReadRepository<ID, ENTITY : Entity<ID>> {
    /** @return all entities. */
    fun findAll(): List<ENTITY>

    /**
     * @param id entity identifier.
     * @return the matching entity, or null.
     */
    fun findById(id: ID): ENTITY?

    /**
     * @param id entity identifier.
     * @return the matching entity.
     */
    fun getById(id: ID): ENTITY

    /**
     * @param id entity identifier.
     * @return whether the entity exists.
     */
    fun exists(id: ID): Boolean
}
