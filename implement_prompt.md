# Health Manager Android App Prompt

The project is divided into two phases. Phase 1 delivers a fully functional app that reads Health Connect data and displays it to the user. Phase 2 adds AI-powered analysis on top of the existing foundation.

---

## Phase 1 — Read and Display Health Connect Data

In this phase, the app integrates with Health Connect to read health and fitness data, persists it locally in Room, and presents it to the user through a clean Compose UI. No AI integration is included in this phase.

### Phase 1 Objective

Create an Android app in Kotlin that reads health and fitness data from Health Connect, stores it locally using Room, and displays it organized by category in a reactive, user-friendly interface.

### Phase 1 Technical Requirements

- Use Kotlin.
- Use Jetpack Compose for the UI.
- Use Clean Architecture principles.
- Use Kotlin Flow for asynchronous and reactive data streams.
- Set the minimum SDK to API 28 or higher.
- Use Room as the local database.
- Use WorkManager for scheduled and background data synchronization.
- Use Hilt for dependency injection, including WorkManager (`@HiltWorker`) and Compose ViewModel integration.
- Use Gradle Version Catalogs (`libs.versions.toml`) to manage all library dependencies and plugin versions centrally.
- Update `.gitignore` with all project files and paths that should not be committed, including generated files, build outputs, IDE files, and any file that could contain secrets.

### Phase 1 Required Libraries

Use the following libraries where appropriate:

- KotlinX Serialization.
- Hilt for dependency injection (along with `androidx.hilt:hilt-navigation-compose` and `androidx.hilt:hilt-work`).
- DataStore, if it is useful for lightweight settings or app state.
- Jetpack Compose.
- Room.
- WorkManager for background synchronization.
- Health Connect client libraries.

### Phase 1 Architecture

Implement the project using a clear separation of concerns:

- **Presentation layer:**
    - Compose screens.
    - Hilt-injected ViewModels (`@HiltViewModel`).
    - UI state models.
    - User actions and navigation.
- **Domain layer:**
    - Use cases (pure Kotlin logic containing sync rules, calculations, and data processing).
    - Repository interfaces.
    - Domain models.
- **Data / Framework layer:**
    - WorkManager Worker definitions (`@HiltWorker` implementations) that execute Domain Use Cases.
    - Health Connect data sources (using `HealthConnectClient`).
    - Room entities, DAOs, and database.
    - Repository implementations.
    - Synchronization metadata storage.

### Phase 1 Health Connect Availability & Permissions

#### SDK Status Checks
Before requesting permissions or querying data, the app must check the Health Connect SDK availability status using `HealthConnectClient.getSdkStatus(context)`. The app must handle the following states:
1. `SDK_AVAILABLE`: Allow the user to proceed to permission request and data reading.
2. `SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED`: Show a clear user-facing screen or dialog with a button to redirect the user to the Google Play Store to install or update the Health Connect app.
3. `SDK_UNAVAILABLE`: Display a screen indicating that Health Connect is not supported on this device.

#### Permissions to Request
Request and handle all required Health Connect permissions for reading the following categories:

- Weight.
- Calories (Active Calories Burned and Basal Metabolic Rate).
- Heart rate.
- Steps.
- Sleep.
- Exercise activities.

The app must also request and handle permissions needed for:

- Background health data reads: `READ_HEALTH_DATA_IN_BACKGROUND`.
  > [!NOTE]
  > Background reading is highly restricted on the Google Play Store and requires a developer console declaration. For local development, implement this background permission but provide a manual foreground refresh option (pull-to-refresh) in the UI as a fallback.
- Reading historical data older than 30 days: `PERMISSION_READ_HEALTH_DATA_HISTORY`.
- Any additional Health Connect permissions required for the selected record types.

If permissions are denied or missing, the app must show a clear user-facing error or recovery state allowing the user to request permissions again.

### Phase 1 Health Data Categories

The app must read, store, and display as much relevant information as possible for these categories:

- Weight.
- Calories.
- Heart rate.
- Steps.
- Sleep.
- Exercise activities.

Do not limit the implementation to Health Connect's default 30-day read range when the required historical-read permission is available. The app should be designed to display the longest available history.

Use the Health Connect documentation as implementation guidance:

- https://developer.android.com/health-and-fitness/health-connect/read-data
- https://developer.android.com/health-and-fitness/health-connect/aggregate-data
- https://developer.android.com/health-and-fitness/health-connect/sync-data

### Phase 1 Local Persistence & Schema Design (Option A: Hybrid Schema)

Persist all retrieved health data in Room using a hybrid design optimized for performance and offline access:

