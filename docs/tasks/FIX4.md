# Fourth analysis run (2026-12-31, `20261231_090351`): FIX-029 and FIX-030

Low-level specification of the two items of the run. Status lives **only** in `BACKLOG.md`. Evidence is in
`project_analysis/20261231_090351/` (not tracked): a screen recording and a screenshot.

Written against `main` at `5e53ad6d`. The code and tests below were applied once to a throwaway clone of that
commit, where the new tests failed as described and `./gradlew check` then passed. The clone was discarded:
**nothing here is implemented in the repository.**

## 0. Rules for both items

1. Read `AGENTS.md` and `docs/tasks/README.md` sections 1-3 first.
2. **One branch, two commits, one pull request.** Before the first edit, on an up-to-date `main`:
   `git checkout -b task/fix4-1-navigation-and-sleep-labels`. Commit 1 is FIX-029, commit 2 is FIX-030.
3. Commit messages carry **no** `Co-Authored-By` or any other AI credit (`AGENTS.md`, standing rule).
4. Do the steps in order. Do not merge steps, and do not "improve" nearby code.
5. If a block you must replace is not in the file exactly as written here, **STOP** and report the difference.
6. If a test does not fail (RED) or pass (GREEN) as stated, **STOP** and report the output verbatim. Never change
   an assertion, a number or a timeout to make it pass.
7. No new dependency, module, schema change or string resource is needed. If you think one is, **STOP**.
8. Never pipe Gradle output through `tail` or `head`; look for `BUILD SUCCESSFUL` or `BUILD FAILED`.

---

## FIX-029. A tap right after Back opens a step-day detail instead of the tapped section

### Observed

Recording: open Steps, go back, tap the Exercise card at once. "Steps detail" for Sunday 27 December opens.

### Root cause (confirmed by reading the library and by reproducing it)

1. On a pop, `NavHost` (navigation-compose 2.10.2) draws the **leaving** screen **above** the one being
   entered (`targetZIndex = initialZIndex - 1f`).
2. The leaving list fades out at once, so the dashboard looks ready, but the list stays composed until the
   container transform ends and **its rows still receive touches**.
3. The touch on the Exercise card therefore hits the invisible Steps row at that height (entry lifecycle
   `CREATED`, no longer the current destination). `onOpenDay` calls `openSingleTop` with no check, and the
   detail opens.
