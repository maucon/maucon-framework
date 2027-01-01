# Changelog

## 3.0.0 - Unreleased

### Breaking changes

- **JDK 25 is required.** The build targets JDK 25 and publishes classes with major version 69. Consumers on Java 21 or earlier fail at runtime with `UnsupportedClassVersionError`.
- **Event subscribers are synchronous by default.** The `sync` property was replaced by `async`: `@EventSubscriber(sync = true)` should become `@EventSubscriber`, and `@EventSubscriber(sync = false)` should become `@EventSubscriber(async = true)`. Asynchronous subscribers use a default scope on `Dispatchers.IO`.
- **Initializers run after handler registration.** `@Initializer` methods now run after event subscribers, command handlers, and query handlers are registered (previously they ran before registration), so they can dispatch commands, dispatch queries, and publish events.
- **Qualifier matching is strict.** A qualified dependency must match a component name (ignoring case); it no longer falls back to an unnamed component of the same type.
- **`InMemoryMapRepository` now requires a non-null ID.** The generic bound changed to `ID : Any`, and the protected backing map changed from a mutable `var MutableMap` to a `val ConcurrentHashMap`.

### Added

- Query handling with `Query`, `@QueryHandler`, and `QueryGateway`.
- Runtime scopes and lazy `Provider<T>` injection.
- Public diagnostics descriptors and `MauConFramework.diagnostics()`.
- Failed startup restores command, query, and event registrations and deactivates the startup's component session.

### Fixed

- Discovery ignores generated bridge and synthetic methods, so generic handler and initializer interfaces no longer register duplicate or invalid handlers.
- `Provider<T>` and `RuntimeScope` now treat primitive and boxed types as the same type, including reified and class-based bind/unbind calls.
- Failed startup closes runtime scopes opened during the attempt, preventing bindings from leaking into later starts; scopes opened before the attempt remain open.
