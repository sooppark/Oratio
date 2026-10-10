package io.github.sooppark.oratio.feature.rosary

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** 번들된 묵주기도 순서. 처음 쓸 때 한 번 파싱한다. */
internal object RosaryContent {
    val order: RosaryOrder by lazy { parseRosaryOrder(ROSARY_ORDER_JSON) }
}

/**
 * 묵주기도 순서 콘텐츠 파일(docs/04 §6-1 스키마, `category = "rosary-order"`). id와 이름별 기도문, 그리고 알 묶음으로 된
 * 순서를 담는다. 기도문이 `approved`가 되기 전에는 기도 본문을 담지 않는다.
 */
@Serializable
internal data class RosaryOrderDocument(
    val schemaVersion: Int,
    val id: String,
    val title: String,
    val category: String,
    val locale: String,
    val licenseStatus: LicenseStatus,
    val copyAllowed: Boolean,
    val reviewStatus: ReviewStatus,
    val prayers: List<PrayerDto>,
    val order: OrderDto,
    val source: String?,
    val copyright: String?,
)

/** docs/04 §6-1: `approved` 콘텐츠만 기도 본문을 보여 줄 수 있다. */
@Serializable
internal enum class LicenseStatus {
    @SerialName("approved") APPROVED,
    @SerialName("pending") PENDING,
    @SerialName("placeholder") PLACEHOLDER,
}

/** 순서와 이름에 대한 영적 지도자의 검토(docs/02 §8-3). */
@Serializable
internal enum class ReviewStatus {
    @SerialName("draft") DRAFT,
    @SerialName("approved") APPROVED,
}

@Serializable
internal data class PrayerDto(
    val id: String,
    val title: String,
    val licenseStatus: LicenseStatus,
    val blocks: List<BlockDto> = emptyList(),
)

/** 기도 본문 블록(docs/04 §6-1). P0에서는 하나도 싣지 않는다. */
@Serializable
internal data class BlockDto(val type: String, val text: String)

/** [decade]를 [opening]과 [closing] 사이에서 [decades]번 바친다. */
@Serializable
internal data class OrderDto(
    val opening: List<GroupDto>,
    val decade: List<GroupDto>,
    val decades: Int,
    val closing: List<GroupDto>,
)

/** 한 [bead]에서 차례로 바치는 [prayers]를 [repeat]번 연달아 바친다. `none` 알은 앞의 알에 붙는다. */
@Serializable
internal data class GroupDto(val bead: BeadDto, val prayers: List<String>, val repeat: Int = 1)

@Serializable
internal enum class BeadDto {
    @SerialName("cross") CROSS,
    @SerialName("large") LARGE,
    @SerialName("small") SMALL,
    @SerialName("end") END,
    @SerialName("none") NONE,
}

/** 엄격하게 읽는다. 이 버전이 모르는 키는 오류이므로 오타가 필드를 조용히 떨어뜨리지 못한다. */
private val ContentJson = Json

/** [json]을 검사 없이 읽는다. 검사와 평탄화는 [parseRosaryOrder]가 한다. */
internal fun decodeRosaryOrderDocument(json: String): RosaryOrderDocument =
    ContentJson.decodeFromString(RosaryOrderDocument.serializer(), json)

/**
 * [json]이 설명하는 묵주기도의 탭들.
 *
 * 기도하는 사람을 오도할 것을 [IllegalArgumentException]으로 거부한다. 승인된 라이선스가 없는 기도 본문,
 * 모르는 기도를 가리키는 묶음, 1 미만의 반복 횟수, 5가 아닌 단 수, 앞에 알이 없는 알 없는 묶음이다.
 *
 * 평탄화: `cross`, `large`, `small`, `end` 묶음은 각각 `repeat`개의 단계를 만든다. `none` 묶음의 기도문은
 * 그 앞 단계에서 바친다. 단은 1..5 구간으로 내보낸다.
 */
internal fun parseRosaryOrder(json: String): RosaryOrder {
    val document = decodeRosaryOrderDocument(json)
    val titles = document.prayers.associate { it.id to it.title }
    document.prayers.forEach { prayer ->
        require(prayer.blocks.isEmpty() || prayer.licenseStatus == LicenseStatus.APPROVED) {
            "prayer '${prayer.id}' carries text but its licence is ${prayer.licenseStatus}"
        }
    }
    val order = document.order
    require(order.decades == RosarySection.DECADES.count()) { "a rosary has 5 decades, not ${order.decades}" }
    (order.opening + order.decade + order.closing).forEach { group ->
        require(group.repeat >= 1) { "repeat must be at least 1: $group" }
        group.prayers.forEach { id -> require(id in titles) { "unknown prayer id '$id'" } }
    }

    val sections = listOf(order.opening) + List(order.decades) { order.decade } + listOf(order.closing)
    val steps = mutableListOf<RosaryStep>()
    sections.forEachIndexed { section, groups -> steps += sectionSteps(section, groups, titles, firstIndex = steps.size) }
    return RosaryOrder(
        steps = steps,
        summary = RosaryOrderSummary(
            opening = order.opening.toItems(titles),
            decade = order.decade.toItems(titles),
            closing = order.closing.toItems(titles),
        ),
    )
}

private fun sectionSteps(section: Int, groups: List<GroupDto>, titles: Map<String, String>, firstIndex: Int): List<RosaryStep> {
    val steps = mutableListOf<RosaryStep>()
    var smallBeads = 0
    groups.forEach { group ->
        if (group.bead == BeadDto.NONE) {
            require(steps.isNotEmpty()) { "section $section starts with a bead-less group" }
            val previous = steps.removeAt(steps.lastIndex)
            steps += previous.copy(
                prayerIds = previous.prayerIds + group.prayers,
                prayerTitles = previous.prayerTitles + group.prayers.map(titles::getValue),
            )
        } else {
            repeat(group.repeat) {
                val kind = group.bead.toKind()
                steps += RosaryStep(
                    index = firstIndex + steps.size,
                    section = section,
                    bead = steps.size,
                    kind = kind,
                    smallNumber = if (kind == BeadKind.SMALL) ++smallBeads else null,
                    prayerIds = group.prayers,
                    prayerTitles = group.prayers.map(titles::getValue),
                )
            }
        }
    }
    return steps
}

private fun BeadDto.toKind(): BeadKind = when (this) {
    BeadDto.CROSS -> BeadKind.CROSS
    BeadDto.LARGE -> BeadKind.LARGE
    BeadDto.SMALL -> BeadKind.SMALL
    BeadDto.END -> BeadKind.END
    BeadDto.NONE -> error("a bead-less group is not a step")
}

private fun List<GroupDto>.toItems(titles: Map<String, String>): List<OrderItem> =
    flatMap { group -> group.prayers.map { OrderItem(titles.getValue(it), group.repeat) } }
