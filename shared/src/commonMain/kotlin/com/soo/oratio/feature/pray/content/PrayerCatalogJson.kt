package com.soo.oratio.feature.pray.content

/**
 * 번들 기도 목록 콘텐츠 JSON(docs/04 §6-1). 기도 이름·분류·순서와 직접 옮긴 본문을 담는다.
 *
 * - 본문은 오래된 라틴어(파티마 기도만 포르투갈어) 원문을 이 저장소에서 직접 한국어로 옮긴 것이고 상태는 모두 `translated`다.
 *   CBCK 「가톨릭 기도서」의 문장은 쓰지 않는다(CLAUDE.md). 원문은 docs/12에 있다.
 * - 번역은 지도 신부 검수 전 초안이다(tasks/todo.md 사용자 확인 대기).
 * - 공식 본문은 개발자가 자기 기기에서 `prayers.local.json`(git 무시)으로 채우면 이 본문을 덮어쓴다. 방법은 README와
 *   `content/prayers.local.template.json`에 있다. 읽는 쪽은 [PrayerRepository]다.
 * - 묵주기도 순서 JSON(`RosaryOrderJson.kt`)처럼 Kotlin 문자열로 두어서 모든 대상의 단위 테스트가 앱이 싣는 바로
 *   그 콘텐츠를 검사한다.
 * - 같은 기도 id는 묵주기도 순서 JSON과 같은 이름을 쓴다(`sign-of-the-cross` 등).
 */