4. The window is long: the theme's bounds spring is `SpringSpec(dampingRatio = 0.8, stiffness = 200,
   visibilityThreshold = null)`, so it runs until it is 0.01 px from the target. Measured after Back:
   **1168 ms**; with a one-pixel threshold, **752 ms**.

The same applies to all five list screens with rows (steps, sleep, weight, exercise, heart rate). A second,
related hole: two different dashboard cards tapped together push two screens.

### Owner decision (2026-12-31)

**Keep the DESIGN §14.8 animation.** The leaving screen must not be able to navigate, and the window is
shortened. Accepted consequence: a tap made during the remaining ~0.75 s is **ignored** (the user taps again);
it does not open the tapped card, because the leaving screen is still on top of it. The rejected alternative was
an instant pop (no shrink, no predictive preview), which would let that tap through. Do not implement it.

### Files

| File | Change |
| --- | --- |
| `app/src/main/kotlin/com/ruizurraca/healthmanager/navigation/HmApp.kt` | add `openFrom`; 12 call sites |
| `app/src/main/kotlin/com/ruizurraca/healthmanager/navigation/SharedContainers.kt` | one-pixel spring threshold |
| `app/src/test/kotlin/com/ruizurraca/healthmanager/navigation/SourceGuardedNavigationTest.kt` | new |
| `app/src/test/kotlin/com/ruizurraca/healthmanager/navigation/NavSourceWiringTest.kt` | new |
| `docs/DESIGN.md` | §14.8, one paragraph |
| `BACKLOG.md` | status and **State** of FIX-029 |

`DetailRoutes.kt` does **not** change.

### Step 1. Add `openFrom` without the guard (so the tests can compile and fail properly)

In `HmApp.kt`, directly **after** the closing brace of `internal fun NavHostController.openSingleTop`, add:

```kotlin
internal fun NavHostController.openFrom(
    source: String,
    route: String,
) {
    openSingleTop(route)
}
```

### Step 2. Write the two tests

Create `app/src/test/kotlin/com/ruizurraca/healthmanager/navigation/SourceGuardedNavigationTest.kt` with exactly this content:

```kotlin
package com.ruizurraca.healthmanager.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.HealthDataType
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * FIX-029: while a screen leaves on Back it is still drawn above the dashboard and still receives
 * touches. A tap meant for a dashboard card landed on an invisible list row and opened its detail.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class SourceGuardedNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var rowTaps = 0

    private fun graph(): NavHostController {
        lateinit var nav: NavHostController
        composeRule.setContent {
            val controller = rememberNavController()
            nav = controller
            HmTheme {
                Surface(Modifier.fillMaxSize()) {
                    SharedTransitionLayout {
                        CompositionLocalProvider(LocalSharedTransitionScope provides this) { Host(controller) }
                    }
                }
            }
        }
        return nav
    }

    /** The same four transitions `HmApp` hands to its `NavHost`. */
    @Composable
    private fun Host(controller: NavHostController) {
        val transitions = HmNavTransitions(motion = MaterialTheme.motionScheme, offsetPx = 60)
        NavHost(
            navController = controller,
            startDestination = Routes.DASHBOARD,
            enterTransition = { transitions.enter(pattern()) },
            exitTransition = { transitions.exit(pattern()) },
            popEnterTransition = { transitions.popEnter(pattern()) },
            popExitTransition = { transitions.popExit(pattern()) },
        ) {
            composable(Routes.DASHBOARD) { Dashboard(controller, this) }
            composable(Routes.STEPS) { StepsList(controller, this) }
            composable(Routes.STEPS_DAY) { Text("day") }
            composable(Routes.EXERCISE) { Text("exercises") }
        }
    }

    private fun AnimatedContentTransitionScope<NavBackStackEntry>.pattern(): NavPattern =
        navPattern(initialState.destination.route, targetState.destination.route)

    @Composable
    private fun Modifier.stepsContainer(visibility: AnimatedVisibilityScope): Modifier =
        hmSharedContainer(
            key = SharedContainerKey.Metric(HealthDataType.STEPS),
            visibility = visibility,
            shape = MaterialTheme.shapes.large,
            spec = MaterialTheme.motionScheme.slowSpatialSpec(),
        )

    @Composable
    private fun Dashboard(
        controller: NavHostController,
        visibility: AnimatedVisibilityScope,
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .stepsContainer(visibility)
                    .fillMaxWidth()
                    .height(150.dp)
                    .testTag("card.steps")
                    .clickable { controller.openFrom(Routes.DASHBOARD, Routes.STEPS) },
            ) { Text("steps") }
            Spacer(Modifier.height(300.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .testTag("card.exercise")
                    .clickable { controller.openFrom(Routes.DASHBOARD, Routes.EXERCISE) },
            ) { Text("exercise") }
        }
    }

    @Composable
    private fun StepsList(
        controller: NavHostController,
        visibility: AnimatedVisibilityScope,
    ) {
        Box(Modifier.stepsContainer(visibility)) {
            Column(Modifier.fillMaxSize().testTag("steps.list")) {
                repeat(ROWS) {
                    Box(
                        Modifier.fillMaxWidth().height(60.dp).clickable {
                            rowTaps++
                            controller.openFrom(Routes.STEPS, Routes.STEPS_DAY)
                        },
                    ) { Text("row") }
                }
            }
        }
    }

    private fun openStepsAndStartBack(nav: NavHostController) {
        composeRule.onNodeWithTag("card.steps").performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { nav.popBackStack() }
    }

    @Test
    fun `given a list leaving on back when its invisible row is tapped then no detail opens`() {
        val nav = graph()
        openStepsAndStartBack(nav)
        composeRule.mainClock.advanceTimeBy(MID_TRANSITION_MS)

        // A raw touch on the root, at the height of the exercise card: hit testing decides who gets it.
        composeRule.onRoot().performTouchInput { click(percentOffset(x = 0.5f, y = 0.56f)) }
        composeRule.mainClock.advanceTimeBy(FRAME_MS)

        assertEquals(1, rowTaps, "the tap must reach the leaving list, or this test proves nothing")
        assertEquals(Routes.DASHBOARD, nav.currentBackStackEntry?.destination?.route)
    }

    @Test
    fun `given the dashboard when two cards are tapped at once then only the first opens`() {
        val nav = graph()
        composeRule.waitForIdle()

        composeRule.runOnUiThread {
            nav.openFrom(Routes.DASHBOARD, Routes.STEPS)
            nav.openFrom(Routes.DASHBOARD, Routes.EXERCISE)
        }
        composeRule.waitForIdle()

        assertEquals(Routes.STEPS, nav.currentBackStackEntry?.destination?.route)
    }

    @Test
    fun `given back from a list then the leaving screen is gone within 900 ms`() {
        val nav = graph()
        openStepsAndStartBack(nav)

        composeRule.mainClock.advanceTimeBy(SETTLED_MS)

        assertTrue(composeRule.onAllNodesWithTag("steps.list").fetchSemanticsNodes().isEmpty())
    }

    private companion object {
        const val ROWS = 20
        const val FRAME_MS = 32L
        const val MID_TRANSITION_MS = 400L
        const val SETTLED_MS = 900L
    }
}
```

Create `app/src/test/kotlin/com/ruizurraca/healthmanager/navigation/NavSourceWiringTest.kt` with exactly this content:

```kotlin
package com.ruizurraca.healthmanager.navigation

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * FIX-029: every screen that opens another one names itself, so a screen that already left cannot
 * navigate. The graph resolves its ViewModels through Hilt, so the guard is on the source.
 */
