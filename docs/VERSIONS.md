# Approved library versions (D-03)

Decided 2026-12-13 by delegation (D-03). This table is the immutable input for `gradle/libs.versions.toml`; every entry was checked against the official artifact metadata on the date below, not against prose.

**Enforced, not trusted.** `verifyProjectRules` compares this table with `gradle/libs.versions.toml` and the
Gradle wrapper on every build, so a version bumped in the catalog without this table (or the reverse) fails
`./gradlew check` and the `rules` job. That check exists because the table had already drifted in six entries
—Gradle, AGP, Kotlin, KSP, Hilt and `androidx.sqlite`— while it still called itself the immutable input.

| Artifact | Version | Source checked | Constraint it satisfies |
| --- | --- | --- | --- |
| Gradle | 9.6.1 | `gradle/wrapper/gradle-wrapper.properties`; `services.gradle.org/versions/all` | The version AGP 9.5.3 requires; runs on JDK 21 |
| AGP | 9.5.3 | `dl.google.com/dl/android/maven2/com/android/tools/build/gradle/maven-metadata.xml`; AGP 9 release notes | Built-in Kotlin, `compileSdk 37` (ADR-023), `targetSdk 36`, `minSdk 34` |
| Kotlin | 2.3.21 | `repo1.maven.org/.../kotlin-gradle-plugin/maven-metadata.xml` | Supplied by AGP 9.5.3 built-in Kotlin; matched by KSP 2.3.15 |
| KSP | 2.3.15 | `repo1.maven.org/.../symbol-processing-gradle-plugin/maven-metadata.xml` | Matches Kotlin 2.3.21 |
| Compose BOM | 2026.12.00 | `dl.google.com/.../androidx/compose/compose-bom/maven-metadata.xml` | Material 3 1.5.0 and Compose UI from one BOM |
| Hilt | 2.61 | `repo1.maven.org/.../hilt-android-gradle-plugin/maven-metadata.xml` | First release whose plugin accepts AGP 9 |
| AndroidX Hilt | 1.4.0 | `dl.google.com/.../androidx/hilt/hilt-work/maven-metadata.xml`; `dl.google.com/.../androidx/hilt/hilt-lifecycle-viewmodel-compose/maven-metadata.xml` | `hilt-work` and `hilt-lifecycle-viewmodel-compose` |
| Room 3 | 3.0.3 | `dl.google.com/.../androidx/room3/room3-runtime/maven-metadata.xml` | `androidx.room3` 3.0.x as decided (ADR-004) |
| androidx.sqlite | 2.6.2 | `dl.google.com/.../androidx/sqlite/sqlite-framework/maven-metadata.xml` | `AndroidSQLiteDriver` for JVM tests and the pre-P9-06 path; production uses SQLCipher (P10-06 removed the unused `sqlite-bundled`) |
| WorkManager | 2.12.0 | `dl.google.com/.../androidx/work/work-runtime-ktx/maven-metadata.xml` | `work-runtime-ktx` + `work-testing` |
| DataStore | 1.3.0 | `dl.google.com/.../androidx/datastore/datastore-preferences/maven-metadata.xml` | D-06 |
| Lifecycle | 2.11.1 | `dl.google.com/.../androidx/lifecycle/lifecycle-process/maven-metadata.xml` | `lifecycle-process`, runtime/viewmodel Compose artifacts |
| Activity | 1.13.0 | `dl.google.com/.../androidx/activity/activity-compose/maven-metadata.xml` | `ComponentActivity` + `setContent` |
| Navigation | 2.10.2 | `dl.google.com/.../androidx/navigation/navigation-compose/maven-metadata.xml` | NavHost in P7-00b |
| core-ktx | 1.19.1 | `dl.google.com/.../androidx/core/core-ktx/maven-metadata.xml` | AndroidX baseline |
| Startup | 1.2.0 | `dl.google.com/.../androidx/startup/startup-runtime/maven-metadata.xml` | Needed to remove the WorkManager default initializer (P1-06) |
| connect-client | 1.1.0 | `dl.google.com/.../androidx/health/connect/connect-client/maven-metadata.xml` | Exactly 1.1.0 (ADR-005) |
| connect-testing | 1.0.0-alpha03 | `dl.google.com/.../androidx/health/connect/connect-testing/maven-metadata.xml` | Newest fake client that does not force `connect-client 1.2.0-alpha05` (ADR-005 keeps the client on 1.1.0; alpha04 resolves to 1.2.0-alpha05) |
| kotlinx-coroutines | 1.11.0 | `repo1.maven.org/.../kotlinx-coroutines-core/maven-metadata.xml` | core/android/test |
| Ktor | 3.6.3 | `repo1.maven.org/maven2/io/ktor/ktor-client-core/maven-metadata.xml` (2026-12-31) | `:core:ai` cloud clients, P19-09 |
| kotlinx-serialization-json | 1.11.0 | `repo1.maven.org/maven2/org/jetbrains/kotlinx/kotlinx-serialization-json/maven-metadata.xml` (2026-12-31) | Newest one built with Kotlin 2.3; plugin at the Kotlin version |
| ML Kit GenAI Prompt | 1.0.0 | `dl.google.com/android/maven2/com/google/mlkit/genai-prompt/maven-metadata.xml` (2026-12-31) | On-device model, P19-12 |
| JUnit 4 | 4.13.2 | `repo1.maven.org/.../junit/junit/maven-metadata.xml` | D-04 (no JUnit 5) |
| kotlin-test | 2.2.21 | Same as Kotlin | `kotlin-test` + `kotlin-test-junit` |
| AssertK | 0.28.1 | `repo1.maven.org/.../assertk/assertk/maven-metadata.xml` | Assertions |
| Turbine | 1.2.1 | `repo1.maven.org/.../turbine/turbine/maven-metadata.xml` | Flow tests |
| Robolectric | 4.18.1 | `repo1.maven.org/.../robolectric/robolectric/maven-metadata.xml` | JVM Android tests |
| androidx.test core / ext.junit / runner | 1.7.0 / 1.3.0 / 1.7.0 | `dl.google.com/.../androidx/test/*/maven-metadata.xml` | Instrumented and Robolectric support |
| detekt | 2.0.0-alpha.3 | `repo1.maven.org/maven2/dev/detekt/detekt-gradle-plugin/maven-metadata.xml` (2026-12-31) | D-05; alpha built with Kotlin 2.3.21, FIX-031 |
| Spotless | 8.12.0 | `repo1.maven.org/.../spotless-plugin-gradle/maven-metadata.xml` | D-05 |
| ktlint (engine used by Spotless) | 1.7.1 | `repo1.maven.org/.../ktlint/ktlint-cli/maven-metadata.xml` | Formatting rules |
| SQLCipher for Android | 4.22.0 | `repo1.maven.org/.../sqlcipher-android/maven-metadata.xml`; `javap` on the cached AAR | ADR-010/D-08, approved in P9-06 (V-07): `net.zetetic.database.sqlcipher.driver.SQLCipherDriver` implements `androidx.sqlite.SQLiteDriver` for Room 3 |
| Kover | 0.9.9 | `plugins.gradle.org/.../kover.gradle.plugin/maven-metadata.xml` | Coverage gates |

