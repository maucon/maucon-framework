# AGENTS.md

## Project summary

MauCon-Framework is a small, standalone **Kotlin/JVM framework library** (not an application) that combines:

- **Dependency injection** – annotation-driven component discovery, constructor injection, named qualifiers, logger injection, and priority-ordered initializers.
- **Command handling** – annotation-driven command handlers with priorities and cooperative cancellation.
- **Event handling** – annotation-driven synchronous/asynchronous event subscribers with coroutine support.
- **Repository stereotypes** – `Entity`, `ReadRepository`, `WriteRepository`, `Repository`, and an in-memory implementation.

The package root is `de.maucon.mauconframework`. Public entry points are the `MauConFramework` object, `MauConFrameworkContext`, the annotations, and the stereotype interfaces/classes. Most implementation classes are `internal`.

Coordinates: Maven group `de.maucon`, artifact/root project `maucon-framework`. The current version lives in `build.gradle.kts` and is the source of truth.

## Build and test

Requirements: JDK 25 (configured via `kotlin.jvmToolchain(25)` and the Foojay resolver). Use the Gradle wrapper.

```bash
./gradlew test          # compile and run the full JUnit 5 test suite
./gradlew build         # compile, test, and assemble
./gradlew printVersion  # print the project version
./gradlew publish       # publish to GitHub Packages; needs GITHUB_TOKEN (CI only)
```

There is no lint or formatting task beyond `kotlin.code.style=official` in `gradle.properties`. Keep generated output (`build/`, `.gradle/`) out of commits.

## Source layout

| Path | Purpose |
| --- | --- |
| `src/main/kotlin/de/maucon/mauconframework/MauConFramework.kt` | Startup entry point: scan/instantiate components, then run initializers, register events, register commands. |
| `src/main/kotlin/de/maucon/mauconframework/MauConFrameworkContext.kt` | Lifecycle context returned by `start`: owns components, command/event buses, and the event coroutine scope. |
| `.../di/annotation/` | DI annotations (`@Injectable`, `@Configuration`, `@Qualifier`, `@Logging`). |
| `.../di/data/` | Internal component and dependency descriptors. |
| `.../di/service/` | Component scanning, definition creation, dependency matching, injection, and logger resolution. |
| `.../di/exception/` | DI exceptions. |
| `.../command/` | Per-context `CommandBus`, `@CommandHandler`, and cancellable commands; registration lives under `command/service/`. |
| `.../event/` | Per-context `EventBus`, `@EventSubscriber`; registration lives under `event/service/`. |
| `.../initializer/` | `@Initializer`; `InitializerService` and related data live under `initializer/service/`. |
| `.../stereotype/` | Domain/repository abstractions and `InMemoryMapRepository`. |
| `src/test/kotlin/...` | One package per test scenario; each package contains a `TestNNN` entry class plus fixture components. Shared test helpers live under `.../testutil/`. |

## Startup and runtime model

`MauConFramework.start(baseClass)` scans the package of `baseClass` and its subpackages with `org.reflections` and returns a `MauConFrameworkContext`:

1. Finds classes annotated with `@Injectable` and `@Configuration`.
2. Builds a `ComponentDefinition` for every such class. For `@Configuration` classes, methods annotated with `@Injectable` also produce component definitions whose first dependency is the configuration instance itself. A class annotated with both annotations is registered once as a component, in addition to its factory methods.
3. Instantiates all components, resolving constructor parameters by type and optional `@Qualifier` name. A public Kotlin primary constructor is preferred, which avoids Kotlin's synthetic constructors for default parameters. `@Logging` injects an SLF4J `Logger` named for the class that owns the constructor/factory method and rejects non-`Logger` parameter types.
4. Runs `@Initializer` methods in ascending `priority` order.
5. Registers `@EventSubscriber` methods.
6. Registers `@CommandHandler` methods.

Components are singletons within their context. Each `start` call creates independent components, command handlers, event subscribers, and event scope; there is no process-wide registry. The context implements `Collection<Any>` by delegating to its `components` list for migration convenience. Component names (class simple names, factory method names, and qualifier values) are lowercased during resolution.

Qualified dependencies require an exact type and name match. Unqualified dependencies use a unique component of the requested type. An unmatched qualifier is an error and does not fall back to another component type match. Ambiguous matches throw `AmbiguousDependencyException`; missing matches throw `UnresolvedDependencyException`. Errors during resolution are wrapped in `ResolveComponentException`, and instantiation failures in `ComponentInstantiationException`.

### Commands

