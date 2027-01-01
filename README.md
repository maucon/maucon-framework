# maucon-framework [![Build](https://github.com/maucon/maucon-framework/actions/workflows/build_other.yml/badge.svg)](https://github.com/maucon/maucon-framework/actions/workflows/build_other.yml) [![Release](https://github.com/maucon/maucon-framework/actions/workflows/build_release.yml/badge.svg)](https://github.com/maucon/maucon-framework/actions/workflows/build_release.yml)

maucon-framework is a lightweight Kotlin/JVM library for annotation-driven dependency injection, command and query handling, event publishing, and repository stereotypes.

## Installation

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
    implementation("de.maucon:maucon-framework:2.0.2")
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

- **Named injection:** `@Injectable("name")` and `@Qualifier("name")` must match exactly.
- **Logger injection:** `@Logging` injects an `org.slf4j.Logger` for the owning class.
- **Default arguments:** Kotlin default parameter values are used when no matching component exists.
- **Initializers:** `@Initializer` methods run after components are created and handlers are registered. Lower priorities run first.
- Only public methods are discovered. `@Injectable` methods are only used as factory methods on `@Configuration` classes.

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
}

data class MyEvent(val message: String)

EventGateway.publish(MyEvent("Hello Events"))
```

`sync = true` runs a subscriber on the publishing thread. Asynchronous subscribers run in the publishing coroutine scope. `EventGateway.publish(event)` uses a default scope backed by `Dispatchers.IO`; change it with `EventGateway.setDefaultDispatcher(dispatcher)` or pass a scope to `EventGateway.publish(event, scope)`. The configured dispatcher is preserved across `MauConFramework.stop()` and restarts. Subscriber failures are logged and do not propagate to the publisher.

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

- `MauConFramework.stop()` clears command handlers, query handlers, and event subscribers and resets the default event scope.
- `MauConFramework.clearCache()` clears cached scan and method metadata.
- `MauConFramework.diagnostics()` returns the registered command handlers, query handlers, and event subscribers, including source classes, methods, types, and priorities.
- Duplicate command, query, and event registrations are logged as warnings.
- Command, query, and initializer failures are framework exceptions with the original cause. Event subscriber runtime failures are logged.

## License

GNU General Public License v3.0. See [LICENSE](LICENSE).