class NavSourceWiringTest {
    private val source = File("src/main/kotlin/com/ruizurraca/healthmanager/navigation/HmApp.kt").readText()

    @Test
    fun `given the graph then no callback opens a screen without naming its source`() {
        // The two that remain are the declaration of openSingleTop and the call inside openFrom.
        assertEquals(2, Regex("""openSingleTop\(""").findAll(source).count())
    }

    @Test
    fun `given the graph then the twelve navigations name their source`() {
        assertEquals(12, Regex("""navController\.openFrom\(Routes\.""").findAll(source).count())
    }
}
```

### Step 3. RED

```bash
./gradlew :app:testDebugUnitTest --tests '*SourceGuardedNavigationTest' --tests '*NavSourceWiringTest'
```

Expected: `BUILD FAILED`, **5 tests fail**:

| Test | Expected failure |
| --- | --- |
| `...invisible row is tapped then no detail opens` | `expected:<[dashboard]> but was:<[steps/{date}]>` |
| `...two cards are tapped at once...` | `expected:<[steps]> but was:<[exercise]>` |
| `...gone within 900 ms` | `Expected value to be true.` |
| `...no callback opens a screen without naming its source` | `expected:<2> but was:<14>` |
| `...the twelve navigations name their source` | `expected:<12> but was:<0>` |

### Step 4. Add the guard

In `HmApp.kt`, replace the whole function added in step 1 with:

```kotlin
/**
 * FIX-029: navigate only if [source] is still the screen on top. A screen leaving on Back stays drawn
 * above the dashboard, and keeps receiving touches, until its transition ends; without this a tap meant
 * for a dashboard card opened the detail of the invisible row under the finger. The check is on the
 * current route and not on `RESUMED`, so the dashboard can navigate while it is still animating in.
 */
internal fun NavHostController.openFrom(
    source: String,
    route: String,
) {
    if (currentBackStackEntry?.destination?.route == source) openSingleTop(route)
}
```

**Do not** write the condition with `Lifecycle.State.RESUMED`: during a pop the dashboard is only `STARTED`,
so that condition would also ignore taps on the dashboard until the animation ended.

### Step 5. Replace the 12 call sites in `HmGraph`

Old lines, in the `AppDashboardRoute(...)` call:

```kotlin
                onOpenSettings = { navController.openSingleTop(Routes.SETTINGS) },
                onOpenSteps = { navController.openSingleTop(Routes.STEPS) },
                onOpenSleep = { navController.openSingleTop(Routes.SLEEP) },
                onOpenWeight = { navController.openSingleTop(Routes.WEIGHT) },
                onOpenCalories = { navController.openSingleTop(Routes.CALORIES) },
                onOpenExercise = { navController.openSingleTop(Routes.EXERCISE) },
                onOpenHeartRate = { navController.openSingleTop(Routes.HEART_RATE) },
