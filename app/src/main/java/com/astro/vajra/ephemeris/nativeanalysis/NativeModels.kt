package com.astro.vajra.ephemeris.nativeanalysis

import com.astro.vajra.core.common.StringKeyNative
import com.astro.vajra.core.model.Planet
import com.astro.vajra.core.model.PlanetPosition
import com.astro.vajra.core.model.ZodiacSign
import com.astro.vajra.ephemeris.AvasthaCalculator.PlanetaryAvastha
import com.astro.vajra.ephemeris.yoga.Yoga

data class NativeAnalysisResult(
    val characterAnalysis: CharacterAnalysis,
    val careerAnalysis: CareerAnalysis,
    val marriageAnalysis: MarriageAnalysis,
    val healthAnalysis: HealthAnalysis,
    val wealthAnalysis: WealthAnalysis,
    val educationAnalysis: EducationAnalysis,
    val spiritualAnalysis: SpiritualAnalysis,
    val keyStrengths: List<TraitInfo>,
    val keyChallenges: List<TraitInfo>,
    val overallScore: Double,
    val temporalPatterns: List<TemporalPattern> = emptyList(),
    val evidenceHighlights: List<String> = emptyList(),
    val contradictions: List<ContradictionInsight> = emptyList(),
    val styleProfile: NarrativeStyleProfile = NarrativeStyleProfile(),
    val karmicDebt: KarmicDebtProfile = KarmicDebtProfile(),
    val planetRegulation: List<PlanetRegulation> = emptyList(),
    val roadmap: LifeRoadmap = LifeRoadmap(),
    val remedyPlan: List<RemedyMechanismPlan> = emptyList(),
    val whatNotToForceNow: List<String> = emptyList(),
    val houseLordAgendaMatrix: List<NativeAreaAgenda> = emptyList(),
    val careerFitProfile: CareerFitProfile = CareerFitProfile()
)

data class CharacterAnalysis(
    val ascendantSign: ZodiacSign,
    val moonSign: ZodiacSign,
    val sunSign: ZodiacSign,
    val ascendantTrait: StringKeyNative,
    val moonTrait: StringKeyNative,
    val nakshatraInfluence: String,
    val nakshatraInfluenceNe: String,
    val lagnaLordAvastha: PlanetaryAvastha?,
    val lagnaBindus: Int,
    val personalityYogas: List<Yoga>,
    val personalityStrength: StrengthLevel,
    val dominantElement: Element,
    val dominantModality: Modality,
    val summaryEn: String,
    val summaryNe: String,
    val temperamentProfile: TemperamentProfile = TemperamentProfile()
)

data class CareerAnalysis(
    val tenthLord: Planet,
    val tenthLordHouse: Int,
    val tenthLordDignity: PlanetaryDignity,
    val tenthHousePlanets: List<Planet>,
    val tenthLordAvastha: PlanetaryAvastha?,
    val d10Ascendant: ZodiacSign?,
    val d10TenthLord: Planet?,
    val tenthHouseBindus: Int,
    val careerYogas: List<Yoga>,
    val careerIndicators: List<StringKeyNative>,
    val favorableFields: List<String>,
    val favorableFieldsNe: List<String>,
    val careerStrength: StrengthLevel,
    val summaryEn: String,
    val summaryNe: String,
    val subdomains: List<SubdomainScore> = emptyList()
)

data class MarriageAnalysis(
    val seventhLord: Planet,
    val seventhLordHouse: Int,
    val seventhLordDignity: PlanetaryDignity,
    val venusPosition: PlanetPosition?,
    val venusStrength: StrengthLevel,
    val venusAvastha: PlanetaryAvastha?,
    val d9Ascendant: ZodiacSign?,
    val d9SeventhLord: Planet?,
    val seventhHouseBindus: Int,
    val marriageYogas: List<Yoga>,
    val marriageTiming: MarriageTiming,
    val spouseNature: String,
    val spouseNatureNe: String,
    val relationshipStrength: StrengthLevel,
    val summaryEn: String,
    val summaryNe: String,
    val subdomains: List<SubdomainScore> = emptyList()
)