internal const val PRAYER_CATALOG_JSON: String = """
{
  "schemaVersion": 2,
  "id": "prayer-catalog-ko",
  "locale": "ko-KR",
  "copyAllowed": false,
  "prayers": [
    {
      "id": "sign-of-the-cross", "title": "성호경", "category": "basic", "order": 10,
      "licenseStatus": "translated", "source": "라틴어 전통 기도문 「In nomine Patris」",
      "blocks": [
        { "type": "body", "lines": [
          "성부와 성자와 성령의 이름으로.",
          "아멘."
        ] }
      ]
    },
    {
      "id": "lords-prayer", "title": "주님의 기도", "category": "basic", "order": 20,
      "licenseStatus": "translated", "source": "라틴어 전통 기도문 「Pater noster」",
      "blocks": [
        { "type": "body", "lines": [
          "하늘에 계신 저희 아버지,",
          "모든 이가 아버지의 이름을",
          "거룩히 받들게 하시고",
          "아버지의 나라가 오게 하시며",
          "하늘에서처럼 땅에서도",
          "아버지의 뜻을 이루어 주소서."
        ] },
        { "type": "body", "lines": [
          "날마다 먹을 빵을 오늘 저희에게 주시고",
          "저희에게 잘못을 저지른 이를",
          "저희가 용서하듯",
          "저희가 저지른 잘못도 용서해 주소서.",
          "저희가 유혹에 들지 않게 하시고",
          "저희를 악에서 건져 주소서.",
          "아멘."
        ] }
      ]
    },
    {
      "id": "hail-mary", "title": "성모송", "category": "basic", "order": 30,
      "licenseStatus": "translated", "source": "라틴어 전통 기도문 「Ave Maria」",
      "blocks": [
        { "type": "body", "lines": [
          "마리아님, 은총을 가득히 입으신 분,",
          "인사드립니다.",
          "주님께서 당신과 함께 계십니다.",
          "당신은 모든 여인 가운데 복되시고",
          "당신 태중의 열매이신",
          "예수님도 복되십니다."
        ] },
        { "type": "body", "lines": [
          "하느님의 어머니, 거룩하신 마리아님,",
          "지금, 그리고 저희가 죽음을 맞는 때에",
          "죄인인 저희를 위하여 기도해 주소서.",
          "아멘."
        ] }
      ]
    },
    {
      "id": "glory-be", "title": "영광송", "category": "basic", "order": 40,
      "licenseStatus": "translated", "source": "라틴어 전통 기도문 「Gloria Patri」",
      "blocks": [
        { "type": "body", "lines": [
          "성부와 성자와 성령께서는",
          "영광 받으소서.",
          "한처음에 그러하셨듯이",
          "지금도, 언제나, 영원토록",
          "영광 받으소서.",
          "아멘."
        ] }
      ]
    },
    {
      "id": "apostles-creed", "title": "사도신경", "category": "basic", "order": 50,
      "licenseStatus": "translated", "source": "라틴어 전통 기도문 「Symbolum Apostolorum」",
      "blocks": [
        { "type": "body", "lines": [
          "저는 전능하신 아버지,",
          "하늘과 땅을 지으신 하느님을 믿습니다."
        ] },
        { "type": "body", "lines": [
          "아버지의 하나뿐인 아드님,",
          "우리 주 예수 그리스도를 믿습니다.",
          "그분께서는 성령으로 잉태되시어",
          "동정 마리아에게서 태어나셨으며",
          "본시오 빌라도 때에 고난을 겪으시고",
          "십자가에 못 박혀",
          "숨을 거두시고 묻히셨습니다.",
          "죽은 이들이 머무는 곳으로 내려가셨다가",
          "사흘째 되는 날",
          "죽은 이들 가운데에서",
          "다시 살아나셨습니다.",
          "하늘에 오르시어",
          "전능하신 아버지 하느님",
          "오른쪽에 앉아 계시며",
          "거기에서 산 이와 죽은 이를",
          "심판하러 오실 것입니다."
        ] },
        { "type": "body", "lines": [
          "저는 성령을 믿습니다.",
          "거룩한 보편 교회와",
          "거룩한 이들이",
          "서로 나누는 친교를 믿으며",
          "죄의 용서와",
          "육신의 부활과",
          "영원한 생명을 믿습니다.",
          "아멘."
        ] }
      ]
    },
    {
      "id": "fatima-prayer", "title": "구원을 비는 기도", "category": "basic", "order": 60,
      "licenseStatus": "translated", "source": "1917년 파티마에서 전해진 포르투갈어 기도",
      "blocks": [
        { "type": "body", "lines": [
          "오, 저의 예수님,",
          "저희를 용서하시고",
          "지옥 불에서 저희를 건져 주소서.",
          "모든 영혼을 하늘로 이끌어 주시고",
          "도움이 가장 절실한 영혼을",
          "특별히 이끌어 주소서."
        ] }
      ]
    },
    {
      "id": "hail-holy-queen", "title": "성모 찬송", "category": "basic", "order": 70,
      "licenseStatus": "translated", "source": "라틴어 전통 기도문 「Salve Regina」",
      "blocks": [
        { "type": "body", "lines": [
          "여왕이시며 자비의 어머니이신 분,",
          "인사드립니다.",
          "저희의 생명, 저희의 감미로움,",
          "저희의 희망이신 분,",
          "인사드립니다."
        ] },
        { "type": "body", "lines": [
          "쫓겨난 하와의 자손인 저희가",
          "당신께 부르짖습니다.",
          "이 눈물의 골짜기에서",
          "탄식하고 울며 당신을 그리워합니다."
        ] },
        { "type": "body", "lines": [
          "그러니 저희를 변호해 주시는 어머니,",
          "자비로운 눈길을 저희에게 돌려주소서.",
          "이 유배의 삶이 끝나는 날",
          "당신 태중의 복되신 열매, 예수님을",
          "저희에게 보여 주소서."
        ] },
        { "type": "body", "lines": [
          "오, 너그러우신 분,",
          "오, 다정하신 분,",
          "오, 감미로우신 동정 마리아님."
        ] },
        { "type": "versicle", "lines": [
          "하느님의 거룩하신 어머니,",
          "저희를 위하여",
          "기도해 주소서."
        ] },
        { "type": "response", "lines": [
          "저희가 그리스도의 약속에",
          "합당한 사람이 되도록",
          "기도해 주소서."
        ] },
        { "type": "rubric", "text": "함께 기도해요." },
        { "type": "leader", "lines": [
          "전능하시고 영원하신 하느님,",
          "하느님께서는",
          "성령과 함께 일하시어",
          "영광스러운 동정 어머니",
          "마리아의 몸과 영혼을 마련하시고",
          "아드님께서 머무르실",
          "합당한 집이 되게 하셨습니다.",
          "마리아를 기리며",
          "즐거워하는 저희가",
          "그 어지신 전구에 힘입어",
          "지금 닥친 악과 영원한 죽음에서",
          "벗어나게 하소서.",
          "우리 주 그리스도를 통하여",
          "청합니다."
        ] },
        { "type": "together", "lines": ["아멘."] }
      ]
    },
    {
      "id": "morning-prayer", "title": "아침 기도", "category": "occasion", "order": 110,
      "licenseStatus": "translated", "source": "시편 51,17과 로마 성무일도 일시경의 「Domine, Deus omnipotens」, 로마 미사 경본의 「Actiones nostras」 (라틴어)",
      "blocks": [
        { "type": "rubric", "text": "성호경을 바쳐요." },
        { "type": "versicle", "lines": ["주님, 제 입술을 열어 주소서."] },
        { "type": "response", "lines": [
          "제 입으로 주님 찬미를",
          "널리 전하겠습니다."
        ] },
        { "type": "rubric", "text": "하루를 맡겨 드려요." },
        { "type": "body", "lines": [
          "전능하신 주 하느님,",
          "저희를 이 하루의 시작에",
          "이르게 하셨으니",
          "오늘 주님의 힘으로",
          "저희를 구원해 주소서.",
          "오늘 하루 저희가",
          "어떤 죄에도 빠지지 않고",
          "저희의 말과 생각과 일이",
          "언제나 주님의 의로움을",
          "이루는 길로 나아가게 하소서.",
          "우리 주 그리스도를 통하여 청합니다.",
          "아멘."
        ] },
        { "type": "rubric", "text": "오늘 할 일을 봉헌해요." },
        { "type": "body", "lines": [
          "주님, 저희가 하려는 일을",
          "주님의 영감으로 앞서 이끄시고",
          "끝까지 도와주소서.",
          "저희의 모든 기도와 일이",
          "언제나 주님에게서 시작하고",
          "주님을 통하여 마무리되게 하소서.",
          "우리 주 그리스도를 통하여 청합니다.",
          "아멘."
        ] }
      ]
    },
    {
      "id": "evening-prayer", "title": "저녁 기도", "category": "occasion", "order": 120,
      "licenseStatus": "translated", "source": "로마 성무일도 끝기도의 응송(시편 31,6 참조)과 「Salva nos」·「Visita, quaesumus」 (라틴어)",
      "blocks": [
        { "type": "rubric", "text": "성호경을 바치고 하루를 돌아보아요." },
        { "type": "versicle", "lines": [
          "주님, 당신 손에",
          "제 영을 맡깁니다."
        ] },
        { "type": "response", "lines": [
          "주님, 진리의 하느님,",
          "당신께서 저희를",
          "속량하셨습니다."
        ] },
        { "type": "rubric", "text": "잠을 맡겨 드려요." },
        { "type": "body", "lines": [
          "주님, 깨어 있는 저희를 구원하시고",
          "잠든 저희를 지켜 주소서.",
          "저희가 그리스도와 함께 깨어 있고",
          "평화 속에 쉬게 하소서."
        ] },
        { "type": "rubric", "text": "이 집과 밤을 맡겨 드려요." },
        { "type": "body", "lines": [
          "주님, 이 집을 찾아오시어",
          "원수의 모든 덫을 멀리 물리쳐 주소서.",
          "주님의 거룩한 천사들이 이곳에 머물며",
          "저희를 평화로이 지키게 하시고",
          "주님의 복이 언제나",
          "저희 위에 있게 하소서.",
          "우리 주 그리스도를 통하여 청합니다.",
          "아멘."
        ] }
      ]
    },
    {
      "id": "angelus", "title": "삼종기도", "category": "occasion", "order": 130,
      "licenseStatus": "translated", "source": "라틴어 전통 기도문 「Angelus Domini」",
      "blocks": [
        { "type": "versicle", "lines": [
          "주님의 천사가 마리아께",
          "소식을 전하였습니다."
        ] },
        { "type": "response", "lines": [
          "마리아께서는",
          "성령으로 잉태하셨습니다."
        ] },
        { "type": "rubric", "text": "성모송을 바쳐요." },
        { "type": "versicle", "lines": [
          "보소서,",
          "저는 주님의 여종입니다."
        ] },
        { "type": "response", "lines": [
          "당신 말씀대로 제게",
          "이루어지기를 바랍니다."
        ] },
        { "type": "rubric", "text": "성모송을 바쳐요." },
        { "type": "versicle", "lines": [
          "말씀께서 육신을 취하시어",
          "사람이 되셨습니다."
        ] },
        { "type": "response", "lines": [
          "그리고 저희 가운데",
          "머무르셨습니다."
        ] },
        { "type": "rubric", "text": "성모송을 바쳐요." },
        { "type": "versicle", "lines": [
          "하느님의 거룩하신 어머니,",
          "저희를 위하여",
          "기도해 주소서."
        ] },
        { "type": "response", "lines": [
          "저희가 그리스도의 약속에",
          "합당한 사람이 되도록",
          "기도해 주소서."
        ] },
        { "type": "rubric", "text": "함께 기도해요." },
        { "type": "leader", "lines": [
          "주님, 저희 마음에",
          "주님의 은총을 부어 주시어",
          "천사가 전한 소식으로",
          "아드님 그리스도께서",
          "사람이 되셨음을",
          "알게 된 저희가",
          "그분의 수난과 십자가에 힘입어",
          "부활의 영광에 이르게 하소서.",
          "우리 주 그리스도를 통하여",
          "청합니다."
        ] },
        { "type": "together", "lines": ["아멘."] }
      ]
    },
    {
      "id": "regina-caeli", "title": "부활 삼종기도", "category": "occasion", "order": 140,
      "licenseStatus": "translated", "source": "라틴어 전통 기도문 「Regina caeli」",
      "blocks": [
        { "type": "versicle", "lines": [
          "하늘의 여왕님, 즐거워하소서.",
          "알렐루야."
        ] },
        { "type": "response", "lines": [
          "당신께서 합당한 어머니로",
          "품어 모신 그분께서,",
          "알렐루야,"
        ] },
        { "type": "versicle", "lines": [
          "일러 주신 그대로",
          "다시 살아나셨기 때문입니다.",
          "알렐루야."
        ] },
        { "type": "response", "lines": [
          "저희를 위하여",
          "하느님께 기도해 주소서.",
          "알렐루야."
        ] },
        { "type": "versicle", "lines": [
          "기뻐하소서, 즐거워하소서,",
          "동정 마리아님.",
          "알렐루야."
        ] },
        { "type": "response", "lines": [
          "주님께서 참으로",
          "다시 살아나셨기 때문입니다.",
          "알렐루야."
        ] },
        { "type": "rubric", "text": "함께 기도해요." },
        { "type": "leader", "lines": [
          "하느님, 하느님께서는",
          "아드님 우리 주",
          "예수 그리스도의 부활로",
          "온 세상을 기쁘게 하셨습니다.",
          "그분의 어머니",
          "동정 마리아의 전구에 힘입어",
          "저희가 영원한 생명의",
          "기쁨을 누리게 하소서.",
          "우리 주 그리스도를 통하여",
          "청합니다."
        ] },
        { "type": "together", "lines": ["아멘."] }
      ]
    },
    {
      "id": "grace-before-meals", "title": "식사 전 기도", "category": "occasion", "order": 150,
      "licenseStatus": "translated", "source": "라틴어 전통 기도문 「Benedic, Domine, nos」",
      "blocks": [
        { "type": "body", "lines": [
          "주님, 저희에게 복을 내려 주시고",
          "주님의 너그러우신 손길에서 받아",
          "이제 먹으려는 이 선물에도",
          "복을 내려 주소서.",
          "우리 주 그리스도를 통하여 청합니다.",
          "아멘."
        ] }
      ]
    },
    {
      "id": "grace-after-meals", "title": "식사 후 기도", "category": "occasion", "order": 160,
      "licenseStatus": "translated", "source": "라틴어 전통 기도문 「Agimus tibi gratias」",
      "blocks": [
        { "type": "leader", "lines": [
          "전능하신 하느님,",
          "영원히 살아 계시며",
          "다스리시는 분,",
          "저희가 받은 모든 은혜를",
          "생각하며 감사드립니다."
        ] },
        { "type": "together", "lines": ["아멘."] },
        { "type": "leader", "lines": [
          "세상을 떠난 신자들의 영혼이",
          "하느님의 자비로",
          "평화로이 쉬게 하소서."
        ] },
        { "type": "together", "lines": ["아멘."] }
      ]
    },
    {
      "id": "confiteor", "title": "고백 기도", "category": "confession", "order": 210,
      "licenseStatus": "translated", "source": "1570년 로마 미사 경본의 라틴어 「Confiteor」 (지금 미사에서 바치는 것보다 옛 형식)",
      "blocks": [
        { "type": "body", "lines": [
          "전능하신 하느님께,",
          "평생 동정이신 복되신 마리아께,",
          "복되신 미카엘 대천사와",
          "복되신 세례자 요한께,",
          "거룩한 사도 베드로와 바오로와",
          "모든 성인께,",
          "그리고 형제 여러분께 고백합니다.",
          "저는 생각과 말과 행동으로",
          "너무나 많은 죄를 지었습니다."
        ] },
        { "type": "rubric", "text": "가슴을 세 번 쳐요." },
        { "type": "body", "lines": [
          "제 잘못입니다.",
          "제 잘못입니다.",
          "저의 더없이 큰 잘못입니다."
        ] },
        { "type": "body", "lines": [
          "그러므로 평생 동정이신 복되신 마리아와",
          "복되신 미카엘 대천사와",
          "복되신 세례자 요한과",
          "거룩한 사도 베드로와 바오로와",
          "모든 성인과",
          "형제 여러분께 청합니다.",
          "저를 위하여",
          "우리 주 하느님께 기도해 주소서.",
          "아멘."
        ] }
      ]
    },
    {
      "id": "act-of-contrition", "title": "통회 기도", "category": "confession", "order": 220,
      "licenseStatus": "translated", "source": "라틴어 전통 기도문 「Deus meus, ex toto corde」",
      "blocks": [
        { "type": "body", "lines": [
          "저의 하느님,",
          "제가 지은 모든 죄를",
          "온 마음으로 뉘우치고 미워합니다."
        ] },
        { "type": "body", "lines": [
          "죄를 지어",
          "하느님께서 의롭게 정하신 벌을",
          "받아 마땅하게 되었을 뿐 아니라,",
          "무엇보다도 더없는 선이시며",
          "모든 것 위에 사랑받으셔야 할 하느님을",
          "거슬렀기 때문입니다."
        ] },
        { "type": "body", "lines": [
          "그러므로 하느님의 은총에 힘입어",
          "앞으로는 죄를 짓지 않고",
          "죄로 이끄는 가까운 기회를 멀리하기로",
          "굳게 다짐합니다.",
          "아멘."
        ] }
      ]
    }
  ]
}
"""
