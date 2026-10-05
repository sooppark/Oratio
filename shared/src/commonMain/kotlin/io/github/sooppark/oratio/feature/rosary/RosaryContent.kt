package io.github.sooppark.oratio.feature.rosary

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The bundled rosary order, parsed once on first use. */
internal object RosaryContent {
    val order: RosaryOrder by lazy { parseRosaryOrder(ROSARY_ORDER_JSON) }
}

/**
 * The rosary order content file (docs/04 §6-1 schema, `category = "rosary-order"`): prayers by id
 * and name, and the order as bead groups. Holds no prayer text until a prayer is `approved`.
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

/** docs/04 §6-1: only `approved` content may show a prayer's text. */
@Serializable
internal enum class LicenseStatus {
    @SerialName("approved") APPROVED,
    @SerialName("pending") PENDING,
    @SerialName("placeholder") PLACEHOLDER,
}

/** The spiritual director's review of the order and the names (docs/02 §8-3). */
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

/** A block of prayer text (docs/04 §6-1). P0 ships none. */
@Serializable
internal data class BlockDto(val type: String, val text: String)

/** [decade] is said [decades] times, between [opening] and [closing]. */
@Serializable
internal data class OrderDto(
    val opening: List<GroupDto>,
    val decade: List<GroupDto>,
    val decades: Int,
    val closing: List<GroupDto>,
)

/** [prayers] said in order on one [bead], [repeat] times in a row. A `none` bead joins the bead before it. */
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

/** Strict: a key this version does not know is an error, so a typo cannot silently drop a field. */
private val ContentJson = Json

/** Reads [json] without checking it; [parseRosaryOrder] checks and flattens. */
internal fun decodeRosaryOrderDocument(json: String): RosaryOrderDocument =
    ContentJson.decodeFromString(RosaryOrderDocument.serializer(), json)

/**
 * The taps of the rosary described by [json].
 *
 * Rejects (with [IllegalArgumentException]) what would mislead the person praying: prayer text
 * without an approved licence, a group naming an unknown prayer, a repeat count below 1, a number
 * of decades other than 5, and a bead-less group with no bead before it.
 *
 * Flattening: `cross`, `large`, `small` and `end` groups give `repeat` steps each; a `none` group's
 * prayers are said on the step before it. The decade is emitted as sections 1..5.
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
