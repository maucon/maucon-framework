# AGENTS.md

## Project summary

maucon-framework is a small, standalone **Kotlin/JVM framework library** (not an application) that combines:

- **Dependency injection** – annotation-driven component discovery, constructor injection, named qualifiers, logger
  injection, and priority-ordered initializers.
- **Command handling** – annotation-driven command handlers with priorities and cooperative cancellation.
- **Query handling** – annotation-driven, result-returning query handlers with priorities and aggregation.
- **Event handling** – annotation-driven synchronous/asynchronous event subscribers with coroutine support.
- **Repository stereotypes** – `Entity`, `ReadRepository`, `WriteRepository`, `Repository`, and an in-memory
  implementation.

The package root is `de.maucon.mauconframework`. Public entry points are the `MauConFramework` object, `CommandGateway`,
`QueryGateway`, `EventGateway`, `FrameworkDiagnostics` and its descriptor types, the annotations, and the stereotype
interfaces/classes. Most implementation classes are `internal`.

Coordinates: Maven group `de.maucon`, artifact/root project `maucon-framework`. The current version lives in
`build.gradle.kts` and is the source of truth. The project is licensed under GPL-3.0.

## Build and test

Requirements: JDK 25 (configured via `kotlin.jvmToolchain(25)` and the Foojay resolver). Use the Gradle wrapper.

```bash
./gradlew test          # compile and run the full JUnit 5 test suite
./gradlew build         # compile, test, and assemble
./gradlew printVersion  # print the project version
./gradlew publish       # publish to GitHub Packages; needs GITHUB_TOKEN (CI only)
```

There is no lint or formatting task beyond `kotlin.code.style=official` in `gradle.properties`. Keep generated output
(`build/`, `.gradle/`) out of commits.

## Source layout

| Path                                                           | Purpose                                                                                                                                                                             |
|----------------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `src/main/kotlin/de/maucon/mauconframework/MauConFramework.kt` | Startup/shutdown entry point: scan, instantiate, register, initialize, stop, clear caches, and diagnostics.                                                                       |
| `.../di/annotation/`                                           | DI annotations (`@Injectable`, `@Configuration`, `@Qualifier`, `@Logging`).                                                                                                         |
| `.../di/data/`                                                 | Internal component and dependency descriptors.                                                                                                                                      |
| `.../di/service/`                                              | Component scanning/caching, definition creation, dependency graph/index, injection, and logger resolution.                                                                          |
| `.../di/exception/`                                            | DI and scan exceptions.                                                                                                                                                             |
| `.../command/`                                                 | `CommandGateway`, `CommandBus`, `@CommandHandler`, handler descriptors, and cancellable commands; registration lives under `command/service/`.                                      |
| `.../query/`                                                   | `Query`, `QueryGateway`, `QueryBus`, `@QueryHandler`, handler descriptors; registration lives under `query/service/`.                                                               |
| `.../event/`                                                   | `EventGateway`, `EventBus`, `@EventSubscriber`, subscriber descriptors; registration lives under `event/service/`.                                                                  |
| `.../initializer/`                                             | `@Initializer`; `InitializerService` and related data live under `initializer/service/`.                                                                                            |
| `.../reflection/`                                              | Internal method-handle invoker and reflection exception unwrapping helpers.                                                                                                         |
| `.../stereotype/`                                              | Domain/repository abstractions and the thread-safe `InMemoryMapRepository`.                                                                                                         |
| `src/test/kotlin/...`                                          | One package per test scenario, containing its fixture classes and a descriptive test class. Shared helpers such as `FrameworkTest` and `awaitCondition` live under `.../testutil/`. |

## Startup and runtime model

`MauConFramework.start(baseClass)` scans the package of `baseClass` and its subpackages with `ClassGraph`.
`MauConFramework.start(componentClasses)` bypasses scanning and processes exactly the supplied `@Injectable` and
`@Configuration` classes. `MauConFramework.start(baseClass, componentClasses)` scans the package and adds the supplied
classes.

For the scanning overload:

1. Finds classes annotated with `@Injectable` and `@Configuration`.
2. Builds a `ComponentDefinition` for every such class. For `@Configuration` classes, methods annotated with
   `@Injectable` also produce component definitions whose first dependency is the configuration instance itself. A class
   annotated with both annotations is registered once as a component, in addition to its factory methods.