- Dispatch via `MauConFrameworkContext.dispatch(command)` or the context's `commandBus.dispatch(command)`.
- Handlers are selected by parameter-type assignability and sorted by ascending `priority`.
- If the command implements `Cancellable`, handlers with `ignoreCancelled = true` are skipped once it is cancelled. Re-check `isCancelled()` after each handler.
- Handler exceptions are wrapped in `CommandExecutionException` with the original cause. The same command instance is returned after dispatch.

### Events

- Publish via `MauConFrameworkContext.publish(event)` (the context-owned default `CoroutineScope`) or `publish(event, scope)`.
- Subscribers with `sync = true` run immediately on the calling thread; all others are launched in the given scope.
- Exceptions from subscribers are caught and logged, not propagated.
- `EventSubscriberData` and `CommandHandlerData` are public, but registration is normally performed by the framework services.

### Initializers

`@Initializer` methods run after all components are instantiated, sorted by ascending `priority`. Parameters are resolved from the already-created component instances; `@Qualifier` and `@Logging` work for initializer parameters as well (logger named for the component class). Missing parameters throw `InitializeMethodUnresolvedDependencyException`; invocation failures throw `InitializeMethodInvocationException` with the original cause.

### Lifecycle

`MauConFrameworkContext` is `AutoCloseable`. `close()` and its alias `stop()` are idempotent; they cancel the context's event scope and clear its command/event registries. `dispatch` and `publish` throw `IllegalStateException` after close. Contexts are independent, so closing one does not affect another. The context also exposes `commandBus` and `eventBus` for low-level operations.

## Important implementation constraints and pitfalls

- **Close contexts explicitly:** every started context owns an event coroutine scope. Use Kotlin's `use` block or call `close()`/`stop()`; `start` cleans up its scope and registrations if initialization fails.
- **Reflections scanning is package-based:** a test fixture placed in the same package path can be picked up by every test starting in that package. Keep test fixtures in the scenario's own package, and keep tests that share a package aware of all fixtures there.
- **Constructor selection:** `ComponentDefinitionCreator` prefers the public Kotlin primary constructor, then the first public non-synthetic constructor. Components with only secondary constructors still depend on JVM constructor order, so injectable classes should have a single public primary constructor.
- **Kotlin objects:** a Kotlin object is used directly as the component instance.
- **Registration is one-way:** components must be instantiated before `@Initializer`, event, and command registration occurs. There is no partial/dynamic component registration.
- **Public methods only:** command, event, and initializer discovery uses `Class.methods`, so only public methods (including inherited public methods) are scanned. Private or protected annotated methods are ignored.
- **Names are case-insensitive in practice:** injected names and qualifiers are lowercased before matching.
- **Exception wrapping:** check `cause` when asserting failures from `MauConFramework.start(...)`; tests expect `ResolveComponentException` at the top level for DI resolution errors. Command and initializer failures preserve the original cause rather than the reflection wrapper.
- **Per-context registries:** both buses use `CopyOnWriteArrayList`, so concurrent registration/dispatch does not corrupt their lists. Registrations are no longer static; each context still assumes startup registration is single-threaded.
- **Documentation sync:** `README.md` contains usage examples and a dependency version snippet. Keep it consistent with public API changes and the version in `build.gradle.kts` when relevant.

## Test conventions

Tests use JUnit 5 (`useJUnitPlatform()`) and `kotlin.test` assertions. Typical style:

- One scenario per package, with a top-level `object TestNNN` or class named after the scenario and an `@DisplayName`.
- Use `assertDoesNotThrow { MauConFramework.start(...) }` for valid configurations, and close contexts via `use` or in cleanup when the test creates a long-lived event scope.
- For error cases, assert the outer `ResolveComponentException` and inspect `exception.cause`.
- For asynchronous event tests, use `testutil.awaitCondition` instead of fixed delays, and use atomic counters when subscribers mutate shared state from different threads.
- Test source fixtures are part of the production scanning surface for their package, so keep them small and intentional.

When adding a new capability, add a test package that fully isolates its fixtures, and ensure `./gradlew test` passes before committing.

## CI and release flow

- `.github/workflows/build_other.yml` runs the tests on pushes to any branch except `release`.
- `.github/workflows/build_release.yml` runs on pushes to `release`: tests, publishes to GitHub Packages, reads `printVersion`, and creates a GitHub release tagged `v<version>`.
- The default branch is `master`; releases come from the `release` branch.
- GitHub Actions and Dependabot pins live under `.github/`. Dependabot checks Gradle weekly.
- Actions are pinned to commit SHAs; keep that style when updating workflows.

## Commit style

Recent history uses short, lowercase, imperative or noun-phrase messages (e.g. `update gradle wrapper`, `bump versions`, `add sync tests ...`). Keep commits focused and avoid mentioning generated files.
