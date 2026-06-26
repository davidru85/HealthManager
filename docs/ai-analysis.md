# AI Analysis

Phase 2: generate Markdown health-analysis reports over the cached data through a
**provider-agnostic, fallback-routed** AI layer. The app prefers an **on-device** model, then falls
through an ordered chain of **remote** providers; the first success wins.

Files in [data/ai/](../app/src/main/java/com/ruizurraca/healthmanager/data/ai/):
`RoutingAiAnalysisProvider`, `AiCoreAnalysisProvider` (on-device), `GeminiRemoteAiAnalysisProvider`,
`ChatGptRemoteAiAnalysisProvider`, `OpenRouterRemoteAiAnalysisProvider`, `HealthAnalysisPromptBuilder`,
`AiPrompts`, `AiProviderConfig`, `AiProviderQualifiers`. Contracts live in
[domain/repository](../app/src/main/java/com/ruizurraca/healthmanager/domain/repository/)
(`AiAnalysisProvider`, `LocalAiProvider`, `RemoteAiProvider`).

## End-to-end flow

```
UI FAB ─▶ AiAnalysisViewModel ─▶ RequestAiAnalysisUseCase
            │                         │ reads Room, aggregates → AiAnalysisRequest (+ device language)
            │                         ▼
            │                   AiAnalysisProvider  (== RoutingAiAnalysisProvider via DI)
            │                         │ HealthAnalysisPromptBuilder + AiPrompts → localized prompt
            │                         ▼
            │      ┌─ LocalAiProvider (AiCore / Gemini Nano)  ── on-device first
            │      └─ remoteProviders: [Gemini, ChatGPT, OpenRouter]  ── ordered fallback chain
            ▼
   collects AiRoutingEvent (Attempt/Success/Failure) for live UI status
```

- [RequestAiAnalysisUseCase](../app/src/main/java/com/ruizurraca/healthmanager/domain/usecase/RequestAiAnalysisUseCase.kt)
  builds the payload: **dashboard → last 90 days; a single category → all history**
  (`Instant.EPOCH..now`). It aggregates records into compact daily rows (UTC grouping), and stamps
  `language` from `Locale.getDefault()`.
- [HealthAnalysisPromptBuilder](../app/src/main/java/com/ruizurraca/healthmanager/data/ai/HealthAnalysisPromptBuilder.kt)
  serializes the request to JSON and selects a prompt: `activityAnalysis` (if `activityId`),
  `categoryAnalysis` (if `category`), else `dashboardAnalysis`. The **same builder is shared by all
  real providers** so on-device and remote reports have the same structure and tone.
- [AiPrompts](../app/src/main/java/com/ruizurraca/healthmanager/data/ai/AiPrompts.kt) holds the prompt
  templates and bakes the device **language** into the instruction so the report comes back in the
  user's language (localization is prompt-driven, not resource-driven).

## Routing logic

[RoutingAiAnalysisProvider](../app/src/main/java/com/ruizurraca/healthmanager/data/ai/RoutingAiAnalysisProvider.kt)
implements `AiAnalysisProvider` and depends **only** on the `LocalAiProvider` and the injected
`List<RemoteAiProvider>` (order = priority). Logic in `analyzeHealthData(request, aiChoice)`:

1. Decide whether to try on-device: `aiChoice == LOCAL`, or `aiChoice == null && localProvider.isAvailable()`.
2. If trying local and it throws: emit `Failure`; **rethrow only if the user explicitly forced
   `LOCAL`**, otherwise fall through to remote.
3. Try each remote provider in order; first success returns. If all fail, throw the last error.
4. Emit `AiRoutingEvent.Attempt/Success/Failure` throughout (a `MutableSharedFlow`) so the UI can show
   which engine is being used and why one was skipped.

`aiChoice` (`AiChoice {LOCAL, REMOTE}`) lets the UI pin a path; `null` means "auto" (on-device if
available, else remote chain).

