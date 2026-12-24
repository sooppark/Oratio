package com.soo.oratio.feature.pray.content

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/**
 * 기도 콘텐츠 JSON 파서(docs/04 §6-1). 어떤 입력에서도 예외를 던지지 않는다.
 * 깨진 파일은 빈 결과, 깨진 항목은 그 항목만 건너뛴다. 앱은 번들 목록만으로도 동작해야 하기 때문이다.
 */

private val lenientJson = Json { ignoreUnknownKeys = true }

private fun parseRoot(json: String?): JsonObject? =
    if (json.isNullOrBlank()) null else runCatching { lenientJson.parseToJsonElement(json) as? JsonObject }.getOrNull()

private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull

private fun JsonElement?.asEntries(): List<JsonObject> =
    (this as? JsonArray)?.mapNotNull { runCatching { it.jsonObject }.getOrNull() }.orEmpty()

/**
 * `blocks` 배열을 읽는다. 종류를 모르는 블록과 본문이 빈 블록은 건너뛴다.
 * 본문은 줄 배열 `lines`(빈 줄은 버림)나 문자열 `text`로 받는다. 둘 다 있으면 `lines`를 쓴다.
 * 본문 앞뒤 공백은 지우고, 줄바꿈은 그대로 둔다.
 */
private fun JsonObject.blocks(): List<PrayerBlock> = this["blocks"].asEntries().mapNotNull { block ->
    val type = PrayerBlockType.fromJson(block.string("type")) ?: return@mapNotNull null
    val lines = (block["lines"] as? JsonArray)
        ?.mapNotNull { (it as? JsonPrimitive)?.takeIf { line -> line.isString }?.content?.trim()?.takeIf(String::isNotEmpty) }
    val text = lines?.joinToString("\n") ?: block.string("text")?.trim().orEmpty()
    if (text.isEmpty()) null else PrayerBlock(type, text)
}

/**
 * 번들 목록 JSON을 읽는다. 항목은 `id`·`title`·`category`가 올바를 때만 받고, 같은 id는 처음 것만 쓴다.
 * `licenseStatus`를 모르면 가장 보수적인 [PrayerLicenseStatus.PLACEHOLDER]로 본다.
 */
internal fun parsePrayerCatalog(json: String?): PrayerCatalog {
    val entries = parseRoot(json)?.get("prayers").asEntries()
    val seen = HashSet<String>()
    val prayers = entries.mapIndexedNotNull { index, entry ->
        val id = entry.string("id")?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
        val title = entry.string("title")?.takeIf { it.isNotBlank() } ?: return@mapIndexedNotNull null
        val category = PrayerCategory.fromJson(entry.string("category")) ?: return@mapIndexedNotNull null
        if (!seen.add(id)) return@mapIndexedNotNull null
        Prayer(
            id = id,
            title = title,
            category = category,
            order = (entry["order"] as? JsonPrimitive)?.intOrNull ?: index,
            licenseStatus = PrayerLicenseStatus.fromJson(entry.string("licenseStatus")) ?: PrayerLicenseStatus.PLACEHOLDER,
            blocks = entry.blocks(),
            source = entry.string("source")?.takeIf { it.isNotBlank() },
        )
    }
    return PrayerCatalog(prayers)
}

/**
 * 로컬 파일(`prayers.local.json`)에서 기도 id별 블록을 읽는다. 같은 스키마를 쓰지만 여기서는 `id`와
 * `blocks`만 본다(제목·분류·순서·허락 상태는 번들 목록이 정한다). 블록이 하나도 없는 항목은 버린다.
 */
internal fun parseLocalPrayerBlocks(json: String?): Map<String, List<PrayerBlock>> {
    val result = LinkedHashMap<String, List<PrayerBlock>>()
    for (entry in parseRoot(json)?.get("prayers").asEntries()) {
        val id = entry.string("id")?.takeIf { it.isNotBlank() } ?: continue
        val blocks = entry.blocks()
        if (blocks.isNotEmpty() && id !in result) result[id] = blocks
    }
    return result
}

/**
 * 번들 목록에 로컬 본문을 id로 합친다. 번들에 없는 id는 무시하고, 합쳐진 항목의 상태는
 * [PrayerLicenseStatus.LOCAL]이 되고 직접 옮긴 본문의 출처는 지운다. 이미 `approved` 본문이 있는 항목은 승인본을 지킨다.
 */
internal fun PrayerCatalog.mergedWith(local: Map<String, List<PrayerBlock>>): PrayerCatalog {
    if (local.isEmpty()) return this
    return PrayerCatalog(
        prayers.map { prayer ->
            val blocks = local[prayer.id]
            if (blocks == null || (prayer.licenseStatus == PrayerLicenseStatus.APPROVED && prayer.blocks.isNotEmpty())) {
                prayer
            } else {
                prayer.copy(licenseStatus = PrayerLicenseStatus.LOCAL, blocks = blocks, source = null)
            }
        },
    )
}
