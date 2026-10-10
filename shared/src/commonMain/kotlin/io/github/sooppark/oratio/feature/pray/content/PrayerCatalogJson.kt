package io.github.sooppark.oratio.feature.pray.content

/**
 * 번들 기도 목록 콘텐츠 JSON(docs/04 §6-1). 기도 이름·분류·순서만 담고 본문은 없다.
 *
 * - 모든 기도는 `placeholder`이며 `blocks`가 비어 있다. CBCK 기도문 본문은 저장소 어디에도 두지 않는다.
 * - 본문은 개발자가 자기 기기에서 `prayers.local.json`(git 무시)으로 채운다. 위치와 방법은 README와
 *   `content/prayers.local.template.json`에 있다. 읽는 쪽은 [PrayerRepository]다.
 * - 묵주기도 순서 JSON(`RosaryOrderJson.kt`)처럼 Kotlin 문자열로 두어서 모든 대상의 단위 테스트가 앱이 싣는 바로
 *   그 콘텐츠를 검사한다. 승인된 본문이 들어오면 `composeResources/files`로 옮긴다.
 * - 같은 기도 id는 묵주기도 순서 JSON과 같은 이름을 쓴다(`sign-of-the-cross` 등).
 */
internal const val PRAYER_CATALOG_JSON: String = """
{
  "schemaVersion": 1,
  "id": "prayer-catalog-ko",
  "locale": "ko-KR",
  "licenseStatus": "placeholder",
  "copyAllowed": false,
  "prayers": [
    { "id": "sign-of-the-cross",     "title": "성호경",         "category": "basic",      "order": 10, "licenseStatus": "placeholder", "blocks": [] },
    { "id": "lords-prayer",          "title": "주님의 기도",     "category": "basic",      "order": 20, "licenseStatus": "placeholder", "blocks": [] },
    { "id": "hail-mary",             "title": "성모송",         "category": "basic",      "order": 30, "licenseStatus": "placeholder", "blocks": [] },
    { "id": "glory-be",              "title": "영광송",         "category": "basic",      "order": 40, "licenseStatus": "placeholder", "blocks": [] },
    { "id": "apostles-creed",        "title": "사도신경",       "category": "basic",      "order": 50, "licenseStatus": "placeholder", "blocks": [] },
    { "id": "fatima-prayer",         "title": "구원을 비는 기도", "category": "basic",      "order": 60, "licenseStatus": "placeholder", "blocks": [] },
    { "id": "hail-holy-queen",       "title": "성모 찬송",       "category": "basic",      "order": 70, "licenseStatus": "placeholder", "blocks": [] },
    { "id": "morning-prayer",        "title": "아침 기도",       "category": "occasion",   "order": 110, "licenseStatus": "placeholder", "blocks": [] },
    { "id": "evening-prayer",        "title": "저녁 기도",       "category": "occasion",   "order": 120, "licenseStatus": "placeholder", "blocks": [] },
    { "id": "angelus",               "title": "삼종기도",       "category": "occasion",   "order": 130, "licenseStatus": "placeholder", "blocks": [] },
    { "id": "regina-caeli",          "title": "부활 삼종기도",    "category": "occasion",   "order": 140, "licenseStatus": "placeholder", "blocks": [] },
    { "id": "grace-before-meals",    "title": "식사 전 기도",     "category": "occasion",   "order": 150, "licenseStatus": "placeholder", "blocks": [] },
    { "id": "grace-after-meals",     "title": "식사 후 기도",     "category": "occasion",   "order": 160, "licenseStatus": "placeholder", "blocks": [] },
    { "id": "confiteor",             "title": "고백 기도",       "category": "confession", "order": 210, "licenseStatus": "placeholder", "blocks": [] },
    { "id": "act-of-contrition",     "title": "통회 기도",       "category": "confession", "order": 220, "licenseStatus": "placeholder", "blocks": [] }
  ],
  "source": null,
  "copyright": null
}
"""
