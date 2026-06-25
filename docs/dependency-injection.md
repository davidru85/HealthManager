# Dependency Injection (Hilt)

All wiring is Hilt, installed in `SingletonComponent`. Four modules in
[di/](../app/src/main/java/com/ruizurraca/healthmanager/di/). The app is `@HiltAndroidApp`
([HealthManagerApplication](../app/src/main/java/com/ruizurraca/healthmanager/HealthManagerApplication.kt)),
the activity `@AndroidEntryPoint`, ViewModels `@HiltViewModel`, and the worker `@HiltWorker`.

## Modules at a glance

| Module | Kind | Provides / binds |
|--------|------|------------------|
| [DatabaseModule](../app/src/main/java/com/ruizurraca/healthmanager/di/DatabaseModule.kt) | `object` `@Provides` | `AppDatabase` (Room, `fallbackToDestructiveMigration`) + each DAO |
| [HealthModule](../app/src/main/java/com/ruizurraca/healthmanager/di/HealthModule.kt) | `abstract` `@Binds` | `HealthRepository`→Impl, `SyncMetadataRepository`→Impl |
| [NetworkModule](../app/src/main/java/com/ruizurraca/healthmanager/di/NetworkModule.kt) | `object` `@Provides` | `Json`, Ktor `HttpClient`, qualified `AiProviderConfig`s |
| [AppModule](../app/src/main/java/com/ruizurraca/healthmanager/di/AppModule.kt) | `abstract` + companion | `LocalAiProvider`, `AiAnalysisProvider`→Routing, `List<RemoteAiProvider>` |

## Patterns to follow

- **Bind an interface to its impl with `@Binds`** in an `abstract` module (`HealthModule`,
  `AppModule`). Use `@Provides` (`object` module) when you need to **construct** something (Room, Ktor,
  config data classes).
- **Singletons**: data sources, repositories, DB, HTTP client, and AI providers are `@Singleton`. DAOs
  are unscoped (cheap, derived from the singleton DB).
- **Qualifiers** distinguish same-typed dependencies. `AiProviderConfig` is provided twice, tagged
  `@GeminiConfig` / `@OpenRouterConfig`
  ([AiProviderQualifiers](../app/src/main/java/com/ruizurraca/healthmanager/data/ai/AiProviderQualifiers.kt)).
  Add a new qualifier when you introduce another same-typed binding.
- **Ordered multibinding via a provided `List`**: remote AI providers are a hand-built
  `List<RemoteAiProvider>` in `AppModule.provideRemoteAiProviders(...)`; **list order = fallback
  priority**. To add a vendor, add a parameter and append it — nothing else changes.
- **`@JvmSuppressWildcards`** is required where a `List<Interface>` is injected (see
  `RoutingAiAnalysisProvider`'s constructor) so Kotlin's wildcard generics match Dagger's binding.

## WorkManager + Hilt

`SyncWorker` is a `@HiltWorker` using `@AssistedInject` for `Context`/`WorkerParameters` and normal
injection for `SyncHealthDataUseCase`. This only works because `HealthManagerApplication` implements
`Configuration.Provider` and supplies the `HiltWorkerFactory`. If you add another worker, follow the
same `@HiltWorker` + `@AssistedInject` shape; do not instantiate workers manually.

## Adding a binding (checklist)

1. Pick the right module by responsibility (DB / repos / network / AI). Don't create a new module
   unless a genuinely new concern appears.
2. `@Binds` for interface→impl, `@Provides` for constructed objects.
3. Scope `@Singleton` if the instance should be shared app-wide (most infra is).
4. If two bindings share a type, add a qualifier.
5. Keep `domain` free of Hilt annotations beyond `@Inject` on use-case constructors — modules live in
   `di/` and `data/` only.
