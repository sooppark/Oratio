package io.github.sooppark.oratio.feature.rosary

/**
 * 콘텐츠 JSON으로 된 묵주기도 순서(docs/04 §6-1). 기도 이름, id, 반복 횟수만 담는다.
 *
 * - 기도문은 없다. 모든 기도는 `pending`(CBCK 요청, docs/05)이며 `blocks`가 없다. 파서는 `approved`가
 *   아닌 본문을 거부한다.
 * - `reviewStatus: draft`: 순서와 여덟 이름은 영성 지도자의 검토를 기다린다
 *   (docs/02 §8-3 임시 규칙). 단마다의 신비 제목은 여기서 콘텐츠가 아니다(docs/04 §9-1).
 * - Kotlin 문자열로 두어서 모든 대상의 단위 테스트가 앱이 싣는 바로 그 콘텐츠를 검사한다.
 *   승인된 기도문이 들어오면 `composeResources/files`로 옮긴다.
 */
internal const val ROSARY_ORDER_JSON: String = """
{
  "schemaVersion": 1,
  "id": "rosary-order-ko",
  "title": "묵주기도 순서",
  "category": "rosary-order",
  "locale": "ko-KR",
  "licenseStatus": "placeholder",
  "copyAllowed": false,
  "reviewStatus": "draft",
  "prayers": [
    { "id": "sign-of-the-cross",     "title": "성호경",               "licenseStatus": "pending", "blocks": [] },
    { "id": "apostles-creed",        "title": "사도신경",             "licenseStatus": "pending", "blocks": [] },
    { "id": "lords-prayer",          "title": "주님의 기도",           "licenseStatus": "pending", "blocks": [] },
    { "id": "hail-mary",             "title": "성모송",               "licenseStatus": "pending", "blocks": [] },
    { "id": "glory-be",              "title": "영광송",               "licenseStatus": "pending", "blocks": [] },
    { "id": "fatima-prayer",         "title": "구원을 비는 기도",       "licenseStatus": "pending", "blocks": [] },
    { "id": "hail-holy-queen",       "title": "성모 찬송",             "licenseStatus": "pending", "blocks": [] },
    { "id": "rosary-closing-prayer", "title": "묵주기도를 마치는 기도",  "licenseStatus": "pending", "blocks": [] }
  ],
  "order": {
    "opening": [
      { "bead": "cross", "prayers": ["sign-of-the-cross", "apostles-creed"] },
      { "bead": "large", "prayers": ["lords-prayer"] },
      { "bead": "small", "prayers": ["hail-mary"], "repeat": 3 },
      { "bead": "none",  "prayers": ["glory-be"] }
    ],
    "decade": [
      { "bead": "large", "prayers": ["lords-prayer"] },
      { "bead": "small", "prayers": ["hail-mary"], "repeat": 10 },
      { "bead": "none",  "prayers": ["glory-be", "fatima-prayer"] }
    ],
    "decades": 5,
    "closing": [
      { "bead": "end", "prayers": ["hail-holy-queen", "rosary-closing-prayer", "sign-of-the-cross"] }
    ]
  },
  "source": null,
  "copyright": null
}
"""