3. Instantiates all components, resolving constructor parameters by type and optional `@Qualifier` name. A public Kotlin
   primary constructor is preferred; the selected Kotlin constructor may use default parameter values when no matching
   component exists. `@Logging` injects an SLF4J `Logger` named for the class that owns the constructor/factory method
   and rejects non-`Logger` parameter types.
4. Registers `@EventSubscriber` methods.
5. Registers `@CommandHandler` methods.
6. Registers `@QueryHandler` methods.
7. Runs `@Initializer` methods, so an initializer can dispatch commands, dispatch queries, and publish events.

Components are singletons for the lifetime of a start. Registrations are process-wide until `MauConFramework.stop()` is
called; `start()` remains additive by design. `clearCache()` clears cached scan and method metadata. Component names
(class simple names, factory method names, and qualifier values) are lowercased during resolution.

Qualified dependencies require an exact type and name match. Unqualified dependencies use a unique component of the
requested type. An unmatched qualifier is an error and does not fall back to another component type match. Ambiguous
matches throw `AmbiguousDependencyException`; missing matches throw `UnresolvedDependencyException`. Errors during
resolution are wrapped in `ResolveComponentException`, instantiation failures in `ComponentInstantiationException`, and
classpath scan failures in `ComponentScanException`. Kotlin default parameter values are honored for unresolved optional
parameters on the selected constructor and on `@Injectable` factory methods.

### Commands

- Dispatch via `CommandGateway.apply(command)` or `CommandBus.dispatch(command)`.
- Handlers are selected by parameter-type assignability and sorted by ascending `priority`, then by handler class name,
  method name, and command type name.
- If the command implements `Cancellable`, handlers with `ignoreCancelled = true` are skipped once it is cancelled.
  Re-check `isCancelled()` after each handler.
- Handler exceptions are wrapped in `CommandExecutionException` with the original cause. The same command instance is
  returned after dispatch.
- Dispatch lookups are cached per command type and invalidated when registrations change. Duplicate registrations are
  warned about.

### Queries

- Public API: `Query<R>` marker, `@QueryHandler(priority = Int.MAX_VALUE)`, and `QueryGateway` with `query`, `all`,
  `firstNotNull`, and `reduce`.
- `query(query)` requires exactly one matching handler; `all` returns every result in order (possibly empty);
  `firstNotNull` returns the first non-null result or `null`; `reduce` combines all results and requires a handler.
- Handlers are selected by query-type assignability and sorted by ascending `priority`, then handler class name,
  method name, and query type name. Dispatch is synchronous.
- Handlers must take a concrete, non-generic query type and return a value matching the query result type, including
  nullability; `Unit`-returning handlers, invalid parameter counts, non-`Query` parameters, nullable results for
  non-null queries, unresolvable generic return types, and malformed signatures are rejected at registration.
- Handler exceptions are wrapped in `QueryExecutionException` with the original cause. Missing handlers for `query()`
  and `reduce()` throw `QueryHandlerNotFoundException`; multiple handlers for `query()` throw
  `AmbiguousQueryHandlerException`.
- Dispatch lookups are cached per query type. Duplicate registrations are warned about. Commands remain
  side-effect-only.

### Events

- Publish via `EventGateway.publish(event)` (default shared `CoroutineScope` on `Dispatchers.IO`) or
  `publish(event, scope)`. The default dispatcher can be changed with `EventGateway.setDefaultDispatcher(dispatcher)`.
- Subscribers run immediately on the calling thread by default; those with `async = true` are launched in the given scope.
- Subscribers are ordered deterministically by subscriber class name, method name, and event type name.
- Exceptions from subscribers are caught and logged, not propagated.
- `EventSubscriberData`, `CommandHandlerData`, and `QueryHandlerData` are public, but registration is normally
  performed by the framework services. Duplicate registrations are warned about.

### Initializers

`@Initializer` methods run after all components are instantiated and after event subscribers, command handlers, and
query handlers are registered, sorted by ascending `priority`, then component type name and method name. Parameters are
resolved from the already-created component instances; `@Qualifier` and `@Logging` work for initializer parameters as
well (logger named for the component class). Missing parameters throw `InitializeMethodUnresolvedDependencyException`;
invocation failures throw `InitializeMethodInvocationException` with the original cause.

## Important implementation constraints and pitfalls

- **Global static registries:** `CommandBus`, `QueryBus`, and `EventBus` hold process-wide registries. `start()` is
  additive by design; use `MauConFramework.stop()` between independent starts. Failed startup restores the pre-start
  command/query/event snapshot, deactivates the session, and closes runtime scopes opened during the attempt.
  Duplicate command/query/event registrations are logged as warnings.
