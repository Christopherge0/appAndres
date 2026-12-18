package com.petalo.core.health

/**
 * Referencia bibliografica visible en la app.
 *
 * [accessed] indica que es una pagina web que se revisa periodicamente: el ano es el de
 * consulta. Si es false, el ano es el de publicacion de la guia.
 */
data class Reference(
    val id: String,
    val org: String,
    val title: String,
    val year: Int,
    val accessed: Boolean = true,
) {
    /** Forma corta para las tarjetas: "NICE 2018" o "NHS (consultado en 2026)". */
    val short: String get() = if (accessed) "$org (consultado en $year)" else "$org $year"

    /** Cita completa para la lista de fuentes. */
    val full: String get() = if (accessed) "$org. $title. Consultado en $year." else "$org. $title. $year."
}

/** Catalogo de fuentes usadas en las lecturas, las senales y los avisos. */
object References {
    private const val CONSULTED = 2026

    val ACOG_AUB = Reference("acog_aub", "ACOG", "Abnormal Uterine Bleeding (FAQ para pacientes)", CONSULTED)
    val ACOG_INFERTILITY = Reference("acog_infertility", "ACOG", "Evaluating Infertility (FAQ para pacientes)", CONSULTED)
    val CDC_HMB = Reference("cdc_hmb", "CDC", "Heavy Menstrual Bleeding", CONSULTED)

    val NICE_HMB = Reference("nice_ng88", "NICE", "Heavy menstrual bleeding: assessment and management (NG88)", 2018, accessed = false)
    val NICE_ENDO = Reference("nice_ng73", "NICE", "Endometriosis: diagnosis and management (NG73)", 2017, accessed = false)
    val NICE_MENOPAUSE = Reference("nice_ng23", "NICE", "Menopause: identification and management (NG23)", 2015, accessed = false)
    val NICE_FERTILITY = Reference("nice_cg156", "NICE", "Fertility problems: assessment and treatment (CG156)", 2013, accessed = false)

    val WHO_MEC = Reference("who_mec", "OMS", "Medical eligibility criteria for contraceptive use, 5.ª edición", 2015, accessed = false)
    val WHO_CERVICAL = Reference("who_cervical", "OMS", "Guideline for screening and treatment of cervical pre-cancer lesions, 2.ª edición", 2021, accessed = false)
    val WHO_ANC = Reference("who_anc", "OMS", "Recommendations on antenatal care for a positive pregnancy experience", 2016, accessed = false)
    val WHO_ENDO = Reference("who_endo", "OMS", "Endometriosis (nota descriptiva)", CONSULTED)
    val WHO_PCOS = Reference("who_pcos", "OMS", "Polycystic ovary syndrome (nota descriptiva)", CONSULTED)