1. **Type-Specific Flat Tables:** Store simple metric categories in separate flat tables (e.g. `steps_records`, `weight_records`, `sleep_sessions`, `exercise_sessions`, `calories_records`).
2. **Serialized Sample Lists:** For high-frequency sample data (such as the list of individual heart rate readings or GPS points in an activity record), store the primary record details (IDs, start/end timestamps, and statistics) as table columns, and serialize the detailed list of samples into a single `JSON` string column inside that table. Use a Room `TypeConverter` paired with KotlinX Serialization to serialize/deserialize this data.
3. **Common Record Fields:** For every stored Health Connect record, persist:
   - Health Connect `metadata.id` (as primary key to prevent duplication via upsert).
   - Health Connect `metadata.lastModifiedTime`.
   - Health Connect `metadata.dataOrigin.packageName` (to store source metadata).
4. **Synchronization Metadata:**
   - Maintain a `sync_metadata` table to track category identifiers, last successful sync timestamp, and changes tokens.

Ensure all Room database updates are performed inside database transactions (`@Transaction`) to optimize performance and prevent I/O overhead.

### Phase 1 Health Connect Data Reading Strategy

The app is strictly **read-only**; it does not write any data back to Health Connect. All data reading from Health Connect must follow these rules regardless of sync type:

- Perform every read on a background thread; never block the main thread.
- Use WorkManager to orchestrate all synchronization tasks (initial, incremental, and recovery).
- Use Health Connect's `HealthConnectClient` for read, aggregate, and changes-sync operations.
- Prefer aggregate/summarized queries over raw record queries wherever applicable (e.g., total steps per day, average heart rate per day, calories burned summary) since they return broader ranges with a single call and are significantly more efficient than fetching individual raw records.
- Use a single query call per category per sync cycle whenever possible. Do not issue separate Health Connect calls for overlapping data types within the same category unless Health Connect specifically requires it (e.g., heart rate aggregates for summary cannot include detailed per-second readings — in that case, document the tradeoff).
- Paginate or batch reads when the result set is large to avoid memory pressure. Process each batch and persist incrementally rather than accumulating everything in memory before writing.
- Batch Room writes: wrap all upserts for a single category sync inside a single database transaction to minimize I/O overhead. Do not persist records one by one.
- Avoid querying data that the app already has. For initial historical import, use stored sync metadata to resume incomplete windows. For later syncs, use Health Connect's Changes API instead of re-reading full date ranges.
- Cache Health Connect responses in memory during a single launch session to avoid redundant reads if the same data is requested multiple times (e.g., pull-to-refresh followed by category detail open).

#### Required Sync Metadata

Create sync metadata per health category and, where useful, per Health Connect record type.

The metadata must store:

- Category identifier.
- Health Connect record type.
- Last successful full-history sync status: not started, in progress, completed, or failed.
- Full-history sync start and end boundaries.
- Last successfully imported time window for resumable historical reads.
- Latest Health Connect changes token for the record type.
- Timestamp of the last successful incremental sync.
- Timestamp and reason of the last sync failure, if any.

For every locally stored Health Connect record, persist:

- Health Connect `metadata.id`.
- Health Connect `metadata.lastModifiedTime`, when available.
- Health Connect `metadata.dataOrigin.packageName`, when available.
- The Health Connect record type or local category that owns the record.

Storing the Health Connect record ID is mandatory because deletion changes may only provide the deleted record ID.

#### Scenario 1 — Initial Full Sync (First App Open or No Local Data)

Trigger: The app has no local records for a category, no completed full-history sync metadata, or the user has cleared all local data. This is executed via WorkManager.

1. Determine the applicable date range for the request. For the initial launch, fetch from the earliest available date in Health Connect up to now (the current date).
    - If historical-read permission (`PERMISSION_READ_HEALTH_DATA_HISTORY`) HAS been granted: query as far back as the user's Health Connect data exists. There is no artificial limit.
    - If historical-read permission has NOT been granted: query only the last 30 days, which is Android's default restriction for non-historical permissions. Document this limitation in the UI so the user understands the data range.
2. Before importing records for a category, obtain and store a Health Connect changes token for each relevant record type using `getChangesToken`. This token represents the baseline for future incremental syncs after the initial import.
3. Mark the category sync as in progress before the first Health Connect read. Store resumable import boundaries so an interrupted foreground sync can continue on the next app open instead of starting over.
4. Prioritize fetching aggregates first (more compact, faster) before attempting raw record reads (which are heavier). For categories like steps and calories, an aggregate query alone may be sufficient for summary screens. Raw record reads must still be used when the app needs source metadata, record IDs, detailed list rows, deletion-aware synchronization, or future AI/charting support.
5. Read large historical ranges in windows or pages. Use sensible windows such as daily or monthly ranges depending on the record type and expected volume:
   - High-volume data, such as heart rate samples, should use smaller windows.
   - Lower-volume data, such as weight records or sleep sessions, can use larger windows.
   - Aggregated daily summaries should be stored separately from raw records when both are useful.
