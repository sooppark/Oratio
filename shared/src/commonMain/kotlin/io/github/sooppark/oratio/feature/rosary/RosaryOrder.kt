package io.github.sooppark.oratio.feature.rosary

/** 탭 한 번이 지나가는 것(docs/02 §8-3). 실제 묵주의 알 하나, 또는 알이 없는 마무리 단계. */
internal enum class BeadKind { CROSS, LARGE, SMALL, END }

/** 묵주기도의 부분들을 순서대로. 저장되는 위치는 이 번호를 쓴다(core:data `RosaryProgress.section`). */
internal object RosarySection {
    const val OPENING = 0
    const val CLOSING = 6
    val DECADES = 1..5
    const val COUNT = 7
}

/**
  * 묵주기도의 탭 한 번: 사용자가 있는 알과 그 알에서 바치는 기도를 바치는 순서대로.
  * 자기 알이 없는 기도(영광송, 구원을 비는 기도)는 그 앞의 알에서 바치므로
  * 모든 단계가 정확히 탭 한 번이다.
 *
  * @property index [RosaryOrder.steps]에서의 위치(0부터).
  * @property bead [section] 안에서의 위치(0부터).
  * @property smallNumber 부분의 작은 알 중 몇 번째인지(1부터. 도입 1..3, 단 1..10). 아니면 null이다.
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

/** 순서 안내의 한 항목: 기도 하나와 연속으로 바치는 횟수. */
internal data class OrderItem(val title: String, val repeat: Int)

/** 기도 단위의 순서. "묵주기도 순서" 안내용: 도입, 한 단(다섯 번 바침), 마침. */
internal data class RosaryOrderSummary(
    val opening: List<OrderItem>,
    val decade: List<OrderItem>,
    val closing: List<OrderItem>,
)

/**
  * 탭으로 본 묵주기도 전체([steps], 순서대로)와 [summary]. 내용 JSON([parseRosaryOrder])에서
  * 만들며, 0..6의 모든 부분에 단계가 하나 이상 있다.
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
      * ([section], [bead])의 단계. 실패하지 않고 범위에 맞춘다. 이전 순서로 저장된 위치도
      * 묵주기도의 같은 부분에 머문다(부분은 0..6, 알은 그 부분 안으로).
     */
    fun indexOf(section: Int, bead: Int): Int {
        val inRange = section.coerceIn(RosarySection.OPENING, RosarySection.CLOSING)
        return sectionStart(inRange) + bead.coerceIn(0, sectionSize(inRange) - 1)
    }

    /** 단의 마지막 알이면 true. 그 알을 탭하면 단이 끝난다. */
    fun isDecadeEnd(index: Int): Boolean {
        val step = steps[index]
        return step.section in RosarySection.DECADES && step.bead == sectionSize(step.section) - 1
    }
}