data class HealthAnalysis(
    val ascendantStrength: StrengthLevel,
    val sixthLord: Planet,
    val eighthLord: Planet,
    val lagnaLordAvastha: PlanetaryAvastha?,
    val sixthHouseBindus: Int,
    val eighthHouseBindus: Int,
    val healthYogas: List<Yoga>,
    val constitution: ConstitutionType,
    val vulnerableAreas: StringKeyNative,
    val longevityIndicator: LongevityIndicator,
    val healthConcerns: List<String>,
    val healthConcernsNe: List<String>,
    val summaryEn: String,
    val summaryNe: String
)

data class WealthAnalysis(
    val secondLord: Planet,
    val secondLordStrength: StrengthLevel,
    val eleventhLord: Planet,
    val eleventhLordStrength: StrengthLevel,
    val jupiterStrength: StrengthLevel,
    val jupiterAvastha: PlanetaryAvastha?,
    val secondHouseBindus: Int,
    val eleventhHouseBindus: Int,
    val dhanaYogaPresent: Boolean,
    val wealthYogas: List<Yoga>,
    val primarySources: List<String>,
    val primarySourcesNe: List<String>,
    val wealthPotential: StrengthLevel,
    val summaryEn: String,
    val summaryNe: String,
    val subdomains: List<SubdomainScore> = emptyList()
)

data class EducationAnalysis(
    val fourthLord: Planet,
    val fifthLord: Planet,
    val mercuryStrength: StrengthLevel,
    val mercuryAvastha: PlanetaryAvastha?,
    val fourthHouseBindus: Int,
    val fifthHouseBindus: Int,
    val d24Ascendant: ZodiacSign?,
    val educationYogas: List<Yoga>,
    val jupiterAspectOnEducation: Boolean,
    val favorableSubjects: List<String>,
    val favorableSubjectsNe: List<String>,
    val academicPotential: StrengthLevel,
    val summaryEn: String,
    val summaryNe: String
)

data class SpiritualAnalysis(
    val ninthLord: Planet,
    val twelfthLord: Planet,
    val ketuPosition: PlanetPosition?,
    val jupiterStrength: StrengthLevel,
    val ninthHouseBindus: Int,
    val spiritualYogas: List<Yoga>,
    val spiritualInclination: StrengthLevel,
    val recommendedPractices: List<String>,
    val recommendedPracticesNe: List<String>,
    val summaryEn: String,
    val summaryNe: String
)

data class TraitInfo(
    val trait: StringKeyNative,
    val strength: StrengthLevel,
    val planet: Planet?
)

data class SubdomainScore(
    val nameEn: String,
    val nameNe: String,
    val score: Int,
    val summaryEn: String,
    val summaryNe: String
)

data class TemperamentProfile(
    val cognitiveStyle: String = "",
    val emotionalRegulation: String = "",
    val dutyVsDesireConflict: String = "",
    val relationalAttachmentPattern: String = "",
    val ambitionStyle: String = "",
    val spiritualOrientation: String = "",
    val shadowExpression: String = "",
    val integratedExpression: String = ""
)

data class TemporalPattern(
    val motif: String,
    val supportingWindows: List<String>,
    val strength: Int,
    val summary: String
)

data class ContradictionInsight(
    val tension: String,
    val growthPath: String,
    val severity: StrengthLevel
)

data class NarrativeStyleProfile(
    val dominantPlanet: Planet? = null,
    val toneLabel: String = "Balanced",
    val toneDescription: String = "Interpretation stays balanced, practical, and evidence-linked."
)

data class KarmicDebtProfile(
    val index: Int = 0,
    val severity: StrengthLevel = StrengthLevel.MODERATE,
    val signatures: List<String> = emptyList(),
    val summary: String = ""
)

data class PlanetRegulation(
    val planet: Planet,
    val score: Int,
    val isOverexpressed: Boolean,
    val risk: String,
    val corrective: String
)

data class NativeAreaAgenda(
    val areaName: String,
    val promiseLord: String,
    val resistanceLord: String,
    val deliveryLord: String,
    val summary: String
)

