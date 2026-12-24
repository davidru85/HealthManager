package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/**
 * DESIGN §3.9: the window is edge-to-edge and **no activity-wide padding insets it**. Each screen
 * wraps its content in [EdgeToEdgeContent], so a background can draw behind the system bars and a
 * scrolling screen can keep its last item reachable.
 *
 * The three side sets are functions rather than three copies of `safeDrawing` at three call sites, so a
 * screen cannot inset three sides out of four.
 */
object EdgeToEdge {
    /** The set a screen clears on every side: status bar, navigation bar, cutout. */
    @Composable
    fun insets(): WindowInsets = WindowInsets.safeDrawing

    /** A header or a footer needs the vertical bars; a side element needs the horizontal ones. */
    @Composable
    fun vertical(): WindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)

    /** Horizontal safe drawing plus the cutout a foldable or a landscape phone shows. */
    @Composable
    fun horizontalAndCutout(): WindowInsets =
        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).union(WindowInsets.displayCutout)
}

/**
 * The one way a screen clears the system bars.
 *
 * A wrapper node rather than a modifier on the screen's own root: two `testTag` modifiers on one node
 * resolve to whichever ran first, which silently dropped the screen's tag when the inset was added to
 * it. The tag here is on its own node, and the screen keeps its own.
 */
@Composable
fun EdgeToEdgeContent(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .windowInsetsPadding(EdgeToEdge.insets())
                .testTag("edge_to_edge.inset"),
    ) {
        content()
    }
}
