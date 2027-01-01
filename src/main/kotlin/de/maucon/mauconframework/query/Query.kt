package de.maucon.mauconframework.query

/**
 * Marker for query types handled by [QueryHandler] methods.
 *
 * The type argument is the result type returned by handlers and [QueryGateway].
 *
 * ```kotlin
 * data class FindUserQuery(val id: String) : Query<User>
 * ```
 *
 * @param R result type of the query.
 */
interface Query<out R>
