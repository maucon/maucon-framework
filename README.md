# maucon-framework [![Build](https://github.com/maucon/maucon-framework/actions/workflows/build_other.yml/badge.svg)](https://github.com/maucon/maucon-framework/actions/workflows/build_other.yml) [![Release](https://github.com/maucon/maucon-framework/actions/workflows/build_release.yml/badge.svg)](https://github.com/maucon/maucon-framework/actions/workflows/build_release.yml)

maucon-framework is a lightweight Kotlin/JVM library for annotation-driven dependency injection, command and query handling, event publishing, and repository stereotypes.

## Installation

> **Requires JDK 25.** Version 3.0.0 targets JDK 25 and its classes have major version 69, so applications must run on Java 25 or newer. Consumers on Java 21 or earlier fail at runtime with `UnsupportedClassVersionError`.

Add the GitHub Maven repository and the dependency:

```kotlin
repositories {
    maven {
        url = uri("https://maven.pkg.github.com/maucon/maucon-framework")
        credentials {
            username = "<GITHUB_USERNAME>"
            password = "<GITHUB_TOKEN>"
        }
    }
}

dependencies {
    implementation("de.maucon:maucon-framework:3.0.0")
}
```

## Quick Start

```kotlin
fun main() {
    val components = MauConFramework.start(MyApplication::class.java)
    try {
        // Use CommandGateway.apply(...), QueryGateway.query(...), and EventGateway.publish(...) here.
    } finally {
        MauConFramework.stop()
    }
}
```

`MauConFramework.start(baseClass)` scans the package of `baseClass` and its subpackages. Use `MauConFramework.start(listOf(MyService::class.java))` to start with an explicit component list instead; classes without `@Injectable` or `@Configuration` are ignored. Use `MauConFramework.start(baseClass, listOf(ExtraService::class.java))` to scan a package and add extra classes.

Startup registers event subscribers, command handlers, and query handlers first, then runs initializers. Registrations are process-wide until `MauConFramework.stop()` is called. Command, query, event, and initializer annotations are discovered on public methods only.

## Dependency Injection

```kotlin
@Injectable
class UserService(val repository: UserRepository)

@Configuration
class AppConfig {
    @Injectable
    fun userRepository(): UserRepository = ...
}
```

- **Named injection:** `@Injectable("name")` and `@Qualifier("name")` names are matched case-insensitively. A qualified dependency has no fallback to an unnamed component of the same type.
- **Logger injection:** `@Logging` injects an `org.slf4j.Logger` for the owning class.
- **Default arguments:** Kotlin default parameter values are used when no matching component exists for constructor and `@Injectable` factory method parameters. Default arguments are not applied to `@Initializer` parameters.
- **Initializers:** `@Initializer` methods run after components are created and handlers are registered. Lower priorities run first.
- **Lazy providers:** `Provider<T>` injects a runtime value or component without resolving it during startup. See below.
- Only public methods are discovered. `@Injectable` methods are only used as factory methods on `@Configuration` classes.

## Runtime Scopes and Lazy Providers

Runtime objects created after startup can be bound to a named scope and injected lazily with `Provider<T>`.

```kotlin
import de.maucon.mauconframework.di.Provider
import de.maucon.mauconframework.di.RuntimeScope

@Injectable
class ServerComponent(private val server: Provider<Server>) {
    fun start() = server.get()
}

val scope = RuntimeScope.open("runtime")
scope.bind(Server::class, server)
scope.bind(SavePath::class, savePath, "primary")
// Provider<Server>.get() now returns server.
scope.close()
```

- **Injection points:** `Provider<T>` works in constructors, `@Configuration` factory methods, and `@Initializer` parameters. `get()` resolves on every call and caches nothing.
- **Resolution order:** the most recently opened scope containing the exact requested type and qualifier wins; otherwise the unique component of that type is used. Missing values throw `UnresolvedDependencyException`; ambiguous component fallbacks throw `AmbiguousDependencyException`.
- **Qualifiers:** an unqualified provider only matches an unqualified binding. `@Qualifier("name")` on the provider parameter matches a binding with the same qualifier, ignoring case.
- **Scope lifetime:** `RuntimeScope.open(name)` rejects a name that is already open. `scope.bind(...)` and `scope.unbind(...)` fail while the scope is closed; duplicate bindings for the same type and qualifier throw `DuplicateBindingException`. `scope.close()` and `RuntimeScope.close(name)` are idempotent, clear bindings, and leave command, query, event, and initializer registrations intact. Reopening a closed name works.
- **Shutdown:** `MauConFramework.stop()` closes all open scopes and invalidates providers from that start, including component fallbacks. A restart creates new components and providers.
- **Thread safety:** scope operations and provider access are synchronized, and provider resolution has no stale cache.
- **Scope of the API:** per-scope component instances and per-scope handler registration are not included; the scope registry and binding model are intended to be extended for them.