6. Process Health Connect responses progressively. As soon as each page or time window arrives, normalize it and write it to Room inside a transaction. Do not wait for the entire history to load before persisting.
7. Upsert by Health Connect record ID when available. If storing aggregate rows that do not have a Health Connect record ID, use a deterministic unique key based on category, metric, source, and time bucket.
8. Update sync metadata after each successful window so the import can resume after cancellation, process death, permission interruption, or app restart.
9. After all records for a category are persisted, mark the full-history sync as completed and store the final imported boundary.
10. Immediately after the full-history import completes, call the Changes API once with the previously stored token and apply any upserts or deletions that occurred during the long initial import. Store the returned next changes token.

#### Scenario 2 — Incremental Sync & Token Recovery

Trigger: The app has completed a full-history sync for a category and has a stored Health Connect changes token for each relevant record type. This occurs via scheduled WorkManager tasks, when the app returns to the foreground, or when the user triggers a refresh.

1. **Incremental Update Flow:**
   - Load the stored changes token for each Health Connect record type.
   - Call Health Connect's `getChanges` using that token.
   - Loop while the response indicates more changes are available.
   - Persist the returned next changes token only after all changes in the current response have been successfully applied to Room.
2. **Process Changes in Room Transactions:**
   - For `UpsertionChange`, normalize the changed record and upsert it using its Health Connect `metadata.id`. Use `metadata.lastModifiedTime` to ignore stale updates if the local record is newer.
   - For `DeletionChange`, delete or tombstone the local row with the matching Health Connect record ID.
3. **Changes Token Expiration Recovery Flow:**
   - If calling `getChanges` throws an exception indicating the token is missing, invalid, expired (older than 30 days), or rejected by Health Connect:
     a. Clear the stored invalid changes token from local storage.
     b. Retrieve the last successful incremental sync timestamp from the `sync_metadata` table.
     c. Perform a time-based read from that timestamp up to the current time.
     d. Write the changes into Room, reconciling duplicates by their Health Connect record ID.
     e. Once completed, call `getChangesToken` to obtain and store a fresh changes token for future incremental syncs.
4. **Permission Revocation Handling:**
   - If a permission is revoked for a record type, do not delete existing local data automatically. Mark that record type as permission-blocked in sync metadata and show a UI recovery state so the user can grant the permission again.
5. **Legacy Sync Catch-up:**
   - If a category has some local data but no valid full-history sync metadata, run the initial full sync flow for that category.
6. **Efficiency Constraint:**
   - Incremental sync must not re-query the entire historical range when a valid changes token exists. Date-boundary reads are only a fallback for incomplete initial imports or token recovery.
7. **Reactive UI updates:**
   - After every successful incremental sync, update the last successful incremental sync timestamp and expose the refreshed data through Room-backed Flows.

#### Category Detail Screen — History Refresh Behavior

When the user navigates into a category's detail screen:

1. Always display locally stored data immediately from Room. Do not wait for any Health Connect call before rendering the list.
2. After rendering local data, inspect sync metadata for the current category.
3. If the category has never completed a full-history sync, trigger Scenario 1 via WorkManager and reflect new data reactively as Room batches arrive.
4. If the category has completed a full-history sync and has valid changes tokens, trigger Scenario 2 via WorkManager.
5. If the category has invalid or expired changes tokens, trigger the time-based recovery sync via WorkManager.

### Phase 1 Error Handling

Handle at least the following cases:

- Health Connect unavailable.
- Health Connect permissions denied.
- Historical-data permission denied.
- Background-read permission denied.
- Empty data for a category.
- Room read or write failures.

The UI should expose useful states for loading, success, empty data, recoverable errors, and unrecoverable errors.

---

## Phase 2 — Add AI-Powered Analysis (Interface & Dummy Adapter)

This phase extends the working app from Phase 1 by adding the infrastructure for AI-powered health analysis. The app defines a provider-agnostic interface, compiles structured historical data, and presents analysis reports rendered in Markdown. Concrete network-based AI adapters (e.g. OpenAI, Anthropic, Gemini) will be implemented in the future. In this phase, a **Dummy/Mock Provider** is created to simulate the AI interaction and verify the user flows.

### Phase 2 Objective

Create a provider-agnostic abstraction for AI health analysis, collect and serialize local Room health data into a structured payload, and display mock Markdown-rendered analysis reports in a new UI screen.

### Phase 2 Technical Requirements

- Provide a Dummy/Mock AI provider implementation that simulates network latency and returns detailed mock health analysis in Markdown format.
- If future platform integrations require API keys:
  - Store temporary development keys in `local.properties` and expose them via Gradle `BuildConfig`.
  - > [!CAUTION]
    > **Security Note:** Storing API keys inside the client app (even via `BuildConfig`) is insecure for production as they can be decompiled. A production release must route all requests through a secure backend proxy to keep keys safe on the server.
