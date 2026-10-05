package io.github.sooppark.oratio.core.liturgy.ko

import io.github.sooppark.oratio.core.liturgy.CelebrationId
import io.github.sooppark.oratio.core.liturgy.CelebrationId.*
import io.github.sooppark.oratio.core.liturgy.VotiveMassId
import kotlinx.datetime.LocalDate

/**
 * Review status of a Korean string (design §6, docs/07). Nothing here is copied from CBCK pages: names are drafts from
 * general knowledge until a person compares them with the printed 매일미사 or the CBCK pages by reading them.
 */
internal sealed interface Review {
    /** Written from general knowledge; not checked against any source. */
    data object Draft : Review

    /** Taken from the research notes of docs/04 §7-9 (which cite CBCK); a person still has to compare it. */
    data object ResearchCited : Review

    /** A person compared it with the 매일미사 on [on]. */
    data class Compared(val on: LocalDate, val by: String) : Review
}

/**
 * Korean name of a celebration. [base] is the name without the grade word ("성 요셉"); the displayed name is [full]
 * when set, else "[base] [grade]" (e.g. "… 대축일"), else [base] for days without a grade (재의 수요일).
 */
internal data class KoName(val base: String, val full: String? = null, val review: Review = Review.Draft)

/** Exhaustive: a new [CelebrationId] without a Korean name does not compile. */
internal fun koName(id: CelebrationId): KoName = when (id) {
    // Proper of Time
    CHRISTMAS -> KoName("주님 성탄")
    MARY_MOTHER_OF_GOD -> KoName("천주의 성모 마리아")
    EPIPHANY -> KoName("주님 공현")
    BAPTISM_OF_THE_LORD -> KoName("주님 세례")
    HOLY_FAMILY -> KoName("예수, 마리아, 요셉의 성가정")
    ASH_WEDNESDAY -> KoName("재의 수요일")
    PALM_SUNDAY -> KoName("주님 수난 성지 주일")
    HOLY_THURSDAY -> KoName("주님 만찬 성목요일")
    GOOD_FRIDAY -> KoName("주님 수난 성금요일")
    HOLY_SATURDAY -> KoName("성토요일")
    EASTER -> KoName("주님 부활")
    ASCENSION -> KoName("주님 승천")
    PENTECOST -> KoName("성령 강림")
    MARY_MOTHER_OF_THE_CHURCH -> KoName("교회의 어머니 복되신 동정 마리아")
    TRINITY -> KoName("지극히 거룩하신 삼위일체")
    CORPUS_CHRISTI -> KoName("지극히 거룩하신 그리스도의 성체 성혈")
    SACRED_HEART -> KoName("지극히 거룩하신 예수 성심")
    IMMACULATE_HEART -> KoName("티 없으신 성모 성심")
    CHRIST_THE_KING -> KoName("온 누리의 임금이신 우리 주 예수 그리스도왕")

    // General Roman Calendar
    BASIL_AND_GREGORY -> KoName("성 대 바실리오와 나지안조의 성 그레고리오 주교 학자")
    ANTHONY_ABBOT -> KoName("성 안토니오 아빠스")
    AGNES -> KoName("성녀 아녜스 동정 순교자")
    FRANCIS_DE_SALES -> KoName("성 프란치스코 살레시오 주교 학자")
    CONVERSION_OF_PAUL -> KoName("성 바오로 사도의 회심")
    TIMOTHY_AND_TITUS -> KoName("성 티모테오와 성 티토 주교")
    THOMAS_AQUINAS -> KoName("성 토마스 아퀴나스 사제 학자")
    JOHN_BOSCO -> KoName("성 요한 보스코 사제")
    PRESENTATION_OF_THE_LORD -> KoName("주님 봉헌")
    AGATHA -> KoName("성녀 아가타 동정 순교자")
    PAUL_MIKI_AND_COMPANIONS -> KoName("성 바오로 미키와 동료 순교자들")
    SCHOLASTICA -> KoName("성녀 스콜라스티카 동정")
    CYRIL_AND_METHODIUS -> KoName("성 치릴로 수도자와 성 메토디오 주교")
    CHAIR_OF_PETER -> KoName("성 베드로 사도좌")
    POLYCARP -> KoName("성 폴리카르포 주교 순교자")
    PERPETUA_AND_FELICITY -> KoName("성녀 페르페투아와 성녀 펠리치타 순교자")
    JOSEPH -> KoName("복되신 동정 마리아의 배필 성 요셉")
    ANNUNCIATION -> KoName("주님 탄생 예고")
    JOHN_BAPTIST_DE_LA_SALLE -> KoName("성 요한 세례자 드 라 살 사제")
    STANISLAUS -> KoName("성 스타니슬라오 주교 순교자")
    MARK -> KoName("성 마르코 복음사가")
    CATHERINE_OF_SIENA -> KoName("시에나의 성녀 가타리나 동정 학자")
    ATHANASIUS -> KoName("성 아타나시오 주교 학자")
    PHILIP_AND_JAMES -> KoName("성 필립보와 성 야고보 사도")
    MATTHIAS -> KoName("성 마티아 사도")
    PHILIP_NERI -> KoName("성 필립보 네리 사제")
    VISITATION -> KoName("복되신 동정 마리아의 엘리사벳 방문")
    JUSTIN -> KoName("성 유스티노 순교자")
    CHARLES_LWANGA_AND_COMPANIONS -> KoName("성 가롤로 르왕가와 동료 순교자들")
    BONIFACE -> KoName("성 보니파시오 주교 순교자")
    BARNABAS -> KoName("성 바르나바 사도")
    ANTHONY_OF_PADUA -> KoName("파도바의 성 안토니오 사제 학자")
    ALOYSIUS_GONZAGA -> KoName("성 루도비코 곤자가 수도자")
    NATIVITY_OF_JOHN_THE_BAPTIST -> KoName("성 요한 세례자 탄생")
    IRENAEUS -> KoName("성 이레네오 주교 순교자 학자")
    PETER_AND_PAUL -> KoName("성 베드로와 성 바오로 사도")
    THOMAS -> KoName("성 토마스 사도")
    BENEDICT -> KoName("성 베네딕토 아빠스")
    BONAVENTURE -> KoName("성 보나벤투라 주교 학자")
    MARY_MAGDALENE -> KoName("성녀 마리아 막달레나")
    JAMES -> KoName("성 야고보 사도")
    JOACHIM_AND_ANNE -> KoName("복되신 동정 마리아의 부모 성 요아킴과 성녀 안나")
    MARTHA_MARY_AND_LAZARUS -> KoName("성녀 마르타와 성녀 마리아와 성 라자로")
    IGNATIUS_OF_LOYOLA -> KoName("성 이냐시오 데 로욜라 사제")
    ALPHONSUS_LIGUORI -> KoName("성 알폰소 마리아 데 리구오리 주교 학자")
    JOHN_VIANNEY -> KoName("성 요한 마리아 비안네 사제")
    TRANSFIGURATION -> KoName("주님의 거룩한 변모")
    DOMINIC -> KoName("성 도미니코 사제")
    LAWRENCE -> KoName("성 라우렌시오 부제 순교자")
    CLARE -> KoName("성녀 클라라 동정")
    MAXIMILIAN_KOLBE -> KoName("성 막시밀리아노 마리아 콜베 사제 순교자")
    ASSUMPTION -> KoName("성모 승천")
    BERNARD -> KoName("성 베르나르도 아빠스 학자")
    PIUS_X -> KoName("성 비오 10세 교황")
    QUEENSHIP_OF_MARY -> KoName("복되신 동정 마리아 모후")
    BARTHOLOMEW -> KoName("성 바르톨로메오 사도")
    MONICA -> KoName("성녀 모니카")
    AUGUSTINE -> KoName("성 아우구스티노 주교 학자")
    PASSION_OF_JOHN_THE_BAPTIST -> KoName("성 요한 세례자의 수난")
    GREGORY_THE_GREAT -> KoName("성 대 그레고리오 교황 학자")
    NATIVITY_OF_MARY -> KoName("복되신 동정 마리아 탄생")
    JOHN_CHRYSOSTOM -> KoName("성 요한 크리소스토모 주교 학자")
    EXALTATION_OF_THE_HOLY_CROSS -> KoName("성 십자가 현양")
    OUR_LADY_OF_SORROWS -> KoName("고통의 성모 마리아")
    CORNELIUS_AND_CYPRIAN -> KoName("성 코르넬리오 교황과 성 치프리아노 주교 순교자")
    // docs/04 §7-9 (research ③ citing the CBCK 매일미사)
    KOREAN_MARTYRS -> KoName("성 김대건 안드레아 사제와 성 정하상 바오로와 동료 순교자들", review = Review.ResearchCited)
    MATTHEW -> KoName("성 마태오 사도 복음사가")
    PIO_OF_PIETRELCINA -> KoName("피에트렐치나의 성 비오 사제")
    VINCENT_DE_PAUL -> KoName("성 빈첸시오 드 폴 사제")
    ARCHANGELS -> KoName("성 미카엘, 성 가브리엘, 성 라파엘 대천사")
    JEROME -> KoName("성 예로니모 사제 학자")
    THERESE_OF_THE_CHILD_JESUS -> KoName("아기 예수의 성녀 데레사 동정 학자")
    GUARDIAN_ANGELS -> KoName("거룩한 수호천사")
    FRANCIS_OF_ASSISI -> KoName("아시시의 성 프란치스코")
    OUR_LADY_OF_THE_ROSARY -> KoName("묵주 기도의 동정 마리아")
    TERESA_OF_AVILA -> KoName("예수의 성녀 데레사 동정 학자")
    IGNATIUS_OF_ANTIOCH -> KoName("안티오키아의 성 이냐시오 주교 순교자")
    LUKE -> KoName("성 루카 복음사가")
    SIMON_AND_JUDE -> KoName("성 시몬과 성 유다 사도")
    ALL_SAINTS -> KoName("모든 성인")
    ALL_SOULS -> KoName("위령의 날", full = "죽은 모든 이를 기억하는 위령의 날")
    CHARLES_BORROMEO -> KoName("성 가롤로 보로메오 주교")
    DEDICATION_OF_THE_LATERAN_BASILICA -> KoName("라테라노 대성전 봉헌")
    LEO_THE_GREAT -> KoName("성 대 레오 교황 학자")
    MARTIN_OF_TOURS -> KoName("투르의 성 마르티노 주교")
    JOSAPHAT -> KoName("성 요사팟 주교 순교자")
    ELIZABETH_OF_HUNGARY -> KoName("헝가리의 성녀 엘리사벳 수도자")
    PRESENTATION_OF_MARY -> KoName("복되신 동정 마리아의 자헌")
    CECILIA -> KoName("성녀 체칠리아 동정 순교자")
    ANDREW_DUNG_LAC_AND_COMPANIONS -> KoName("성 안드레아 둥락 사제와 동료 순교자들")
    ANDREW -> KoName("성 안드레아 사도")
    FRANCIS_XAVIER -> KoName("성 프란치스코 하비에르 사제")
    AMBROSE -> KoName("성 암브로시오 주교 학자")
    // docs/04 §7-9: patroness of the Church in Korea
    IMMACULATE_CONCEPTION -> KoName("한국 교회의 수호자, 원죄 없이 잉태되신 복되신 동정 마리아", review = Review.ResearchCited)
    LUCY -> KoName("성녀 루치아 동정 순교자")
    JOHN_OF_THE_CROSS -> KoName("십자가의 성 요한 사제 학자")
    STEPHEN -> KoName("성 스테파노 첫 순교자")
    JOHN_APOSTLE -> KoName("성 요한 사도 복음사가")
    HOLY_INNOCENTS -> KoName("죄 없는 아기 순교자들")

    // Korea proper — docs/04 §7-9
    PAUL_YUN_JI_CHUNG_AND_COMPANIONS -> KoName("복자 윤지충 바오로와 동료 순교자들", review = Review.ResearchCited)
}

/** Korean name of a votive or devotional Mass; [KoName.full] is the line shown under the day's title. */
internal fun koVotiveName(id: VotiveMassId): KoName = when (id) {
    // docs/04 §7-9: "[백] 설 — 기원 미사 선택", "[백] 한가위 — 수확 감사 미사 선택", 7/5 "신심 미사"
    VotiveMassId.SEOLLAL -> KoName("설", full = "설 기원 미사", review = Review.ResearchCited)
    VotiveMassId.CHUSEOK -> KoName("한가위", full = "한가위 수확 감사 미사", review = Review.ResearchCited)
    VotiveMassId.ANDREW_KIM_TAEGON_DEVOTIONAL -> KoName(
        "한국 성직자들의 수호자 성 김대건 안드레아 사제 순교자",
        full = "한국 성직자들의 수호자 성 김대건 안드레아 사제 순교자 신심 미사",
        review = Review.ResearchCited,
    )
}
