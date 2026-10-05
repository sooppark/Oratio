package io.github.sooppark.oratio.feature.rosary

/**
 * The rosary order as content JSON (docs/04 §6-1): prayer names, ids and repeat counts only.
 *
 * - No prayer text: every prayer is `pending` (CBCK request, docs/05) with no `blocks`; the parser
 *   refuses text that is not `approved`.
 * - `reviewStatus: draft`: the order and the eight names wait for the spiritual director's review
 *   (docs/02 §8-3 임시 규칙). Per-decade mystery titles are not content here (docs/04 §9-1).
 * - Kept as a Kotlin string, so every target's unit tests check the very content the app ships.
 *   It moves to `composeResources/files` when approved prayer texts arrive.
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
