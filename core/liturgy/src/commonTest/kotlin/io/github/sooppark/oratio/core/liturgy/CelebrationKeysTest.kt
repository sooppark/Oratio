package io.github.sooppark.oratio.core.liturgy

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * key는 저장된다(위젯 JSON, F7 축일). 뒤에만 덧붙이고, 이름을 바꾸거나 순서를 바꾸지 않는다. id를 더하려면
 * enum과 아래 스냅샷의 끝에 함께 덧붙인다. 기존 줄은 고치지 않는다.
 */
class CelebrationKeysTest {

    /** 전례일 key는 덧붙이기만 한다. */
    @Test
    fun celebrationKeysAreAppendOnly() {
        // given
        val keys = CelebrationId.entries.map { it.key }

        // when & then
        assertEquals(CELEBRATION_KEYS, keys.take(CELEBRATION_KEYS.size), "existing keys changed: keys are append-only")
        assertEquals(CELEBRATION_KEYS.size, keys.size, "new key: append it to CELEBRATION_KEYS")
    }

    /** 기원·신심 미사 key는 덧붙이기만 한다. */
    @Test
    fun votiveKeysAreAppendOnly() {
        // when & then
        assertEquals(listOf("seollal", "chuseok", "andrew_kim_taegon_devotional"), VotiveMassId.entries.map { it.key })
    }

    /** 모든 key는 서로 다르고 snake_case다. */
    @Test
    fun keysAreUniqueSnakeCase() {
        // given
        val keys = CelebrationId.entries.map { it.key } + VotiveMassId.entries.map { it.key }

        // when & then
        assertEquals(keys.size, keys.toSet().size, "duplicate key")
        assertTrue(keys.all { Regex("[a-z][a-z0-9_]*").matches(it) }, keys.filterNot { Regex("[a-z][a-z0-9_]*").matches(it) }.toString())
    }

    private companion object {
        val CELEBRATION_KEYS = listOf(
            // 시간 전례
            "nativity_of_the_lord", "mary_mother_of_god", "epiphany_of_the_lord", "baptism_of_the_lord",
            "holy_family_of_jesus_mary_and_joseph", "ash_wednesday", "palm_sunday_of_the_passion_of_the_lord",
            "thursday_of_the_lords_supper", "friday_of_the_passion_of_the_lord", "holy_saturday", "easter_sunday",
            "ascension_of_the_lord", "pentecost_sunday", "mary_mother_of_the_church", "most_holy_trinity",
            "most_holy_body_and_blood_of_christ", "most_sacred_heart_of_jesus", "immaculate_heart_of_mary",
            "our_lord_jesus_christ_king_of_the_universe",
            // 보편 전례력
            "basil_the_great_and_gregory_nazianzen_bishops", "anthony_of_egypt_abbot", "agnes_of_rome_virgin",
            "francis_de_sales_bishop", "conversion_of_saint_paul_the_apostle", "timothy_of_ephesus_and_titus_of_crete_bishops",
            "thomas_aquinas_priest", "john_bosco_priest", "presentation_of_the_lord", "agatha_of_sicily_virgin",
            "paul_miki_and_companions_martyrs", "scholastica_of_nursia_virgin",
            "cyril_constantine_the_philosopher_monk_and_methodius_michael_of_thessaloniki_bishop",
            "chair_of_saint_peter_the_apostle", "polycarp_of_smyrna_bishop", "perpetua_of_carthage_and_felicity_of_carthage_martyrs",
            "joseph_spouse_of_mary", "annunciation_of_the_lord", "john_baptist_de_la_salle_priest",
            "stanislaus_of_szczepanow_bishop", "mark_evangelist", "catherine_of_siena_virgin", "athanasius_of_alexandria_bishop",
            "philip_and_james_apostles", "matthias_apostle", "philip_neri_priest", "visitation_of_mary", "justin_martyr",
            "charles_lwanga_and_companions_martyrs", "boniface_of_mainz_bishop", "barnabas_apostle", "anthony_of_padua_priest",
            "aloysius_gonzaga_religious", "nativity_of_john_the_baptist", "irenaeus_of_lyon_bishop", "peter_and_paul_apostles",
            "thomas_apostle", "benedict_of_nursia_abbot", "bonaventure_of_bagnoregio_bishop", "mary_magdalene", "james_apostle",
            "joachim_and_anne_parents_of_mary", "martha_of_bethany_mary_of_bethany_and_lazarus_of_bethany",
            "ignatius_of_loyola_priest", "alphonsus_mary_liguori_bishop", "john_mary_vianney_priest", "transfiguration_of_the_lord",
            "dominic_de_guzman_priest", "lawrence_of_rome_deacon", "clare_of_assisi_virgin", "maximilian_mary_raymund_kolbe_priest",
            "assumption_of_the_blessed_virgin_mary", "bernard_of_clairvaux_abbot", "pius_x_pope",
            "queenship_of_the_blessed_virgin_mary", "bartholomew_apostle", "monica_of_hippo", "augustine_of_hippo_bishop",
            "passion_of_saint_john_the_baptist", "gregory_i_the_great_pope", "nativity_of_the_blessed_virgin_mary",
            "john_chrysostom_bishop", "exaltation_of_the_holy_cross", "our_lady_of_sorrows",
            "cornelius_i_pope_and_cyprian_of_carthage_bishop_martyrs",
            "andrew_kim_tae_gon_priest_paul_chong_ha_sang_and_companions_martyrs", "matthew_apostle",
            "pius_francesco_forgione_priest", "vincent_de_paul_priest", "michael_gabriel_and_raphael_archangels",
            "jerome_of_stridon_priest", "therese_of_the_child_jesus_and_the_holy_face_of_lisieux_virgin", "holy_guardian_angels",
            "francis_of_assisi", "our_lady_of_the_rosary", "teresa_of_jesus_of_avila_virgin", "ignatius_of_antioch_bishop",
            "luke_evangelist", "simon_and_jude_apostles", "all_saints", "commemoration_of_all_the_faithful_departed",
            "charles_borromeo_bishop", "dedication_of_the_lateran_basilica", "leo_i_the_great_pope", "martin_of_tours_bishop",
            "josaphat_kuntsevych_bishop", "elizabeth_of_hungary_religious", "presentation_of_the_blessed_virgin_mary",
            "cecilia_of_rome_virgin", "andrew_dung_lac_priest_and_companions_martyrs", "andrew_apostle", "francis_xavier_priest",
            "ambrose_of_milan_bishop", "immaculate_conception_of_the_blessed_virgin_mary", "lucy_of_syracuse_virgin",
            "john_of_the_cross_priest", "stephen_the_first_martyr", "john_apostle", "holy_innocents_martyrs",
            // 한국
            "paul_yun_ji_chung_and_companions_martyrs",
        )
    }
}