## Command Handling

```kotlin
@Injectable
class MyCommandHandler {
    @CommandHandler(priority = 1)
    fun handle(command: MyCommand) {
        println("Handled command: $command")
    }
}

data class MyCommand(val data: String) : CancellableCommand()

val command = MyCommand("Hello")
CommandGateway.apply(command)
```

Handlers run in ascending priority order. `ignoreCancelled = true` skips a handler after the command has been cancelled. Handler failures are wrapped in `CommandExecutionException` with the original cause. Commands are side-effect-only; use queries for result-returning handlers.

## Query Handling

```kotlin
@Injectable
class FindUserHandler {
    @QueryHandler(priority = 1)
    fun handle(query: FindUserQuery): String = "User ${query.id}"
}

data class FindUserQuery(val id: String) : Query<String>

val name = QueryGateway.query(FindUserQuery("42"))
```

`Query<R>` declares the result type `R`. Handler methods must take one concrete, non-generic query type implementing `Query` and return a value matching `R`, including nullability; `Unit`-returning handlers, generic query parameter types, nullable results for non-null queries, and unresolvable generic return types are rejected during startup. Handlers run synchronously in ascending priority order, then by handler class and method name. Only public methods are discovered.

- `QueryGateway.query(query)` requires exactly one matching handler. It throws `QueryHandlerNotFoundException` when none is registered and `AmbiguousQueryHandlerException` when more than one matches.
- `QueryGateway.all(query)` returns results from every matching handler in priority order and may be empty.
- `QueryGateway.firstNotNull(query)` returns the first non-null result or `null`.
- `QueryGateway.reduce(query, accumulator)` combines all results in priority order and requires at least one handler.
- Handler failures are wrapped in `QueryExecutionException` with the original cause.

## Event System

```kotlin
@Injectable
class MyEventListener {
    @EventSubscriber
    fun on(event: MyEvent) {
        println("Received event: $event")
    }

    @EventSubscriber(async = true)
    fun onAsync(event: MyEvent) {
        println("Received event asynchronously: $event")
    }
}

data class MyEvent(val message: String)

EventGateway.publish(MyEvent("Hello Events"))
```

By default, subscribers run synchronously on the publishing thread. With `async = true`, a subscriber runs in the publishing coroutine scope instead. `EventGateway.publish(event)` uses a default scope backed by `Dispatchers.IO`; change it with `EventGateway.setDefaultDispatcher(dispatcher)` or pass a scope to `EventGateway.publish(event, scope)`. The configured dispatcher is preserved across `MauConFramework.stop()` and restarts. Subscriber failures are logged and do not propagate to the publisher.

## Repository Stereotypes

```kotlin
data class User(override var id: Int, val name: String) : Entity<Int>

class UserRepository : InMemoryMapRepository<Int, User>()

val repository = UserRepository()
repository.save(User(1, "Alice"))
repository.save(User(2, "Bob"))

println(repository.findAll())
println(repository.getById(1))
```

`InMemoryMapRepository` is thread-safe and backed by a `ConcurrentHashMap`.

## Lifecycle, Errors, and Diagnostics

- A failed `start()` restores prior command, query, and event registrations, deactivates the component session, and closes runtime scopes opened during that attempt. Scopes that were already open before the attempt stay open.
- `MauConFramework.stop()` clears command handlers, query handlers, and event subscribers, closes runtime scopes, invalidates providers and component snapshots, and resets the default event scope.
- `MauConFramework.clearCache()` clears cached scan and method metadata.
- `MauConFramework.diagnostics()` returns the registered command handlers, query handlers, and event subscribers, including source classes, methods, types, and priorities.
- Duplicate command, query, and event registrations are logged as warnings.
- Command, query, and initializer failures are framework exceptions with the original cause. Event subscriber runtime failures are logged.

## Changelog

See [CHANGELOG.md](CHANGELOG.md) for the 3.0.0 breaking changes and other release notes.

## License

GNU General Public License v3.0. See [LICENSE](LICENSE).
