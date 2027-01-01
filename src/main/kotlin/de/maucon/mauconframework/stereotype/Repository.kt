package de.maucon.mauconframework.stereotype

/** Read and write repository operations. */
interface Repository<ID, ENTITY : Entity<ID>>
    : ReadRepository<ID, ENTITY>, WriteRepository<ID, ENTITY>