**Adding a vendor is pure DI** — implement `RemoteAiProvider`, append it to the list in
[AppModule.provideRemoteAiProviders](../app/src/main/java/com/ruizurraca/healthmanager/di/AppModule.kt);
the router and all call sites are untouched. See [recipes.md](recipes.md).

## Providers

- **On-device** — [AiCoreAnalysisProvider](../app/src/main/java/com/ruizurraca/healthmanager/data/ai/AiCoreAnalysisProvider.kt)
  uses Google AICore (Gemini Nano). `isAvailable()` gates whether it's tried. Bound as
  `LocalAiProvider` in `AppModule`.
- **Remote** — [GeminiRemoteAiAnalysisProvider](../app/src/main/java/com/ruizurraca/healthmanager/data/ai/GeminiRemoteAiAnalysisProvider.kt),
  [ChatGptRemoteAiAnalysisProvider](../app/src/main/java/com/ruizurraca/healthmanager/data/ai/ChatGptRemoteAiAnalysisProvider.kt),
  and [OpenRouterRemoteAiAnalysisProvider](../app/src/main/java/com/ruizurraca/healthmanager/data/ai/OpenRouterRemoteAiAnalysisProvider.kt)
  make Ktor HTTP calls. OpenRouter sends a `models` fallback list (`FALLBACK_MODELS`) so one
  throttled free model doesn't fail the whole call.

Each remote provider takes an [AiProviderConfig](../app/src/main/java/com/ruizurraca/healthmanager/data/ai/AiProviderConfig.kt)
(`baseUrl`, `model`, `apiKey`) supplied via qualified `@Provides` in
[NetworkModule](../app/src/main/java/com/ruizurraca/healthmanager/di/NetworkModule.kt) (qualifiers
`@GeminiConfig` / `@ChatGptConfig` / `@OpenRouterConfig` from
[AiProviderQualifiers](../app/src/main/java/com/ruizurraca/healthmanager/data/ai/AiProviderQualifiers.kt)).
`config.isConfigured` is false when the key is blank, so an unconfigured provider **no-ops / skips**
rather than crashing.

Current model choices (see comments in `NetworkModule`): Gemini uses `gemini-2.5-flash` on the
`v1beta` endpoint (the `2.0-flash` free tier returns permanent 429 for that key); OpenRouter uses
`google/gemma-4-31b-it:free`. Swap model ids there as availability changes.

## API keys — security rules

- Keys come from `local.properties` (`GEMINI_API_KEY`, `CHATGPT_API_KEY`, `OPENROUTER_API_KEY`) or the same-named env
  vars, read in [app/build.gradle.kts](../app/build.gradle.kts) and exposed as `BuildConfig` fields.
- **Never hardcode a key, never commit one, never log a key value.** `local.properties` is gitignored.
- A blank key ⇒ that provider reports unconfigured and is skipped by the router.
- **Client-embedded keys are insecure for production** (APKs can be decompiled). A production release
  must proxy AI calls through a secure backend. This is a known limitation, documented in
  [README.md](../README.md).

## HTTP client

[NetworkModule](../app/src/main/java/com/ruizurraca/healthmanager/di/NetworkModule.kt) provides a
singleton Ktor `HttpClient` (OkHttp engine) with `ContentNegotiation` (kotlinx JSON: `ignoreUnknownKeys`,
`isLenient`, `encodeDefaults`) and timeouts (request/socket 60s, connect 15s). Reuse this client and
`Json` for new remote providers rather than constructing your own.

## Output rendering

The response is `AiAnalysisResponse.markdownReport` (GitHub-flavored Markdown), rendered natively in
Compose by [AiAnalysisScreen](../app/src/main/java/com/ruizurraca/healthmanager/presentation/ui/AiAnalysisScreen.kt)
(headings, dividers, bullets). See [presentation.md](presentation.md).

## Testing

Providers, the prompt builder, prompts, the routing logic, and the config are unit-tested under
[test/data/ai](../app/src/test/java/com/ruizurraca/healthmanager/data/ai/) — remote providers use
Ktor's `MockEngine` (`ktor-client-mock`). Always add/adjust these when changing AI behavior.
