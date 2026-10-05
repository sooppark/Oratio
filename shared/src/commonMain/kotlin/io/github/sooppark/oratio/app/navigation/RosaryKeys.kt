package io.github.sooppark.oratio.app.navigation

import kotlinx.serialization.Serializable

/**
 * F2 praying screen: the full-area bead counter, pushed on top of the start screen (`RosaryKey`).
 * It reads the rosary in progress from storage, so it carries no arguments and survives a restore.
 * The app shell hides the tab bar while it is on screen, so it is only ever on the 기도 tab's stack.
 */
@Serializable
internal data object RosaryPrayingKey : AppKey