data class CareerFitProfile(
    val bureaucracy: Int = 50,
    val autonomy: Int = 50,
    val ambiguity: Int = 50,
    val speed: Int = 50,
    val teaching: Int = 50,
    val deepWork: Int = 50,
    val prestigeSystems: Int = 50,
    val serviceSystems: Int = 50,
    val summary: String = ""
)

enum class RemedyIntent(val displayName: String, val displayNameNe: String) {
    PACIFY_AFFLICTION("Pacify affliction", "पीडा शान्त पार्नु"),
    STRENGTHEN_WEAK_BENEFIC("Strengthen weak benefic", "कमजोर शुभ ग्रह बलियो बनाउनु"),
    REGULATE_ELEMENTAL_EXCESS("Regulate elemental excess", "तत्त्व असन्तुलन मिलाउनु"),
    STABILIZE_MIND("Stabilize mind", "मन स्थिर बनाउनु"),
    IMPROVE_DISCIPLINE("Improve discipline", "अनुशासन बढाउनु"),
    INCREASE_SATTVA("Increase sattva", "सत्त्व बढाउनु")
}

data class RemedyMechanismPlan(
    val intent: RemedyIntent,
    val target: String,
    val reason: String,
    val recommendations: List<String>
)

data class LifeRoadmap(
    val corePattern: String = "",
    val recurringObstacles: List<String> = emptyList(),
    val growthMechanism: String = "",
    val currentTiming: String = "",
    val leanInto: List<String> = emptyList(),
    val stopRepeating: List<String> = emptyList(),
    val ripeningNext: List<String> = emptyList()
)

enum class StrengthLevel(val value: Int, val displayName: String, val displayNameNe: String) {
    EXCELLENT(5, "Excellent", "उत्कृष्ट"),
    STRONG(4, "Strong", "बलियो"),
    MODERATE(3, "Moderate", "मध्यम"),
    WEAK(2, "Weak", "कमजोर"),
    AFFLICTED(1, "Afflicted", "पीडित")
}

enum class Element(val displayName: String, val displayNameNe: String) {
    FIRE("Fire", "अग्नि"),
    EARTH("Earth", "पृथ्वी"),
    AIR("Air", "वायु"),
    WATER("Water", "जल")
}

enum class Modality(val displayName: String, val displayNameNe: String) {
    CARDINAL("Cardinal (Chara)", "चर"),
    FIXED("Fixed (Sthira)", "स्थिर"),
    MUTABLE("Mutable (Dwiswabhava)", "द्विस्वभाव")
}

enum class MarriageTiming(val displayName: String, val displayNameNe: String) {
    EARLY("Early (before 27)", "प्रारम्भिक (२७ अघि)"),
    NORMAL("Normal (27-32)", "सामान्य (२७-३२)"),
    DELAYED("Delayed (after 32)", "ढिलो (३२ पछि)")
}

enum class ConstitutionType(val displayName: String, val displayNameNe: String) {
    STRONG("Strong", "बलियो"),
    MODERATE("Moderate", "मध्यम"),
    SENSITIVE("Sensitive", "संवेदनशील")
}

enum class LongevityIndicator(val displayName: String, val displayNameNe: String) {
    LONG("Long Life", "दीर्घ आयु"),
    MEDIUM("Medium Life", "मध्यम आयु"),
    REQUIRES_CARE("Requires Care", "हेरचाह आवश्यक")
}

enum class PlanetaryDignity(val displayName: String, val displayNameNe: String) {
    EXALTED("Exalted", "उच्च"),
    MOOLATRIKONA("Moolatrikona", "मूलत्रिकोण"),
    OWN_SIGN("Own Sign", "स्वगृह"),
    FRIEND_SIGN("Friend's Sign", "मित्र राशि"),
    NEUTRAL_SIGN("Neutral Sign", "सम राशि"),
    ENEMY_SIGN("Enemy's Sign", "शत्रु राशि"),
    DEBILITATED("Debilitated", "नीच")
}
