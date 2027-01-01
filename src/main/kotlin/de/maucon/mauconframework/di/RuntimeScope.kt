package de.maucon.mauconframework.di

import de.maucon.mauconframework.di.exception.DuplicateBindingException
import kotlin.reflect.KClass

/**
 * Named holder for runtime values that are created after application startup.
 *
 * Open a scope, bind values while it is open, and close it when the runtime objects
 * are no longer valid. Closing is idempotent, clears the bindings, and neither stops the
 * framework nor removes command, query, event, or initializer registrations. A closed
 * scope cannot be bound or unbound again, but a new scope with the same name can be opened.
 *
 * Lookup checks open scopes from the most recently opened to the oldest and matches the
 * exact type and qualifier. Primitive and boxed types address the same binding. An unqualified
 * lookup only matches an unqualified binding, and a qualified lookup matches the same
 * qualifier ignoring case. The first matching scope wins; without a match, providers fall
 * back to the unique component of the requested type.
 *
 * ```kotlin
 * val scope = RuntimeScope.open("runtime")
 * scope.bind(Server::class, server)
 * scope.bind<SavePath>(savePath, "primary")
 * // injected Provider<Server>.get() now returns server
 * scope.close()
 * ```
 *
 * @property name scope name, unique among currently open scopes.
 */
class RuntimeScope internal constructor(val name: String) {
    internal val bindings = HashMap<Class<*>, LinkedHashMap<String?, Any>>()

    @Volatile
    internal var closed = false

    /** Whether this scope is still open. */
    val isOpen: Boolean get() = !closed

    /** Whether this scope has been closed. */
    val isClosed: Boolean get() = closed

    /**
     * Binds [value] to [type] and an optional [qualifier].
     *
     * @throws DuplicateBindingException when the type and qualifier are already bound in this scope.
     * @throws IllegalStateException when the scope is closed.
     */
    fun <T : Any> bind(type: Class<T>, value: T, qualifier: String? = null) {
        RuntimeScopeRegistry.bind(this, type, value, qualifier)
    }

    /** Binds [value] to the reified type and an optional [qualifier]. */
    inline fun <reified T : Any> bind(value: T, qualifier: String? = null) {
        bind(T::class.java, value, qualifier)
    }

    /** Binds [value] to [type] and an optional [qualifier]. */
    fun <T : Any> bind(type: KClass<T>, value: T, qualifier: String? = null) {
        bind(type.java, value, qualifier)
    }

    /**
     * Removes a binding.
     *
     * @return `true` when a binding was removed.
     * @throws IllegalStateException when the scope is closed.
     */
    fun <T : Any> unbind(type: Class<T>, qualifier: String? = null): Boolean =
        RuntimeScopeRegistry.unbind(this, type, qualifier)

    /** Removes a binding for the reified type. */
    inline fun <reified T : Any> unbind(qualifier: String? = null): Boolean =
        unbind(T::class.java, qualifier)

    /** Removes a binding for [type]. */
    fun <T : Any> unbind(type: KClass<T>, qualifier: String? = null): Boolean =
        unbind(type.java, qualifier)

    /** Closes this scope, clearing its bindings and invalidating lookups. */
    fun close() {
        RuntimeScopeRegistry.close(this)
    }

    override fun toString(): String = "RuntimeScope(name='$name', open=$isOpen)"

    companion object {
        /**
         * Opens a new scope and makes it the highest-precedence scope.
         *
         * @throws IllegalArgumentException when [name] is blank.
         * @throws IllegalStateException when a scope with [name] is already open.
         */
        fun open(name: String): RuntimeScope = RuntimeScopeRegistry.open(name)

        /** Returns the open scope with [name], or `null`. */
        fun find(name: String): RuntimeScope? = RuntimeScopeRegistry.find(name)

        /** Closes the open scope with [name]. Returns `false` when no such scope is open. */
        fun close(name: String): Boolean = RuntimeScopeRegistry.close(name)

        /** Closes every open scope. Returns the number of scopes that were open. */
        fun closeAll(): Int = RuntimeScopeRegistry.closeAll()

        /** Returns open scopes from oldest to newest. */
        fun activeScopes(): List<RuntimeScope> = RuntimeScopeRegistry.activeScopes()
    }
}

internal object RuntimeScopeRegistry {
    private val lock = Any()
    private val scopes = ArrayList<RuntimeScope>()

    fun open(name: String): RuntimeScope = synchronized(lock) {
        require(name.isNotBlank()) { "Runtime scope name must not be blank" }
        check(scopes.none { it.name == name }) { "Runtime scope '$name' is already open" }
        RuntimeScope(name).also { scopes.add(it) }
    }

    fun find(name: String): RuntimeScope? = synchronized(lock) {
        scopes.firstOrNull { it.name == name }
    }

    fun close(name: String): Boolean = synchronized(lock) {
        val scope = scopes.firstOrNull { it.name == name } ?: return false
        closeLocked(scope)
        true
    }

    fun close(scope: RuntimeScope) {
        synchronized(lock) { closeLocked(scope) }
    }

    fun closeAll(): Int = synchronized(lock) {
        val count = scopes.size
        while (scopes.isNotEmpty()) closeLocked(scopes.last())
        count
    }

    fun activeScopes(): List<RuntimeScope> = synchronized(lock) { scopes.toList() }

    fun snapshot(): List<RuntimeScope> = synchronized(lock) { scopes.toList() }

    fun closeOpenedAfter(snapshot: List<RuntimeScope>): Int = synchronized(lock) {
        val opened = scopes.filterNot { it in snapshot }
        opened.forEach { closeLocked(it) }
        opened.size
    }

    fun bind(scope: RuntimeScope, type: Class<*>, value: Any, qualifier: String?) {
        synchronized(lock) {
            check(!scope.closed) { "Runtime scope '${scope.name}' is closed" }
            val normalizedType = canonicalType(type)
            val normalizedQualifier = qualifier?.lowercase()
            val typeBindings = scope.bindings.getOrPut(normalizedType) { LinkedHashMap() }

            if (normalizedQualifier in typeBindings) {
                throw DuplicateBindingException(
                    "Runtime scope '${scope.name}' already has a binding for ${describe(normalizedType, normalizedQualifier)}"
                )
            }

            typeBindings[normalizedQualifier] = value
        }
    }

    fun unbind(scope: RuntimeScope, type: Class<*>, qualifier: String?): Boolean {
        synchronized(lock) {
            check(!scope.closed) { "Runtime scope '${scope.name}' is closed" }
            val normalizedType = canonicalType(type)
            val typeBindings = scope.bindings[normalizedType] ?: return false
            val removed = typeBindings.remove(qualifier?.lowercase()) != null

            if (typeBindings.isEmpty()) scope.bindings.remove(normalizedType)
            return removed
        }
    }

    fun resolve(type: Class<*>, qualifier: String?): Any? = synchronized(lock) {
        val normalizedType = canonicalType(type)
        val normalizedQualifier = qualifier?.lowercase()

        for (index in scopes.indices.reversed()) {
            scopes[index].bindings[normalizedType]?.get(normalizedQualifier)?.let { return it }
        }

        return null
    }

    private fun closeLocked(scope: RuntimeScope) {
        scopes.remove(scope)
        scope.bindings.clear()
        scope.closed = true
    }

    private fun describe(type: Class<*>, qualifier: String?): String =
        if (qualifier == null) type.name else "${type.name} with qualifier '$qualifier'"
}