```

New lines:

```kotlin
                onOpenSettings = { navController.openFrom(Routes.DASHBOARD, Routes.SETTINGS) },
                onOpenSteps = { navController.openFrom(Routes.DASHBOARD, Routes.STEPS) },
                onOpenSleep = { navController.openFrom(Routes.DASHBOARD, Routes.SLEEP) },
                onOpenWeight = { navController.openFrom(Routes.DASHBOARD, Routes.WEIGHT) },
                onOpenCalories = { navController.openFrom(Routes.DASHBOARD, Routes.CALORIES) },
                onOpenExercise = { navController.openFrom(Routes.DASHBOARD, Routes.EXERCISE) },
                onOpenHeartRate = { navController.openFrom(Routes.DASHBOARD, Routes.HEART_RATE) },
```

Old lines, in the `metricRoutes(...)` call:

```kotlin
            onOpenSession = { navController.openSingleTop(Routes.sleepDetail(it)) },
            onOpenDay = { navController.openSingleTop(Routes.stepsDay(it)) },
            onOpenExercise = { navController.openSingleTop(Routes.exerciseDetail(it)) },
            onOpenHeartRateDay = { navController.openSingleTop(Routes.heartRateDay(it)) },
            onOpenWeightEntry = { navController.openSingleTop(Routes.weightDetail(it)) },
```

New lines:

```kotlin
            onOpenSession = { navController.openFrom(Routes.SLEEP, Routes.sleepDetail(it)) },
            onOpenDay = { navController.openFrom(Routes.STEPS, Routes.stepsDay(it)) },
            onOpenExercise = { navController.openFrom(Routes.EXERCISE, Routes.exerciseDetail(it)) },
            onOpenHeartRateDay = { navController.openFrom(Routes.HEART_RATE, Routes.heartRateDay(it)) },
            onOpenWeightEntry = { navController.openFrom(Routes.WEIGHT, Routes.weightDetail(it)) },
```

The first argument is the screen the tap comes **from**, the second the screen to open. Do not touch the
`navController.navigate(...)` calls of onboarding and of the data wipe, or `popIfResumed`.

### Step 6. Finish the spring at one pixel

In `SharedContainers.kt`:

1. Add the imports `androidx.compose.animation.core.SpringSpec` and `androidx.compose.animation.core.spring`.
2. In `hmSharedContainer`, after the line `val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()`
   add `val settled = spec.settlingAtOnePixel()`.
3. Replace `boundsTransform = BoundsTransform { _, _ -> spec },` with
   `boundsTransform = BoundsTransform { _, _ -> settled },`.
4. Add at the end of the file:

```kotlin
/**
 * FIX-029: the theme's bounds springs carry no visibility threshold, so they run until they are within a
 * hundredth of a pixel, long after they look still, and the leaving screen keeps taking touches all that
 * time. Same damping and stiffness, finished at one pixel.
 */
private fun FiniteAnimationSpec<Rect>.settlingAtOnePixel(): FiniteAnimationSpec<Rect> =
    if (this is SpringSpec<Rect>) spring(dampingRatio, stiffness, Rect(1f, 1f, 1f, 1f)) else this
