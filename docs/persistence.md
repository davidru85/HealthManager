# Persistence (Room)

The local cache is a Room database, `health_manager_database`, defined in
[data/database/AppDatabase.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/database/AppDatabase.kt).
It uses the **hybrid schema** from the spec: flat type-specific tables for fast queries, with
high-frequency sample lists serialized into JSON string columns.

Files:
[HealthEntities.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/database/HealthEntities.kt),
[HealthDaos.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/database/HealthDaos.kt),
[Converters.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/database/Converters.kt),
[Mappers.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/database/Mappers.kt),
[di/DatabaseModule.kt](../app/src/main/java/com/ruizurraca/healthmanager/di/DatabaseModule.kt).

## Tables

| Table | Entity | PK | Notable columns |
|-------|--------|----|-----------------|
| `steps_records` | `StepsEntity` | `id` | `startTime`, `endTime`, `count` |
| `weight_records` | `WeightEntity` | `id` | `time`, `weightKg` |
| `sleep_sessions` | `SleepEntity` | `id` | `durationMinutes`, **`stages` (JSON)** |
| `heart_rate_records` | `HeartRateEntity` | `id` | `minBpm`/`maxBpm`/`avgBpm`, **`samples` (JSON)** |
| `calories_records` | `CaloriesEntity` | `id` | `calories`, `type` (`"ACTIVE"`/`"BASAL"` string) |
| `exercise_sessions` | `ExerciseEntity` | `id` | `exerciseType`, `title?`, `notes?` |
| `sync_metadata` | `SyncMetadataEntity` | `category` | full-sync status/boundaries, `changesToken`, timestamps |

The PK is always the **Health Connect `metadata.id`** so upserts (`OnConflictStrategy.REPLACE`)
naturally dedup, and deletions (which only carry the id) work across tables.

## TypeConverters

[Converters.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/database/Converters.kt)
registers four conversions on `AppDatabase`:

- `Instant` ↔ `Long` (epoch millis) — used by every timestamp column.
- `List<HeartRateSample>` ↔ JSON `String` (kotlinx.serialization) — the `samples` column.
- `List<SleepStage>` ↔ JSON `String` — the `stages` column.

> The converters use a **bare `Json` instance** (`Json.encodeToString` / `decodeFromString`), not the
> DI-provided `Json`. That's fine for these self-contained types, but it means converter behavior is
> independent of the network `Json` config in [NetworkModule](../app/src/main/java/com/ruizurraca/healthmanager/di/NetworkModule.kt).

## DAOs

Each category DAO ([HealthDaos.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/database/HealthDaos.kt))
follows the same shape:
- `getXxxFlow(): Flow<List<Entity>>` — reactive, ordered by time DESC, for the UI.
- `getXxx(start, end): List<Entity>` (suspend) — range read for analysis.
- `insertXxx(records)` — `@Insert(onConflict = REPLACE)` batch upsert.
- `deleteXxx(ids)` — delete by id list.

`SyncMetadataDao` adds a flow + suspend getter, save (upsert), and `clearSyncMetadata`.

Cross-table delete and grouped batch inserts are coordinated at the repository / use-case level
inside `db.withTransaction { … }` (see
[HealthRepositoryImpl.deleteRecords](../app/src/main/java/com/ruizurraca/healthmanager/data/repository/HealthRepositoryImpl.kt)).

## Mappers

[Mappers.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/database/Mappers.kt) provides
`toEntity()` / `toDomain()` extension functions for each type. The repository maps **domain ↔ entity**
at the boundary so the rest of the data layer and all higher layers speak only `HealthRecord`. Note
`Calories.type` is an enum in the domain and a `String` in the entity — the mapper does that
conversion.

## ⚠️ Migrations — the most dangerous gotcha

- `AppDatabase` is at **`version = 2`** with **`exportSchema = false`**.
- `DatabaseModule` builds it with **`.fallbackToDestructiveMigration()`** — so a version bump
  **wipes and recreates the database**, silently dropping all cached health data.
- There are **no `Migration` objects** defined.
- The checked-in schema JSON under [app/schemas/](../app/schemas/) is **stale**: it documents a class
  named `…data.local.HealthDatabase` at version 1, which does **not** match the current
  `…data.database.AppDatabase` at version 2. Do not trust it as the current schema.

**Rules when changing the schema (entities, columns, converters):**
1. Bump `AppDatabase.version`.
2. Decide explicitly: is destructive reset acceptable here? For a cache that can be re-synced from
   Health Connect, destructive may be acceptable — but it forces a full re-import (up to 2 years) and
   resets all `sync_metadata`. Prefer a real `Migration` if the user would otherwise lose
   not-re-syncable state.
3. If you want schema verification/migration tests, set `exportSchema = true`, fix the
   `room.schemaLocation` wiring, and regenerate — but reconcile the stale `app/schemas` artifact
   first so it reflects `AppDatabase`.
4. Don't change entity field names/types casually — each is a schema change with the above
   consequences.

Room DAO behavior is covered by instrumented tests
([AppDatabaseTest](../app/src/androidTest/java/com/ruizurraca/healthmanager/data/database/AppDatabaseTest.kt))
and converter/mapper unit tests — see [testing.md](testing.md).