- **Classpath scanning is package-based:** a test fixture placed in the same package path can be picked up by every test
  starting in that package. Keep test fixtures in the scenario's own package, and keep tests that share a package aware
  of all fixtures there.
- **Constructor selection:** `ComponentDefinitionCreator` prefers the public Kotlin primary constructor, then the first
  public non-synthetic constructor. Default arguments are honored for the selected constructor and factory methods;
  selection between multiple secondary constructors still depends on JVM constructor order.
- **Kotlin objects:** a Kotlin object is used directly as the component instance.
- **Registration is one-way:** components must be instantiated before event, command, query, and initializer
  registration occurs. There is no partial/dynamic component registration API beyond direct bus registration.
- **Public methods only:** command, query, event, and initializer discovery uses `Class.methods`, so only public methods
  (including inherited public methods) are scanned. Private or protected annotated methods and generated bridge or
  synthetic methods are ignored. This is also noted in the annotation KDoc.
- **Names are case-insensitive in practice:** injected names and qualifiers are lowercased before matching.
- **Exception wrapping:** all framework failures extend `MauConFrameworkException`. DI resolution errors are wrapped in
  `ResolveComponentException`, instantiation failures in `ComponentInstantiationException`, scan failures in
  `ComponentScanException`, command failures in `CommandExecutionException`, query failures in
  `QueryExecutionException`, and initializer failures in `InitializeMethodInvocationException`. Command, query, and
  initializer failures preserve the original cause rather than a reflection wrapper; event subscriber runtime failures
  are logged and not propagated.
- **Deterministic ordering:** command handlers, query handlers, event subscribers, and initializers sort by their
  documented stable identifiers after priority. Component scan results are sorted by class name.
- **Caching:** ClassGraph scans, `ComponentDefinition`s, component dependency indexes, and command/query/event/initializer
  method metadata are cached. Call `MauConFramework.clearCache()` if the classpath or classes change at runtime.
- **Diagnostics:** `MauConFramework.diagnostics()`, `CommandBus.describeHandlers()`, `QueryBus.describeHandlers()`, and
  `EventBus.describeSubscribers()` expose registered contracts without exposing handler lambdas.
- **Thread safety:** command/query/event registration uses synchronized immutable state snapshots, dispatch/subscriber
  lookups use per-type caches, and `InMemoryMapRepository` uses a `ConcurrentHashMap`.
- **Documentation sync:** keep KDoc short and focused on public behavior. Document discovery and ordering limits on the
  relevant annotations. Update `README.md` when public behavior or usage changes, and keep its dependency version
  consistent with `build.gradle.kts`.

## Test conventions

Tests use JUnit 5 (`useJUnitPlatform()`) and `kotlin.test` assertions. Typical style:

- One scenario per package, with a descriptive test class and test method names plus an `@DisplayName`.
- Test classes extend `testutil.FrameworkTest`, which stops the framework before and after every test to isolate
  process-wide registrations and the event scope. Call `stop()` explicitly only when the test is verifying lifecycle
  behavior.
- Use `assertDoesNotThrow { MauConFramework.start(...) }` for valid configurations.
- For error cases, assert the outer framework exception and inspect `exception.cause`; DI resolution errors use
  `ResolveComponentException` as the outer exception.
- For asynchronous event tests, use `testutil.awaitCondition` instead of fixed delays, and use atomic counters when
  subscribers mutate shared state from different threads.
- Test source fixtures are part of the production scanning surface for their package, so keep them small and
  intentional. Tests that need separate fixture types should use their own package.

When adding a new capability, add a test package that fully isolates its fixtures, and ensure `./gradlew test` passes
before committing.

## CI and release flow

- `.github/workflows/build_other.yml` runs `./gradlew build` on pushes to any branch except `release`.
- `.github/workflows/build_release.yml` runs on pushes to `release`: builds, publishes to GitHub Packages, reads
  `printVersion`, and creates a GitHub release tagged `v<version>`.
- The default branch is `master`; releases come from the `release` branch.
- GitHub Actions and Dependabot pins live under `.github/`. Dependabot checks Gradle and GitHub Actions weekly.
- Actions are pinned to commit SHAs; keep that style when updating workflows.

## Commit style

Recent history uses short, lowercase, imperative or noun-phrase messages (e.g. `update gradle wrapper`, `bump versions`,
`add sync tests ...`). Keep commits focused and avoid mentioning generated files.