Deliberately absent: charts library (ADR-022 chose Vico, superseded by ADR-029: the charts are `Canvas`). SQLCipher was approved in P9-06 (V-07, ADR-010/D-08). Baseline Profile, Macrobenchmark and UiAutomator are in the catalog for P10 only. The Baseline Profile **Gradle plugin** is 1.5.0, not 1.4.1: 1.4.1 refuses AGP 9.5.3 (`Extension of type 'TestExtension' does not exist`) because it needs the `kotlin-android` plugin that AGP 9 removed, and 1.5.0 splits into producer and consumer plugins that configure on AGP 9. Decided by the owner on 2026-12-27 (P10-01).

Notes:

- AGP 9.5.3 with **built-in Kotlin** (no `kotlin-android` plugin). `android.builtInKotlin` stays at its default `true`; with it set to `false`, KSP 2.3.15 and AGP 9 refuse to configure together. The Compose compiler plugin and KSP are applied from the convention plugins as usual.
- `compileSdk` is **37** (ADR-023) while `targetSdk` stays 36 and `minSdk` 34. AndroidX releases published from 2026.07 declare `minCompileSdk = 37`, so the catalog can track current versions again.
- **`androidx.sqlite:sqlite-bundled` is gone** (P10-06): it was declared in three places and used by none, and removing it cut the debug APK from 49.00 MB to 44.90 MB. Production now opens the database through SQLCipher (P9-06), and JVM tests use `androidx.sqlite:sqlite-framework` (`AndroidSQLiteDriver`) because SQLCipher needs a native library that does not exist on the test JVM (V-05, V-07).
