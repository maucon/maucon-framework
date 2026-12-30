package de.maucon.mauconframework.stereotype

/** Read-only repository operations. */
interface ReadRepository<ID, ENTITY : Entity<ID>> {
    /** Returns all entities. */
    fun findAll(): List<ENTITY>

    /** Returns the entity with [id], or null if it does not exist. */
    fun findById(id: ID): ENTITY?

    /** Returns the entity with [id], or throws if it does not exist. */
    fun getById(id: ID): ENTITY

    /** Returns whether an entity with [id] exists. */
    fun exists(id: ID): Boolean
}