```

`spec` is used for both dashboard ↔ list and row ↔ detail, so both get the threshold. That is intended.

### Step 7. GREEN, then the document

```bash
./gradlew spotlessApply
./gradlew :app:testDebugUnitTest detekt spotlessCheck
```

Expected: `BUILD SUCCESSFUL`, including the existing `NavTransitionTest` and `SingleTopNavigationTest`.

In `docs/DESIGN.md` §14.8, after the paragraph that starts **Container transform details.**, insert:

```markdown
**While a transition runs.** On a pop the library draws the leaving screen above the entering one, so its
invisible rows still receive touches. Every navigation therefore names the screen it comes from and is ignored
unless that screen is still the current destination (`openFrom`). The bounds springs finish at a one-pixel
visibility threshold, which keeps that window to about 0.75 s; a tap inside it is ignored (owner, 2026-12-31).
```

### Done when

- The five tests pass, and removing only the `if` in `openFrom` makes the first two navigation tests fail again
  (mutation check; restore it afterwards).
- `docs/DESIGN.md` has the paragraph and `./gradlew check` is green.
- **User action required:** on the phone, open Steps, go back and tap Exercise as fast as possible, several
  times, with the button and with the back gesture. A step detail must never open. An ignored first tap is the
  accepted behaviour. Record the result; do not claim it without the owner's run.

### Do not

- Do not remove or shorten the container transform, and do not change any `NavPattern`.
- Do not add delays, debounce timers or a transparent overlay.
- Do not add a `try`/`catch` or a flag in a ViewModel: this is a navigation-layer fix only.

### Known limit (not part of this item)

The other controls of a leaving screen (refresh, grant, "Load more") can still receive a touch during the
window. None of them navigates between screens.

---

## FIX-030. Night-progression stage names break mid-word on the sleep detail

### Observed

The screenshot shows "Despiert / o" and "Profund / o". They are in the **Night progression** block
(`Progresión nocturna`), directly under the "Stage proportion" bar, in the same card. The proportion bar itself
has no text.

### Root cause (confirmed by a test with native graphics)

`SleepProgression` in `SleepDetailScreen.kt` gives each name a fixed column, `LABEL_WIDTH = 44` dp. At font
scale 1.0 in Spanish "Despierto" and "Profundo" need two lines; at 2.0, three. English fits, but the name
touches its lane (there is no spacing).

### Decision

The column is as wide as the widest of the names, **measured** with the text style actually drawn, and there
is an 8 dp (`HmSpacing.grid`) gap before the lane. Not a bigger constant (it would break again with another
language or font scale), not an ellipsis, not a smaller font, not shorter strings.

### Files

| File | Change |
| --- | --- |
| `feature/sleep/src/main/kotlin/com/ruizurraca/healthmanager/feature/sleep/sleep/SleepDetailScreen.kt` | `SleepProgression` |
| `feature/sleep/src/test/kotlin/com/ruizurraca/healthmanager/feature/sleep/sleep/SleepProgressionLabelTest.kt` | new |
| `docs/DESIGN.md` | §14.7, one sentence |
| `BACKLOG.md` | status and **State** of FIX-030 |

No string changes. The existing previews of the screen are enough.

### Step 1. Add the two test tags only

In `SleepProgression`, replace:

```kotlin
                    modifier = Modifier.width(LABEL_WIDTH.dp),
                )
                Canvas(modifier = Modifier.fillMaxWidth().height(BLOCK_HEIGHT.dp)) {
```

with:

```kotlin
                    modifier = Modifier.width(LABEL_WIDTH.dp).testTag("sleep.detail.progression.label.${row.group.name.lowercase()}"),
                )
                Canvas(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(BLOCK_HEIGHT.dp)
                            .testTag("sleep.detail.progression.lane.${row.group.name.lowercase()}"),
                ) {
```

(The long line is temporary; step 4 replaces it.)

### Step 2. Write the test

Create `feature/sleep/src/test/kotlin/com/ruizurraca/healthmanager/feature/sleep/sleep/SleepProgressionLabelTest.kt` with exactly this content. `@GraphicsMode(NATIVE)` is
mandatory: without it Robolectric measures fake text and the test cannot fail.

```kotlin
package com.ruizurraca.healthmanager.feature.sleep.sleep

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * FIX-030: the night-progression labels sat in a fixed 44 dp column, so "Despierto" and "Profundo"
 * broke in the middle of the word. Native graphics is required: the legacy mode measures fake text.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "es-w411dp-h891dp-xhdpi")
class SleepProgressionLabelTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val night =
        SleepDetailUi(
            wakeDate = "Jueves, 31 de diciembre",
            times = "01:03 - 07:57",
            total = "6 h 41 min",
            hasStages = true,
            proportion = listOf(SleepStageGroup.LIGHT to 1f),
            progression = SleepStageGroup.entries.map { SleepProgressionRow(it, emptyList()) },
            breakdown = emptyList(),
        )

    private fun assertLabelsFit(fontScale: Float) {
        composeRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                HmTheme {
                    SleepDetailScreen(state = MetricsUiState.Content(night), onBack = {}, onRefresh = {})
                }
            }
        }

        val laneLefts =
            SleepStageGroup.entries.map { group ->
                val name = group.name.lowercase()
                val label =
                    composeRule.onNodeWithTag("sleep.detail.progression.label.$name", useUnmergedTree = true)
                val layouts = mutableListOf<TextLayoutResult>()
                label
                    .fetchSemanticsNode()
                    .config[SemanticsActions.GetTextLayoutResult]
                    .action
                    ?.invoke(layouts)
                assertEquals(1, layouts.single().lineCount, "$name wraps at font scale $fontScale")
                assertFalse(layouts.single().hasVisualOverflow, "$name is cut at font scale $fontScale")

                val lane =
                    composeRule.onNodeWithTag("sleep.detail.progression.lane.$name", useUnmergedTree = true)
                val laneBounds = lane.getUnclippedBoundsInRoot()
                assertTrue(laneBounds.left - label.getUnclippedBoundsInRoot().right >= 7.dp, "$name touches its lane")
                assertTrue(laneBounds.right - laneBounds.left >= 100.dp, "$name lane is too narrow")
                laneBounds.left
            }

        assertEquals(1, laneLefts.distinct().size, "the four lanes must start at the same x")
    }

    @Test
    fun `given the default font then every stage label is on one line`() = assertLabelsFit(fontScale = 1f)

    @Test
    fun `given font scale 1_5 then every stage label is on one line`() = assertLabelsFit(fontScale = 1.5f)

    @Test
    fun `given font scale 2 then every stage label is on one line`() = assertLabelsFit(fontScale = 2f)

    @Test
    @Config(qualifiers = "w411dp-h891dp-xhdpi")
    fun `given English then every stage label is on one line`() = assertLabelsFit(fontScale = 1f)
}
```

### Step 3. RED

```bash
./gradlew :feature:sleep:testDebugUnitTest --tests '*SleepProgressionLabelTest'
```

Expected: `BUILD FAILED`, **4 tests fail**: the three Spanish ones with `awake wraps at font scale ...
expected:<1> but was:<2>` (`<3>` at 1.5 and 2.0), the English one with `awake touches its lane`.

### Step 4. Measure the column

1. Add the imports `androidx.compose.material3.LocalTextStyle`, `androidx.compose.ui.platform.LocalDensity` and
   `androidx.compose.ui.text.rememberTextMeasurer`.
2. At the start of the body of `SleepProgression`, before `Column(`, add:

```kotlin
    // FIX-030: one column as wide as the longest name, measured, so no language or font scale breaks a
    // word and the four lanes still start at the same x.
    val labelStyle = LocalTextStyle.current.merge(HmType.caption)
    val labels = detail.progression.map { stringResource(it.group.label()) }
    val measurer = rememberTextMeasurer()
    val widest = labels.maxOfOrNull { measurer.measure(it, labelStyle, maxLines = 1).size.width } ?: 0
    val labelWidth = with(LocalDensity.current) { widest.toDp() }
```

3. Replace everything from `Row(verticalAlignment = Alignment.CenterVertically) {` down to and including the
   `) {` that opens the `Canvas` drawing block with:

```kotlin
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid),
            ) {
                Text(
                    text = stringResource(row.group.label()),
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier =
                        Modifier
                            .width(labelWidth)
                            .testTag("sleep.detail.progression.label.${row.group.name.lowercase()}"),
                )
                Canvas(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(BLOCK_HEIGHT.dp)
                            .testTag("sleep.detail.progression.lane.${row.group.name.lowercase()}"),
                ) {
```

   The lane uses `weight(1f)`, not `fillMaxWidth()`. The drawing code inside the `Canvas` does not change.
4. Delete the line `private const val LABEL_WIDTH = 44`.

### Step 5. GREEN, then the document

```bash
./gradlew spotlessApply
./gradlew :feature:sleep:testDebugUnitTest detekt spotlessCheck
```

Expected: `BUILD SUCCESSFUL`, including the existing `SleepDetailScreenTest`.

In `docs/DESIGN.md` §14.7, in the paragraph **Details.**, after the words `night-progression lanes 16 dp
high with 12 dp blocks of radius 6;` insert (rewrap the paragraph by hand):

```markdown
the stage-name column is as wide as the widest name (measured, never wrapped) with an 8 dp gap before the lane;
```

### Done when

- The four tests pass; `docs/DESIGN.md` has the sentence; `./gradlew check` is green.
- **User action required:** the owner checks the sleep detail in Spanish on the phone.

### Do not

- Do not change the Breakdown card, the proportion bar, the block sizes or the colours.

---

## Closing the run

After both commits:

1. `./gradlew check`, then `tools/ci-local.sh` (all twelve jobs `PASS`; the stamp must be for the final HEAD).
2. In `BACKLOG.md` set FIX-029 and FIX-030 to `[x]` with a dated **State** note, in the commit of each item. Say
   that the two device checks are still pending unless the owner has already reported them.
3. Push, open **one** pull request, run `tools/pr-gate.py`, and watch it (`AGENTS.md`, steps 5-11). Never merge it.