    val NHS_MIGRAINE = Reference("nhs_migraine", "NHS", "Migraine", CONSULTED)
    val NHS_HEAVY = Reference("nhs_heavy", "NHS", "Heavy periods", CONSULTED)
    val NHS_STOPPED = Reference("nhs_stopped", "NHS", "Stopped or missed periods", CONSULTED)
    val NHS_BETWEEN = Reference("nhs_between", "NHS", "Bleeding between periods", CONSULTED)
    val NHS_ENDO = Reference("nhs_endo", "NHS", "Endometriosis", CONSULTED)
    val NHS_PCOS = Reference("nhs_pcos", "NHS", "Polycystic ovary syndrome", CONSULTED)
    val NHS_DISCHARGE = Reference("nhs_discharge", "NHS", "Vaginal discharge", CONSULTED)
    val NHS_UTI = Reference("nhs_uti", "NHS", "Urinary tract infections (UTIs)", CONSULTED)
    val NHS_MENOPAUSE = Reference("nhs_menopause", "NHS", "Menopause", CONSULTED)
    val NHS_BREAST = Reference("nhs_breast", "NHS", "Breast cancer in women: symptoms", CONSULTED)
    val NHS_PMS = Reference("nhs_pms", "NHS", "PMS (premenstrual syndrome)", CONSULTED)
    val NHS_DEPRESSION = Reference("nhs_depression", "NHS", "Depression in adults", CONSULTED)
    val NHS_IRON = Reference("nhs_iron", "NHS", "Iron deficiency anaemia", CONSULTED)
    val NHS_PELVIC_FLOOR = Reference("nhs_pelvic_floor", "NHS", "Pelvic floor exercises", CONSULTED)
    val NHS_EC = Reference("nhs_ec", "NHS", "Emergency contraception", CONSULTED)
    val NHS_TRYING = Reference("nhs_trying", "NHS", "Trying to get pregnant", CONSULTED)
    val NHS_PREG_BLEEDING = Reference("nhs_preg_bleeding", "NHS", "Vaginal bleeding in pregnancy", CONSULTED)
    val NHS_PREG_URGENT = Reference("nhs_preg_urgent", "NHS", "Pregnancy: when to get urgent help", CONSULTED)
    val NHS_POSTNATAL = Reference("nhs_postnatal", "NHS", "Postnatal depression", CONSULTED)
    val NHS_OEDEMA = Reference("nhs_oedema", "NHS", "Swollen ankles, feet and legs (oedema)", CONSULTED)
    val NHS_WATER = Reference("nhs_water", "NHS", "Water, drinks and your health", CONSULTED)
    val NHS_EATWELL = Reference("nhs_eatwell", "NHS", "Eating a balanced diet", CONSULTED)
    val NHS_BREATHING = Reference("nhs_breathing", "NHS", "Breathing exercises for stress", CONSULTED)
    val NHS_STRESS = Reference("nhs_stress", "NHS", "10 stress busters", CONSULTED)
    val WHO_ACTIVITY = Reference("who_activity", "OMS", "Guidelines on physical activity and sedentary behaviour", 2020, accessed = false)
    val WHO_STRESS = Reference("who_stress", "OMS", "Doing what matters in times of stress: an illustrated guide", 2020, accessed = false)
    val OWH_AUTOIMMUNE = Reference("owh_autoimmune", "Office on Women's Health (EE. UU.)", "Autoimmune diseases", CONSULTED)
    val JHM_AUTOIMMUNE = Reference("jhm_autoimmune", "Johns Hopkins Medicine", "Autoimmune Disease and Women", CONSULTED)
    val NHS_LUPUS = Reference("nhs_lupus", "NHS", "Lupus: symptoms", CONSULTED)
    val NHS_RA = Reference("nhs_ra", "NHS", "Rheumatoid arthritis: symptoms", CONSULTED)
    val CDC_BP = Reference("cdc_bp", "CDC", "About High Blood Pressure", CONSULTED)
    val NHS_BP_TEST = Reference("nhs_bp_test", "NHS", "Blood pressure test", CONSULTED)
    val NHS_LOW_BP = Reference("nhs_low_bp", "NHS", "Low blood pressure (hypotension)", CONSULTED)
    val NHS_PREECLAMPSIA = Reference("nhs_preeclampsia", "NHS", "Pre-eclampsia: symptoms", CONSULTED)
    val NHS_PILL = Reference("nhs_pill", "NHS", "Combined pill: side effects", CONSULTED)
    val HSF_WOMEN_BP = Reference("hsf_women_bp", "Heart and Stroke Foundation (Canadá)", "High blood pressure in women", CONSULTED)
    val MAYO_MENOPAUSE_BP = Reference("mayo_menopause_bp", "Mayo Clinic", "Is there a connection between menopause and high blood pressure?", CONSULTED)
    val WHO_WORK = Reference("who_work", "OMS", "Guidelines on mental health at work", 2022, accessed = false)

    val all: List<Reference> = listOf(
        ACOG_AUB, ACOG_INFERTILITY, CDC_HMB,
        NICE_HMB, NICE_ENDO, NICE_MENOPAUSE, NICE_FERTILITY,
        WHO_MEC, WHO_CERVICAL, WHO_ANC, WHO_ENDO, WHO_PCOS,
        NHS_MIGRAINE, NHS_HEAVY, NHS_STOPPED, NHS_BETWEEN, NHS_ENDO, NHS_PCOS, NHS_DISCHARGE, NHS_UTI,
        NHS_MENOPAUSE, NHS_BREAST, NHS_PMS, NHS_DEPRESSION, NHS_IRON, NHS_PELVIC_FLOOR, NHS_EC, NHS_TRYING,
        NHS_PREG_BLEEDING, NHS_PREG_URGENT, NHS_POSTNATAL, NHS_OEDEMA,
        NHS_WATER, NHS_EATWELL, NHS_BREATHING, NHS_STRESS, WHO_ACTIVITY, WHO_STRESS, WHO_WORK,
        OWH_AUTOIMMUNE, JHM_AUTOIMMUNE, NHS_LUPUS, NHS_RA,
        CDC_BP, NHS_BP_TEST, NHS_LOW_BP, NHS_PREECLAMPSIA, NHS_PILL, HSF_WOMEN_BP, MAYO_MENOPAUSE_BP,
    )

    fun short(refs: List<Reference>): String = refs.joinToString(" · ") { it.short }
}
