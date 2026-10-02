package io.github.sooppark.oratio.core.designsystem

/**
 * Accent colour set of the theme — a purely visual concept (docs/03 §2-2).
 *
 * This module does not know the liturgy: mapping a liturgical colour to an accent
 * (e.g. white → [Gold]) is done by a single function in `shared` (docs/03 §3-1).
 */
enum class OratioAccent {
    Green,
    Violet,
    Rose,
    Gold,
    Red,
}
