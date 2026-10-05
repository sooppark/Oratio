package io.github.sooppark.oratio.core.liturgy

import kotlinx.datetime.LocalDate

/** Grade of a celebration (대축일 / 축일 / 기념일 / 선택 기념일). */
enum class CelebrationGrade { SOLEMNITY, FEAST, MEMORIAL, OPTIONAL_MEMORIAL }

/** Which calendar a celebration comes from. Also the tie-break order at equal rank: Proper of Time first. */
enum class CalendarSource {
    /** 시간 전례 — the temporal cycle's own celebrations (Christmas, Easter, Trinity, …). */
    PROPER_OF_TIME,

    /** 보편 전례력 — General Roman Calendar. */
    GENERAL_ROMAN,

    /** 한국 고유 전례력 — proper calendar of the Church in Korea (CBCK). */
    KOREA,
}

/**
 * A celebration kept (or commemorated) on a day.
 *
 * @property grade null for days that have no grade of their own: Ash Wednesday, Palm Sunday, the Triduum days and
 *   All Souls.
 * @property rank precedence (UNLY 59) of the celebration.
 * @property color the celebration's liturgical colour (GIRM 346).
 * @property transferredFrom the date the celebration was moved from (UNLY 5, 60), or null when kept on its own date.
 */
data class Celebration(
    val id: CelebrationId,
    val grade: CelebrationGrade?,
    val rank: LiturgicalRank,
    val color: LiturgicalColor,
    val source: CalendarSource,
    val transferredFrom: LocalDate? = null,
)

/**
 * Every celebration the engine knows. [key] is persisted (widget JSON, F7 name day): append-only, never renamed.
 * Keys are snake_case and match romcal ids where romcal has one (romcal 3.0.0-dev.140, checked 2026-10-03).
 * The declaration order is also the last tie-break (design §3 T3), so new ids are only ever appended.
 */
enum class CelebrationId(val key: String) {
    // Proper of Time
    CHRISTMAS("nativity_of_the_lord"),
    MARY_MOTHER_OF_GOD("mary_mother_of_god"),
    EPIPHANY("epiphany_of_the_lord"),
    BAPTISM_OF_THE_LORD("baptism_of_the_lord"),
    HOLY_FAMILY("holy_family_of_jesus_mary_and_joseph"),
    ASH_WEDNESDAY("ash_wednesday"),
    PALM_SUNDAY("palm_sunday_of_the_passion_of_the_lord"),
    HOLY_THURSDAY("thursday_of_the_lords_supper"),
    GOOD_FRIDAY("friday_of_the_passion_of_the_lord"),
    HOLY_SATURDAY("holy_saturday"),
    EASTER("easter_sunday"),
    ASCENSION("ascension_of_the_lord"),
    PENTECOST("pentecost_sunday"),
    MARY_MOTHER_OF_THE_CHURCH("mary_mother_of_the_church"),
    TRINITY("most_holy_trinity"),
    CORPUS_CHRISTI("most_holy_body_and_blood_of_christ"),
    SACRED_HEART("most_sacred_heart_of_jesus"),
    IMMACULATE_HEART("immaculate_heart_of_mary"),
    CHRIST_THE_KING("our_lord_jesus_christ_king_of_the_universe"),

