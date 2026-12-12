package com.sidequests.app.testing

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performSemanticsAction

/**
 * Clicks a node inside a ModalBottomSheet. Under Robolectric the sheet's window does not
 * receive injected touches, so this runs the node's click action directly: the same code a
 * real tap runs, without the touch dispatch. Outside sheets, use performClick().
 */
fun SemanticsNodeInteraction.tapInSheet(): SemanticsNodeInteraction =
    performSemanticsAction(SemanticsActions.OnClick)
