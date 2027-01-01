package de.maucon.mauconframework.stereotype

/** An entity with a unique identifier. */
interface Entity<ID> {
    /** Unique identifier. */
    var id: ID
}