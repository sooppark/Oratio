package com.soo.oratio.feature.pray.content

/**
 * 기도문 콘텐츠의 사용 허락 상태(docs/04 §6-1). JSON의 `licenseStatus` 값과 1:1이다.
 *
 * - [APPROVED]: CBCK 승인을 받은 본문. 번들 콘텐츠가 이 상태를 가질 수 있는 것은 승인 뒤뿐이다.
 * - [TRANSLATED]: 오래된 원문을 이 저장소에서 직접 옮긴 본문. 공식 기도문이 아니므로 화면에 출처와 안내를 함께 보인다.
 * - [LOCAL]: 개발자가 자기 기기에서만 쓰려고 로컬 파일(`prayers.local.json`)로 채운 본문. 병합 결과에만 생긴다.
 * - [PENDING]: 승인 요청 중. [PLACEHOLDER]: 이름과 순서만 있는 자리.
 */
internal enum class PrayerLicenseStatus(val json: String) {
    APPROVED("approved"),
    TRANSLATED("translated"),
    LOCAL("local"),
    PENDING("pending"),
    PLACEHOLDER("placeholder"),
    ;

    /** 본문 블록을 화면에 보여도 되는 상태인가(docs/04 §6-1 표시 규칙). */
    val allowsText: Boolean get() = this == APPROVED || this == TRANSLATED || this == LOCAL

    companion object {
        fun fromJson(value: String?): PrayerLicenseStatus? = entries.firstOrNull { it.json == value }
    }
}

/** 기도 목록의 분류. [order] 순서대로 구역 제목이 나온다. */
internal enum class PrayerCategory(val json: String, val label: String) {
    BASIC("basic", "기본 기도"),
    OCCASION("occasion", "때에 맞는 기도"),
    CONFESSION("confession", "고백·청원"),
    ;

    companion object {
        fun fromJson(value: String?): PrayerCategory? = entries.firstOrNull { it.json == value }
    }
}

/** 블록 종류(docs/04 §6-1 `blocks.type`). 각각 docs/03 §4-2의 기도문 스타일에 대응한다. */
internal enum class PrayerBlockType(val json: String) {
    RUBRIC("rubric"),
    VERSICLE("versicle"),
    RESPONSE("response"),

    /** 다 함께 바치는 부분(기도서의 ◎). */
    TOGETHER("together"),

    /** 사제·주송자가 바치는 부분(기도서의 ╋·┼·✠). */
    LEADER("leader"),
    BODY("body"),
    ;

    companion object {
        // 옛 형식의 "sign"은 십자 표시가 붙은 사제·주송자 부분이었다.
        fun fromJson(value: String?): PrayerBlockType? =
            if (value == "sign") LEADER else entries.firstOrNull { it.json == value }
    }
}

/** 기도문의 한 덩어리. [text]는 비어 있지 않다(파서가 빈 블록을 버린다). */
internal data class PrayerBlock(val type: PrayerBlockType, val text: String)

/**
 * 기도 하나.
 *
 * @property order 목록에서의 순서(작을수록 앞). 분류 안에서 정렬 기준이다.
 * @property source [blocks]의 원문 출처. 직접 옮긴 본문에만 있다.
 */
internal data class Prayer(
    val id: String,
    val title: String,
    val category: PrayerCategory,
    val order: Int,
    val licenseStatus: PrayerLicenseStatus,
    val blocks: List<PrayerBlock>,
    val source: String? = null,
) {
    /** 본문을 보여 줄 수 있는가: 허락 상태가 본문을 허용하고 블록이 하나 이상 있다. */
    val showsText: Boolean get() = licenseStatus.allowsText && blocks.isNotEmpty()
}

/** 기도 목록 전체. [prayers]는 분류 순서, 분류 안에서는 [Prayer.order] 순서다. */
internal class PrayerCatalog(prayers: List<Prayer>) {
    val prayers: List<Prayer> =
        prayers.sortedWith(compareBy<Prayer> { it.category.ordinal }.thenBy { it.order })

    fun find(id: String): Prayer? = prayers.firstOrNull { it.id == id }

    /** 분류별 묶음. 기도가 없는 분류는 건너뛴다. */
    fun groups(): List<Pair<PrayerCategory, List<Prayer>>> =
        PrayerCategory.entries.mapNotNull { category ->
            val inCategory = prayers.filter { it.category == category }
            if (inCategory.isEmpty()) null else category to inCategory
        }

    companion object {
        val Empty = PrayerCatalog(emptyList())
    }
}