    // General Roman Calendar, by date
    BASIL_AND_GREGORY("basil_the_great_and_gregory_nazianzen_bishops"),
    ANTHONY_ABBOT("anthony_of_egypt_abbot"),
    AGNES("agnes_of_rome_virgin"),
    FRANCIS_DE_SALES("francis_de_sales_bishop"),
    CONVERSION_OF_PAUL("conversion_of_saint_paul_the_apostle"),
    TIMOTHY_AND_TITUS("timothy_of_ephesus_and_titus_of_crete_bishops"),
    THOMAS_AQUINAS("thomas_aquinas_priest"),
    JOHN_BOSCO("john_bosco_priest"),
    PRESENTATION_OF_THE_LORD("presentation_of_the_lord"),
    AGATHA("agatha_of_sicily_virgin"),
    PAUL_MIKI_AND_COMPANIONS("paul_miki_and_companions_martyrs"),
    SCHOLASTICA("scholastica_of_nursia_virgin"),
    CYRIL_AND_METHODIUS("cyril_constantine_the_philosopher_monk_and_methodius_michael_of_thessaloniki_bishop"),
    CHAIR_OF_PETER("chair_of_saint_peter_the_apostle"),
    POLYCARP("polycarp_of_smyrna_bishop"),
    PERPETUA_AND_FELICITY("perpetua_of_carthage_and_felicity_of_carthage_martyrs"),
    JOSEPH("joseph_spouse_of_mary"),
    ANNUNCIATION("annunciation_of_the_lord"),
    JOHN_BAPTIST_DE_LA_SALLE("john_baptist_de_la_salle_priest"),
    STANISLAUS("stanislaus_of_szczepanow_bishop"),
    MARK("mark_evangelist"),
    CATHERINE_OF_SIENA("catherine_of_siena_virgin"),
    ATHANASIUS("athanasius_of_alexandria_bishop"),
    PHILIP_AND_JAMES("philip_and_james_apostles"),
    MATTHIAS("matthias_apostle"),
    PHILIP_NERI("philip_neri_priest"),
    VISITATION("visitation_of_mary"),
    JUSTIN("justin_martyr"),
    CHARLES_LWANGA_AND_COMPANIONS("charles_lwanga_and_companions_martyrs"),
    BONIFACE("boniface_of_mainz_bishop"),
    BARNABAS("barnabas_apostle"),
    ANTHONY_OF_PADUA("anthony_of_padua_priest"),
    ALOYSIUS_GONZAGA("aloysius_gonzaga_religious"),
    NATIVITY_OF_JOHN_THE_BAPTIST("nativity_of_john_the_baptist"),
    IRENAEUS("irenaeus_of_lyon_bishop"),
    PETER_AND_PAUL("peter_and_paul_apostles"),
    THOMAS("thomas_apostle"),
    BENEDICT("benedict_of_nursia_abbot"),
    BONAVENTURE("bonaventure_of_bagnoregio_bishop"),
    MARY_MAGDALENE("mary_magdalene"),
    JAMES("james_apostle"),
    JOACHIM_AND_ANNE("joachim_and_anne_parents_of_mary"),
    MARTHA_MARY_AND_LAZARUS("martha_of_bethany_mary_of_bethany_and_lazarus_of_bethany"),
    IGNATIUS_OF_LOYOLA("ignatius_of_loyola_priest"),
    ALPHONSUS_LIGUORI("alphonsus_mary_liguori_bishop"),
    JOHN_VIANNEY("john_mary_vianney_priest"),
    TRANSFIGURATION("transfiguration_of_the_lord"),
    DOMINIC("dominic_de_guzman_priest"),
    LAWRENCE("lawrence_of_rome_deacon"),
    CLARE("clare_of_assisi_virgin"),
    MAXIMILIAN_KOLBE("maximilian_mary_raymund_kolbe_priest"),
    ASSUMPTION("assumption_of_the_blessed_virgin_mary"),
    BERNARD("bernard_of_clairvaux_abbot"),
    PIUS_X("pius_x_pope"),
    QUEENSHIP_OF_MARY("queenship_of_the_blessed_virgin_mary"),
    BARTHOLOMEW("bartholomew_apostle"),
    MONICA("monica_of_hippo"),
    AUGUSTINE("augustine_of_hippo_bishop"),
    PASSION_OF_JOHN_THE_BAPTIST("passion_of_saint_john_the_baptist"),
    GREGORY_THE_GREAT("gregory_i_the_great_pope"),
    NATIVITY_OF_MARY("nativity_of_the_blessed_virgin_mary"),
    JOHN_CHRYSOSTOM("john_chrysostom_bishop"),
    EXALTATION_OF_THE_HOLY_CROSS("exaltation_of_the_holy_cross"),
    OUR_LADY_OF_SORROWS("our_lady_of_sorrows"),
    CORNELIUS_AND_CYPRIAN("cornelius_i_pope_and_cyprian_of_carthage_bishop_martyrs"),

    /** 9/20 — a memorial in the General Roman Calendar, a solemnity in Korea (see `data/KoreaProperCalendar.kt`). */
    KOREAN_MARTYRS("andrew_kim_tae_gon_priest_paul_chong_ha_sang_and_companions_martyrs"),
    MATTHEW("matthew_apostle"),
    PIO_OF_PIETRELCINA("pius_francesco_forgione_priest"),
    VINCENT_DE_PAUL("vincent_de_paul_priest"),
    ARCHANGELS("michael_gabriel_and_raphael_archangels"),
    JEROME("jerome_of_stridon_priest"),
    THERESE_OF_THE_CHILD_JESUS("therese_of_the_child_jesus_and_the_holy_face_of_lisieux_virgin"),
    GUARDIAN_ANGELS("holy_guardian_angels"),
    FRANCIS_OF_ASSISI("francis_of_assisi"),
    OUR_LADY_OF_THE_ROSARY("our_lady_of_the_rosary"),
    TERESA_OF_AVILA("teresa_of_jesus_of_avila_virgin"),
    IGNATIUS_OF_ANTIOCH("ignatius_of_antioch_bishop"),
    LUKE("luke_evangelist"),
    SIMON_AND_JUDE("simon_and_jude_apostles"),
    ALL_SAINTS("all_saints"),
    ALL_SOULS("commemoration_of_all_the_faithful_departed"),
    CHARLES_BORROMEO("charles_borromeo_bishop"),
    DEDICATION_OF_THE_LATERAN_BASILICA("dedication_of_the_lateran_basilica"),
    LEO_THE_GREAT("leo_i_the_great_pope"),
    MARTIN_OF_TOURS("martin_of_tours_bishop"),
    JOSAPHAT("josaphat_kuntsevych_bishop"),
    ELIZABETH_OF_HUNGARY("elizabeth_of_hungary_religious"),
    PRESENTATION_OF_MARY("presentation_of_the_blessed_virgin_mary"),
    CECILIA("cecilia_of_rome_virgin"),
    ANDREW_DUNG_LAC_AND_COMPANIONS("andrew_dung_lac_priest_and_companions_martyrs"),
    ANDREW("andrew_apostle"),
    FRANCIS_XAVIER("francis_xavier_priest"),
    AMBROSE("ambrose_of_milan_bishop"),
    IMMACULATE_CONCEPTION("immaculate_conception_of_the_blessed_virgin_mary"),
    LUCY("lucy_of_syracuse_virgin"),
    JOHN_OF_THE_CROSS("john_of_the_cross_priest"),
    STEPHEN("stephen_the_first_martyr"),
    JOHN_APOSTLE("john_apostle"),
    HOLY_INNOCENTS("holy_innocents_martyrs"),

    // Korea proper (no romcal id)
    PAUL_YUN_JI_CHUNG_AND_COMPANIONS("paul_yun_ji_chung_and_companions_martyrs"),
}
