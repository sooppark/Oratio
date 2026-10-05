package io.github.sooppark.oratio.feature.rosary

/** What one tap moves past (docs/02 §8-3): a bead of the physical rosary, or the closing step that has none. */
internal enum class BeadKind { CROSS, LARGE, SMALL, END }

/** The parts of a rosary, in order. Stored positions use these numbers (core:data `RosaryProgress.section`). */
internal object RosarySection {
    const val OPENING = 0
    const val CLOSING = 6
    val DECADES = 1..5
    const val COUNT = 7
}

/**
 * One tap of the rosary: the bead the user is on and what is said on it, in saying order.
 * Prayers without a bead of their own (영광송, 구원을 비는 기도) are said on the bead before them,
 * so every step is exactly one tap.
 *
 * @property index position in [RosaryOrder.steps], from 0.
 * @property bead position within [section], from 0.
 * @property smallNumber 1-based among the section's small beads (opening 1..3, decade 1..10), else null.
 */
internal data class RosaryStep(
    val index: Int,
    val section: Int,
    val bead: Int,
    val kind: BeadKind,
    val smallNumber: Int?,
    val prayerIds: List<String>,
    val prayerTitles: List<String>,
)

/** One line item of the order guide: a prayer and how many times it is said in a row. */
internal data class OrderItem(val title: String, val repeat: Int)

/** The order at prayer level, for the "묵주기도 순서" guide: the opening, one decade (said five times), the closing. */
internal data class RosaryOrderSummary(
    val opening: List<OrderItem>,
    val decade: List<OrderItem>,
    val closing: List<OrderItem>,
)

/**
 * The whole rosary as taps ([steps], in order) plus its [summary]. Built from the content JSON
 * ([parseRosaryOrder]); every section 0..6 has at least one step.
 */
internal class RosaryOrder(val steps: List<RosaryStep>, val summary: RosaryOrderSummary) {
    private val sectionStarts = IntArray(RosarySection.COUNT)
    private val sectionSizes = IntArray(RosarySection.COUNT)

    init {
        steps.forEachIndexed { index, step ->
            require(step.index == index) { "step $index carries index ${step.index}" }
            require(step.section in 0 until RosarySection.COUNT) { "step $index is in unknown section ${step.section}" }
            if (sectionSizes[step.section] == 0) sectionStarts[step.section] = index
            require(step.bead == sectionSizes[step.section]) { "step $index is out of order in section ${step.section}" }
            sectionSizes[step.section]++
        }
        (0 until RosarySection.COUNT).forEach { require(sectionSizes[it] > 0) { "section $it has no steps" } }
    }

    val lastIndex: Int get() = steps.lastIndex

    fun sectionStart(section: Int): Int = sectionStarts[section]

    fun sectionSize(section: Int): Int = sectionSizes[section]

    /**
     * The step at ([section], [bead]). Clamps instead of failing: a position saved under an older
     * order stays in the same part of the rosary (section into 0..6, bead into the section).
     */
    fun indexOf(section: Int, bead: Int): Int {
        val inRange = section.coerceIn(RosarySection.OPENING, RosarySection.CLOSING)
        return sectionStart(inRange) + bead.coerceIn(0, sectionSize(inRange) - 1)
    }

    /** True on the last bead of a decade: tapping it finishes the decade. */
    fun isDecadeEnd(index: Int): Boolean {
        val step = steps[index]
        return step.section in RosarySection.DECADES && step.bead == sectionSize(step.section) - 1
    }
}