- Add Ktor for network communication dependencies, prepared for future implementation.

### Phase 2 Required Libraries

Add the following libraries on top of those from Phase 1:

- Ktor for network clients (setup and configuration for future adapters).

### Phase 2 Architecture Extensions

- **Domain layer:**
    - `AiAnalysisProvider` interface defining the contract for AI analysis.
    - Serializable models representing the request payload and response reports.
- **Data layer:**
    - `DummyAiAnalysisProvider` implementation of the domain interface.
    - Ktor client configurations.

### Phase 2 Main Screen AI Analysis Flow

The main screen must include a Floating Action Button. When tapped:

1. Collect all locally stored Room data from all six categories for the last 30 days.
2. Serialize this data into the structured JSON request payload.
3. Pass the payload to the active `AiAnalysisProvider` (configured to use the Dummy/Mock Provider for now).
4. The provider simulates an asynchronous load (e.g., delay of 1.5 seconds) and returns a detailed mock progress analysis.
5. Open a new screen that renders the Markdown response (using basic markdown styling to be finalized later).

### Phase 2 Category AI Analysis Flow

Each category detail screen must include a Floating Action Button. When tapped:

1. Collect all locally stored Room data for the current category.
2. Serialize the category data into the structured JSON request payload.
3. Pass the payload to the active `AiAnalysisProvider` (configured to use the Dummy/Mock Provider).
4. The provider simulates loading and returns a mock trend analysis for that specific category.
5. Open a new screen that renders the Markdown response.

### Phase 2 AI Provider Abstraction & Payload

The `AiAnalysisProvider` interface must support:
- Provider identification (ID, display name).
- Running an analysis request.
- Mapping exceptions to domain errors (e.g. network timeout, rate limit).

#### Structured AI Request Payload Schema
The payload sent to the analyzer must be structured, serializable, and adhere to this JSON format:
```json
{
  "userId": "string",
  "syncRange": {
    "startIso": "2026-04-27T00:00:00Z",
    "endIso": "2026-05-27T00:00:00Z"
  },
  "metrics": {
    "steps": [
      { "date": "2026-05-01", "totalCount": 8500 }
    ],
    "weight": [
      { "timeIso": "2026-05-01T08:00:00Z", "weightKg": 78.5 }
    ],
    "heartRateSummary": [
      { "date": "2026-05-01", "avgBpm": 72, "maxBpm": 145, "minBpm": 55 }
    ],
    "sleep": [
      { "date": "2026-05-01", "durationMinutes": 480 }
    ],
    "calories": [
      { "date": "2026-05-01", "activeKcal": 450, "basalKcal": 1800 }
    ],
    "activities": [
      { "date": "2026-05-01", "type": "Running", "durationMinutes": 45 }
    ]
  }
}
```

### Phase 2 Error Handling Extensions

Implement mock error states to test UI resilience:
- Simulated provider network failure.
- Simulated provider malformed response.

---

## Testing & Quality Assurance (Both Phases)

The project must follow a strict **Test-Driven Development (TDD)** strategy: developers should write unit or integration tests before implementing corresponding feature code.

### 1. Unit Testing
- **Presentation layer:** Write tests for ViewModels using Kotlin Coroutines test dispatchers to verify UI states (loading, success, error) and response to user actions.
- **Domain layer:** Test Use Cases (e.g. data processing logic, validation of sync states) with mock repositories.
- **Mocking:** Use **MockK** for mocking repository interfaces and the `HealthConnectClient`.

### 2. Room Database & Integration Testing
- Write integration tests for all Room DAOs using an in-memory Room database.
- Verify:
  - Correct upsert behavior (records are updated and no duplicate row is created).
  - Proper deletion/tombstoning logic.
  - Correct reactive Flow emission when data updates.

### 3. Static Analysis
- Integrate and run **Ktlint** and **Detekt** plugins to enforce consistent Kotlin code style and architectural boundaries (e.g. preventing platform code in the domain layer).

---

## Shared Build Validation (Both Phases)

After implementing each phase:

1. Run:

    ```bash
    ./gradlew build
    ```

2. Run all tests:

    ```bash
    ./gradlew test
    ```

3. Run static analysis:

    ```bash
    ./gradlew detekt ktlintCheck
    ```

4. Fix any errors and repeat until all checks pass successfully.

## Shared README

If the validation checks succeed for the phase being worked on, create or update a complete `README.md` in English.

The README must include:

- Project overview and phased approach.
- Main features per phase.
- Architecture summary (incorporating the Hilt DI structure).
- Required permissions.
- Health Connect setup notes and SDK checks.
- AI provider dummy configuration (Phase 2).
- Instructions on running Unit & Room tests.
- Static analysis command instructions.
- Notes about current limitations.
- Notes about planned future chart support.
