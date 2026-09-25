package com.jyotish.sakha.ephemeris.nativeanalysis

import com.jyotish.sakha.core.common.Language
import com.jyotish.sakha.core.model.LifeArea
import com.jyotish.sakha.core.model.Nakshatra
import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.ZodiacSign

/**
 * The prose the Overview tab is made of, in both languages.
 *
 * The calculator decides which sentence is true of a chart; this decides how
 * that sentence reads. Keeping the two apart is what let the Nepali side
 * exist at all -- before this, every sentence on the Overview tab was an
 * English literal sitting inside an `if`, so a Nepali reader got the English.
 *
 * Nothing here is a template with a blank in it. Where a number or a planet
 * name has to appear, the whole line is written once per language around it,
 * because a Nepali sentence does not put its parts in the English order.
 */
internal object NativeVoice {

    private fun pick(language: Language, en: String, ne: String) =
        if (language == Language.NEPALI) ne else en

    fun digits(value: Int, language: Language): String =
        if (language != Language.NEPALI) value.toString()
        else value.toString().map { if (it in '0'..'9') ('०' + (it - '0')) else it }.joinToString("")

    // -------------------------------------------------------------------------
    // Narrative style
    // -------------------------------------------------------------------------

    fun toneLabel(planet: Planet?, language: Language): String = when (planet) {
        Planet.SATURN -> pick(language, "Saturnine", "शनि-प्रधान")
        Planet.VENUS -> pick(language, "Venusian", "शुक्र-प्रधान")
        Planet.MERCURY -> pick(language, "Mercurial", "बुध-प्रधान")
        Planet.JUPITER -> pick(language, "Jovian", "बृहस्पति-प्रधान")
        Planet.MARS -> pick(language, "Martian", "मंगल-प्रधान")
        Planet.MOON -> pick(language, "Lunar", "चन्द्र-प्रधान")
        else -> pick(language, "Balanced", "सन्तुलित")
    }

    fun toneDescription(planet: Planet?, language: Language): String = when (planet) {
        Planet.SATURN -> pick(
            language,
            "Read this soberly: it is about what gets earned and what it costs.",
            "यो गम्भीर भएर पढ्नुहोस् — के कमाइन्छ र त्यसको मोल के हो, कुरा त्यति हो।"
        )
        Planet.VENUS -> pick(
            language,
            "Read this through relationship and value: what is worth having, and to whom.",
            "यो सम्बन्ध र मूल्यको नजरले पढ्नुहोस् — के पाउन लायक छ, र कसका लागि।"
        )
        Planet.MERCURY -> pick(
            language,
            "Read this analytically: the distinctions matter more than the sweeping statements.",
            "यो केलाएर पढ्नुहोस् — ठूला भनाइभन्दा साना भिन्नताको अर्थ बढी छ।"
        )
        Planet.JUPITER -> pick(
            language,
            "Read this for meaning: the separate parts matter less than what they add up to.",
            "यो अर्थ खोज्दै पढ्नुहोस् — छुट्टाछुट्टै टुक्राभन्दा तिनले जोडेर बनाउने चित्र ठूलो हो।"
        )
        Planet.MARS -> pick(
            language,
            "Read this directly: force, risk, and what you are prepared to do about it.",
            "यो सिधा पढ्नुहोस् — बल, जोखिम, र त्यसबारे तपाईं के गर्न तयार हुनुहुन्छ।"
        )
        Planet.MOON -> pick(
            language,
            "Read this personally: feeling, memory, and what keeps coming round again.",
            "यो आफ्नै कुरा ठानेर पढ्नुहोस् — भावना, सम्झना, र बारम्बार फर्किआउने कुरा।"
        )
        else -> pick(
            language,
            "Interpretation stays practical and evidence-linked.",
            "व्याख्या व्यावहारिक र प्रमाणमा अडिएको रहन्छ।"
        )
    }

    /** Opens a section, so it keeps its trailing space in both languages. */
    fun styleOpening(planet: Planet?, language: Language): String = when (planet) {
        Planet.SATURN -> pick(
            language,
            "You read best in plain terms, with the consequences left in. ",
            "तपाईं सिधा र परिणामसहितको भाषा राम्ररी बुझ्नुहुन्छ। "
        )
        Planet.VENUS -> pick(
            language,
            "You read through taste, harmony and what feels worth having. ",
            "तपाईं रुचि, मेल र पाउन लायक लाग्ने कुराको नजरले बुझ्नुहुन्छ। "
        )
        Planet.MERCURY -> pick(
            language,
            "You read through pattern and distinction, and you adapt fast. ",
            "तपाईं ढाँचा र भिन्नता केलाएर बुझ्नुहुन्छ, र छिट्टै ढल्न सक्नुहुन्छ। "
        )
        Planet.JUPITER -> pick(
            language,
            "You read through meaning and principle; the details matter less than what they add up to. ",
            "तपाईं अर्थ र सिद्धान्तबाट बुझ्नुहुन्छ; विवरणभन्दा तिनको कुल जोड ठूलो हुन्छ। "
        )
        Planet.MARS -> pick(
            language,
            "You read through force and risk, and you would rather meet a thing head on. ",
            "तपाईं बल र जोखिमबाट बुझ्नुहुन्छ, र कुरालाई सिधै भिड्न रुचाउनुहुन्छ। "
        )
        Planet.MOON -> pick(
            language,
            "You read through feeling and memory, and you notice things coming round again. ",
            "तपाईं भावना र सम्झनाबाट बुझ्नुहुन्छ, र फर्किआउने कुरा छिट्टै चाल पाउनुहुन्छ। "
        )
        else -> pick(
            language,
            "This is read from evidence and from what has actually repeated in your life. ",
            "यो प्रमाण र तपाईंको जीवनमा साँच्चै दोहोरिएका कुराबाट पढिएको हो। "
        )
    }

    fun shadow(planet: Planet?, language: Language): String = when (planet) {
        Planet.SATURN -> pick(
            language,
            "The shadow is rigidity: hardening yourself, fixating on the delay, staying loyal to a burden past the point where it helps.",
            "छायाँ कठोरता हो — आफूलाई कडा बनाउनु, ढिलाइमै अडिइरहनु, र काम नलाग्ने भइसकेपछि पनि बोझप्रति वफादार रहनु।"
        )
        Planet.VENUS -> pick(
            language,
            "The shadow is comfort-seeking: smoothing it over, choosing the pleasant version, keeping the peace instead of telling the truth.",
            "छायाँ सजिलो खोज्नु हो — कुरा पुछपाछ गरेर मिलाउनु, रमाइलो संस्करण रोज्नु, र सत्य भन्नुको साटो शान्ति जोगाउनु।"
        )
        Planet.MERCURY -> pick(
            language,
            "The shadow is over-analysis: breaking it into pieces, scattering, being clever where depth was what was needed.",
            "छायाँ अति विश्लेषण हो — टुक्रा-टुक्रा पार्नु, छरिनु, र गहिराइ चाहिएको ठाउँमा चतुर्‍याइँ देखाउनु।"
        )
        Planet.JUPITER -> pick(
            language,
            "The shadow is inflation: promising more than you can carry, and being certain about things you have not lived.",
            "छायाँ फुलाउनु हो — बोक्न नसक्ने वाचा गर्नु, र नभोगेका कुरामा पनि निश्चित हुनु।"
        )
        Planet.MARS -> pick(
            language,
            "The shadow is over-force: escalating a fight, and acting before you know what it means.",
            "छायाँ अतिबल हो — झगडा बढाउनु, र अर्थ बुझ्नुअघि नै हात हाल्नु।"
        )
        Planet.MOON -> pick(
            language,
            "The shadow is over-absorption: judging by mood, and not being able to tell your feeling from the room's.",
            "छायाँ अति सोस्नु हो — मनस्थितिले न्याय गर्नु, र आफ्नो भावनालाई वरिपरिको भावनासँग छुट्याउन नसक्नु।"
        )
        else -> pick(
            language,
            "The shadow shows up when the insight never reaches your conduct.",
            "बुझाइ आचरणसम्म नपुग्दा छायाँ देखिन्छ।"
        )
    }

    fun integrated(planet: Planet?, language: Language): String = when (planet) {
        Planet.SATURN -> pick(
            language,
            "At its best this is mature discipline: steady under pressure, honest about the long horizon.",
            "उत्कृष्ट रूपमा यो परिपक्व अनुशासन हो — दबाबमा स्थिर, र लामो बाटोबारे इमानदार।"
        )
        Planet.VENUS -> pick(
            language,
            "At its best this is refined relating: beauty with boundaries, connection led by what you actually value.",
            "उत्कृष्ट रूपमा यो परिष्कृत सम्बन्ध हो — सीमासहितको सौन्दर्य, र आफ्नो साँचो मूल्यले डोऱ्याएको नजिकपन।"
        )
        Planet.MERCURY -> pick(
            language,
            "At its best this is clear reasoning and language that makes life easier rather than cleverer.",
            "उत्कृष्ट रूपमा यो प्रस्ट तर्क र जीवन सजिलो बनाउने भाषा हो, चतुर देखिने भाषा होइन।"
        )
        Planet.JUPITER -> pick(
            language,
            "At its best this is wise expansion: growth with principle, generosity with discernment.",
            "उत्कृष्ट रूपमा यो विवेकसहितको विस्तार हो — सिद्धान्तसहितको वृद्धि, र छानबिनसहितको उदारता।"
        )
        Planet.MARS -> pick(
            language,
            "At its best this is clean courage: decisive, strong, and not violent about it.",
            "उत्कृष्ट रूपमा यो सफा साहस हो — निर्णायक, बलियो, तर हिंसक होइन।"
        )
        Planet.MOON -> pick(
            language,
            "At its best this is emotional intelligence: present, responsive, and still bounded.",
            "उत्कृष्ट रूपमा यो भावनात्मक समझ हो — उपस्थित, प्रतिक्रियाशील, तर सीमासहित।"
        )
        else -> pick(
            language,
            "At its best this is awareness used to choose a better repetition.",
            "उत्कृष्ट रूपमा यो सचेतनालाई अझ राम्रो दोहोरो रोज्न प्रयोग गर्नु हो।"
        )
    }

    /**
     * Read on its own line in the regulation card, so it is a sentence rather
     * than the bare list of nouns it used to be.
     */
    fun overexpressionRisk(planet: Planet, language: Language): String = when (planet) {
        Planet.SATURN -> pick(
            language,
            "Overexpressed, this hardens into rigidity, fear dressed up as patience, isolation, and duty that erases you.",
            "अति भएपछि यो कठोरता, धैर्यको भेषमा आउने डर, एक्लोपन, र आफूलाई मेटाउने कर्तव्यमा बदलिन्छ।"
        )
        Planet.MARS -> pick(
            language,
            "Overexpressed, this turns into overforce, impatience, injury, and escalation nobody needed.",
            "अति भएपछि यो अतिबल, अधैर्य, चोट, र कसैलाई नचाहिने झगडामा बदलिन्छ।"
        )
        Planet.RAHU -> pick(
            language,
            "Overexpressed, this turns into overreach, compulsion, volatility, and growth chased with nothing holding it.",
            "अति भएपछि यो हद नाघ्ने चाह, बाध्यता, अस्थिरता, र आधारबिनाको वृद्धिको पछि दौडाइमा बदलिन्छ।"
        )
        Planet.SUN -> pick(
            language,
            "Overexpressed, this turns into pride, burnout, and taking up more room than the situation needs.",
            "अति भएपछि यो अहंकार, थकान, र अवस्थाले मागेभन्दा बढी ठाउँ ओगट्ने बानीमा बदलिन्छ।"
        )
        Planet.VENUS -> pick(
            language,
            "Overexpressed, this drifts into comfort, appeasement, and quietly diluted standards.",
            "अति भएपछि यो आरामतिरको बहाव, मनाइराख्ने बानी, र चुपचाप खस्किँदै जाने स्तरमा बदलिन्छ।"
        )
        Planet.MERCURY -> pick(
            language,
            "Overexpressed, this turns into overthinking, scattering, and endless revision.",
            "अति भएपछि यो अति सोचाइ, छरपस्ट, र कहिल्यै नसकिने संशोधनमा बदलिन्छ।"
        )
        Planet.MOON -> pick(
            language,
            "Overexpressed, this turns into emotional flooding, taking your mood for the truth, and depending on the atmosphere.",
            "अति भएपछि यो भावनाको बाढी, मनस्थितिलाई नै सत्य ठान्ने बानी, र वरिपरिको हावामाथिको निर्भरतामा बदलिन्छ।"
        )
        Planet.JUPITER -> pick(
            language,
            "Overexpressed, this turns into overpromising, trusting too fast, and optimism that costs money.",
            "अति भएपछि यो बढी वाचा, हतारको विश्वास, र पैसा खाने आशावादमा बदलिन्छ।"
        )
        Planet.KETU -> pick(
            language,
            "Overexpressed, this turns into withdrawal past the point of use, disconnection, and detachment gone cold.",
            "अति भएपछि यो काम नलाग्ने हदसम्मको पछि हट्नु, सम्बन्धविच्छेद, र चिसो भइसकेको वैराग्यमा बदलिन्छ।"
        )
        else -> pick(
            language,
            "Overexpressed, this becomes hard to predict.",
            "अति भएपछि यसको अभिव्यक्ति अनुमान गर्न गाह्रो हुन्छ।"
        )
    }

    // -------------------------------------------------------------------------
    // Temperament
    // -------------------------------------------------------------------------

    enum class Cognition { LIVED, SYSTEMS, LAYERS, PRACTICAL }

    fun cognition(kind: Cognition, language: Language): String = when (kind) {
        Cognition.LIVED -> pick(
            language,
            "You work things out by living them rather than by analysing them first.",
            "तपाईं कुरा पहिले केलाएरभन्दा भोगेर बुझ्नुहुन्छ।"
        )
        Cognition.SYSTEMS -> pick(
            language,
            "You think in comparisons and systems: you want the mechanism, not the summary.",
            "तपाईं तुलना र प्रणालीमा सोच्नुहुन्छ — तपाईंलाई सार होइन, संयन्त्र चाहिन्छ।"
        )
        Cognition.LAYERS -> pick(
            language,
            "You think in layers and atmospheres — you know the answer before you can justify it.",
            "तपाईं तह र वातावरणमा सोच्नुहुन्छ — कारण दिन नसक्दै तपाईंलाई उत्तर थाहा हुन्छ।"
        )
        Cognition.PRACTICAL -> pick(
            language,
            "You reason practically but notice patterns other people would dismiss as coincidence.",
            "तपाईं व्यावहारिक ढंगले सोच्नुहुन्छ, तर अरूले संयोग भनेर पन्छाउने ढाँचा पनि देख्नुहुन्छ।"
        )
    }

    enum class Emotion { SITUATIONAL, SOFT, HELD, FAST, RHYTHM }

    fun emotion(kind: Emotion, language: Language): String = when (kind) {
        Emotion.SITUATIONAL -> pick(
            language,
            "Emotion here is situational: it follows what is happening rather than a fixed setting.",
            "यहाँ भावना परिस्थितिअनुसार चल्छ — कुनै तय सेटिङ होइन, जे भइरहेको छ त्यसैको पछि लाग्छ।"
        )
        Emotion.SOFT -> pick(
            language,
            "Emotion settles when things are soft and continuous and held by people you trust.",
            "नरम, निरन्तर र विश्वास गर्ने मान्छेले थामेको अवस्थामा भावना शान्त हुन्छ।"
        )
        Emotion.HELD -> pick(
            language,
            "Emotion gets held back and processed slowly, and is let out only once you have control again.",
            "भावना रोकिन्छ र बिस्तारै पचाइन्छ, अनि नियन्त्रण फर्किएपछि मात्र बाहिर आउँछ।"
        )
        Emotion.FAST -> pick(
            language,
            "Emotion heats fast and needs movement, a name, and somewhere to go.",
            "भावना छिटो तात्छ र त्यसलाई चाल, नाम र निस्कने बाटो चाहिन्छ।"
        )
        Emotion.RHYTHM -> pick(
            language,
            "Emotion regulates through rhythm and pacing — routine does more for you here than insight does.",
            "भावना लय र गतिले मिल्छ — यहाँ बुझाइभन्दा दिनचर्याले बढी काम गर्छ।"
        )
    }

    enum class DutyDesire { NEGOTIATED, URGENCY, ALIGNED }

    fun dutyDesire(kind: DutyDesire, language: Language): String = when (kind) {
        DutyDesire.NEGOTIATED -> pick(
            language,
            "Duty and desire negotiate constantly here, and pleasure does not stay healthy without some structure around it.",
            "यहाँ कर्तव्य र चाहनाबीच लगातार मोलमोलाइ हुन्छ, र केही संरचनाबिना रमाइलो स्वस्थ रहँदैन।"
        )
        DutyDesire.URGENCY -> pick(
            language,
            "Urgency and obligation pull against each other, so forcing the pace tends to be paid for later in fatigue or backlash.",
            "हतार र दायित्वले एकअर्कालाई तान्छन्, त्यसैले गति जबरजस्ती बढाउँदा पछि थकान वा प्रतिक्रियामा मोल तिर्नुपर्छ।"
        )
        DutyDesire.ALIGNED -> pick(
            language,
            "Duty and desire can work together, provided you are clear about what you value before you commit.",
            "कर्तव्य र चाहना सँगै जान सक्छन्, तर प्रतिबद्ध हुनुअघि आफूलाई के मूल्यवान् छ भन्नेमा प्रस्ट हुनुपर्छ।"
        )
    }

    enum class Attachment { MERGING, STEADY, SLOW, ROOM }

    fun attachment(kind: Attachment, language: Language): String = when (kind) {
        Attachment.MERGING -> pick(
            language,
            "You attach by merging: you want reassurance and continuity more than space.",
            "तपाईं मिल्दै जोडिनुहुन्छ — ठाउँभन्दा आश्वासन र निरन्तरता चाहनुहुन्छ।"
        )
        Attachment.STEADY -> pick(
            language,
            "You attach through steadiness and shared values, and through affection that shows up reliably.",
            "तपाईं स्थिरता र साझा मूल्यबाट जोडिनुहुन्छ, र भरपर्दो गरी देखिने स्नेहबाट।"
        )
        Attachment.SLOW -> pick(
            language,
            "You attach slowly and test trust with time — people have to still be there later.",
            "तपाईं बिस्तारै जोडिनुहुन्छ र विश्वासलाई समयले जाँच्नुहुन्छ — मान्छे पछि पनि त्यहीँ हुनुपर्छ।"
        )
        Attachment.ROOM -> pick(
            language,
            "You need both room to move and someone who reliably comes back.",
            "तपाईंलाई चल्ने ठाउँ पनि चाहिन्छ, र फर्केर भरपर्दो गरी आउने मान्छे पनि।"
        )
    }

    fun ambition(planet: Planet?, language: Language): String = when (planet) {
        Planet.SATURN -> pick(
            language,
            "Your ambition is long-range and sober, and willing to build through friction.",
            "तपाईंको महत्त्वाकांक्षा लामो दूरीको र गम्भीर छ, र घर्षण खपेर बनाउन तयार छ।"
        )
        Planet.VENUS -> pick(
            language,
            "Your ambition is for beauty, quality, and ease among people.",
            "तपाईंको महत्त्वाकांक्षा सौन्दर्य, गुणस्तर र मान्छेबीचको सहजताका लागि हो।"
        )
        Planet.MERCURY -> pick(
            language,
            "Your ambition is for relevance: being current, quick, and well placed.",
            "तपाईंको महत्त्वाकांक्षा सान्दर्भिकताका लागि हो — नयाँ, छिटो र ठीक ठाउँमा हुनु।"
        )
        Planet.MARS -> pick(
            language,
            "Your ambition wants a measurable obstacle to go straight through.",
            "तपाईंको महत्त्वाकांक्षालाई सिधै छिचोल्न सकिने नापिने अवरोध चाहिन्छ।"
        )
        else -> pick(
            language,
            "Your ambition only rises when the work means something to you.",
            "काम तपाईंका लागि अर्थपूर्ण भएमा मात्र महत्त्वाकांक्षा उठ्छ।"
        )
    }

    enum class Spirit { MEANING, RELEASE, REFLECTION }

    fun spirit(kind: Spirit, language: Language): String = when (kind) {
        Spirit.MEANING -> pick(
            language,
            "Your spiritual life runs through meaning: teachers, philosophy, and an ethics you can keep widening.",
            "तपाईंको आध्यात्मिक जीवन अर्थबाट चल्छ — गुरु, दर्शन, र फराकिलो बनाउँदै लैजान सकिने नैतिकता।"
        )
        Spirit.RELEASE -> pick(
            language,
            "Your spiritual life runs through letting go: detachment, clearing, and cutting back.",
            "तपाईंको आध्यात्मिक जीवन छोड्नबाट चल्छ — अनासक्ति, सफाइ, र घटाउँदै जानु।"
        )
        Spirit.REFLECTION -> pick(
            language,
            "Your spiritual life runs through reflecting on what actually happened, not doctrine.",
            "तपाईंको आध्यात्मिक जीवन साँच्चै के भयो भनेर सोच्नबाट चल्छ, सिद्धान्तबाट होइन।"
        )
    }

    // -------------------------------------------------------------------------
    // Contradictions
    // -------------------------------------------------------------------------

    enum class Tension { QUIET_ENGINE, KARMIC_PULL, LEVERAGED_GAIN, MEANING_AND_MONEY }

    fun tension(kind: Tension, language: Language): String = when (kind) {
        Tension.QUIET_ENGINE -> pick(
            language,
            "You succeed visibly, but the engine is quiet mastery and work nobody sees.",
            "सफलता बाहिर देखिन्छ, तर इन्जिन भने चुपचापको दक्षता र कसैले नदेख्ने काम हो।"
        )
        Tension.KARMIC_PULL -> pick(
            language,
            "The attraction can be strong while safety and steady bonding lag behind it.",
            "आकर्षण बलियो हुन सक्छ, तर सुरक्षा र स्थिर जोडाइ भने पछि परिरहन्छ।"
        )
        Tension.LEVERAGED_GAIN -> pick(
            language,
            "The wealth is real, but growth here tends to arrive with debt pressure or unstable expansion.",
            "सम्पत्ति वास्तविक छ, तर यहाँको वृद्धि प्रायः ऋणको दबाब वा अस्थिर विस्तारसँगै आउँछ।"
        )
        Tension.MEANING_AND_MONEY -> pick(
            language,
            "Material growth and spiritual deepening both show up, usually through phases of loss, simplification or revaluation.",
            "भौतिक वृद्धि र आध्यात्मिक गहिराइ दुवै देखिन्छन्, प्रायः हानि, सरलीकरण वा पुनर्मूल्यांकनका चरण हुँदै।"
        )
    }

    fun growthPath(kind: Tension, language: Language): String = when (kind) {
        Tension.QUIET_ENGINE -> pick(
            language,
            "Lead from earned substance; do not trade depth for optics.",
            "कमाएको सारबाट नेतृत्व गर्नुहोस्; देखावटका लागि गहिराइ नसाट्नुहोस्।"
        )
        Tension.KARMIC_PULL -> pick(
            language,
            "Do not mistake karmic intensity for long-term suitability.",
            "कार्मिक तीव्रतालाई दीर्घकालीन उपयुक्तता नठान्नुहोस्।"
        )
        Tension.LEVERAGED_GAIN -> pick(
            language,
            "Prefer durable gain over forced scale.",
            "जबरजस्ती ठूलो बनाउनुभन्दा टिक्ने लाभ रोज्नुहोस्।"
        )
        Tension.MEANING_AND_MONEY -> pick(
            language,
            "Let meaning refine ambition rather than reject it.",
            "अर्थले महत्त्वाकांक्षालाई अस्वीकार होइन, परिष्कृत गर्न दिनुहोस्।"
        )
    }

    fun mixedAreaTension(area: LifeArea, language: Language): String = pick(
        language,
        "${area.getLocalizedName(Language.ENGLISH)} shows both support and resistance right now.",
        "${area.getLocalizedName(Language.NEPALI)} मा अहिले समर्थन र प्रतिरोध दुवै देखिन्छ।"
    )

    fun mixedAreaPath(language: Language): String = pick(
        language,
        "It goes better when you use what the chart gives without pretending it is free.",
        "कुण्डलीले दिएको कुरा सित्तैँमा आएको होइन भनी बुझेर प्रयोग गर्दा यो राम्रो जान्छ।"
    )

    // -------------------------------------------------------------------------
    // Karmic debt
    // -------------------------------------------------------------------------

    fun karmicSummary(index: Int, language: Language): String = when {
        index >= 65 -> pick(
            language,
            "The same difficult signatures keep repeating here — dusthana houses, the nodes, Saturn, strained lords. That is a real backlog, and it asks for deliberate repair rather than fear.",
            "उही कठिन संकेतहरू यहाँ दोहोरिइरहन्छन् — दुःस्थान भाव, राहु-केतु, शनि, र दबाबमा परेका भावेश। यो साँच्चैको बक्यौता हो, र यसले डर होइन, सोचेर गरिने मर्मत माग्छ।"
        )
        index >= 40 -> pick(
            language,
            "There is a moderate backlog: recurring friction, delay and cleanup work that end up being part of how you grow.",
            "मध्यम बक्यौता छ — दोहोरिने घर्षण, ढिलाइ र सफाइको काम, जुन अन्ततः तपाईंको वृद्धिकै हिस्सा बन्छ।"
        )
        else -> pick(
            language,
            "The karmic pressure is present but not the main story here. The lessons are real; they are not everything.",
            "कार्मिक दबाब छ, तर यहाँको मुख्य कथा त्यो होइन। पाठहरू वास्तविक छन्; तर तिनै सबथोक होइनन्।"
        )
    }

    fun signaturePlanetInHouse(planet: Planet, house: Int, language: Language): String = pick(
        language,
        "${planet.getLocalizedName(Language.ENGLISH)} in house $house",
        "${planet.getLocalizedName(Language.NEPALI)} ${digits(house, language)} भावमा"
    )

    fun signatureStrainedLord(house: Int, lord: Planet, language: Language): String = pick(
        language,
        "The $house lord ${lord.getLocalizedName(Language.ENGLISH)} is strained",
        "${digits(house, language)} भावको स्वामी ${lord.getLocalizedName(Language.NEPALI)} दबाबमा छ"
    )

    fun signatureSaturnOnMoon(language: Language): String = pick(
        language,
        "Saturn pressures the Moon",
        "शनिले चन्द्रमालाई दबाब दिन्छ"
    )

    fun signatureRahu(house: Int, language: Language): String = pick(
        language,
        "Rahu in high-impact house $house",
        "राहु प्रभावशाली ${digits(house, language)} भावमा"
    )

    fun signatureKetu(house: Int, language: Language): String = pick(
        language,
        "Ketu in karmic release house $house",
        "केतु कर्म-मोचनको ${digits(house, language)} भावमा"
    )

    // -------------------------------------------------------------------------
    // Roadmap and restraint
    // -------------------------------------------------------------------------

    fun corePattern(toneLabel: String, integrated: String, language: Language): String = pick(
        language,
        "The core pattern is ${toneLabel.lowercase()} growth. $integrated",
        "मूल ढाँचा $toneLabel वृद्धि हो। $integrated"
    )

    fun currentTimingFallback(language: Language): String = pick(
        language,
        "How this period goes depends on whether the running dasha is opening the promise or exposing the backlog.",
        "यो अवधि कसरी जान्छ भन्ने कुरा चलिरहेको दशाले सम्भावना खोल्दै छ कि बक्यौता देखाउँदै छ भन्नेमा भर पर्छ।"
    )

    fun leanIntoStrength(name: String, language: Language): String = pick(
        language,
        "Lean into ${name.lowercase()} while the timing supports it.",
        "समयले साथ दिउन्जेल $name तिर झुक्नुहोस्।"
    )

    fun leanIntoSafety(language: Language): String = pick(
        language,
        "Lean into steadier emotional safety instead of just intensity.",
        "तीव्रता मात्र होइन, अझ स्थिर भावनात्मक सुरक्षातिर झुक्नुहोस्।"
    )

    fun buildDurableValue(name: String, language: Language): String = pick(
        language,
        "Build durable value through ${name.lowercase()}.",
        "$name मार्फत टिक्ने मूल्य निर्माण गर्नुहोस्।"
    )

    enum class DoNotForce { SPEED, RELATIONSHIP_CERTAINTY, SELF_HARDENING, ESCALATION, DEBT_EXPANSION }

    // -------------------------------------------------------------------------
    // The area readings
    // -------------------------------------------------------------------------

    /** Reads as the second half of "You meet the world through X rising: ...". */
    fun signApproach(sign: ZodiacSign, language: Language): String = when (sign) {
        ZodiacSign.ARIES -> pick(language, "you go first and ask afterwards", "तपाईं पहिले गर्नुहुन्छ, सोध्ने काम पछि")
        ZodiacSign.TAURUS -> pick(language, "you hold still until the ground is solid", "जमिन बलियो नभएसम्म तपाईं हल्लिनुहुन्न")
        ZodiacSign.GEMINI -> pick(language, "you talk it through and keep your options open", "तपाईं कुरा गरेर मिलाउनुहुन्छ र बाटो खुला राख्नुहुन्छ")
        ZodiacSign.CANCER -> pick(language, "you protect what matters and you forget nothing", "तपाईं महत्त्वपूर्ण कुरा जोगाउनुहुन्छ र केही बिर्सनुहुन्न")
        ZodiacSign.LEO -> pick(language, "you put your name on it", "तपाईं त्यसमा आफ्नै नाम राख्नुहुन्छ")
        ZodiacSign.VIRGO -> pick(language, "you fix what is nearly right", "झन्डै ठीक भएको कुरालाई तपाईं मिलाउनुहुन्छ")
        ZodiacSign.LIBRA -> pick(language, "you weigh both sides before committing to either", "कुनै एक छान्नुअघि तपाईं दुवै पक्ष जोख्नुहुन्छ")
        ZodiacSign.SCORPIO -> pick(language, "you test whether it is actually true", "साँच्चै सत्य हो कि होइन भनेर तपाईं जाँच्नुहुन्छ")
        ZodiacSign.SAGITTARIUS -> pick(language, "you need it to mean something, then you move toward it", "तपाईंलाई अर्थ चाहिन्छ, अनि मात्र तपाईं त्यता बढ्नुहुन्छ")
        ZodiacSign.CAPRICORN -> pick(language, "you build slowly and expect to earn it", "तपाईं बिस्तारै बनाउनुहुन्छ र कमाएरै पाउने अपेक्षा गर्नुहुन्छ")
        ZodiacSign.AQUARIUS -> pick(language, "you stand slightly outside and see the whole system", "तपाईं अलि बाहिर उभिएर सिङ्गो प्रणाली देख्नुहुन्छ")
        ZodiacSign.PISCES -> pick(language, "you absorb everything and sort it later", "तपाईं सबै सोस्नुहुन्छ र छुट्याउने काम पछि गर्नुहुन्छ")
    }

    fun educationMode(mercurySign: ZodiacSign?, language: Language): String = when (mercurySign) {
        ZodiacSign.GEMINI, ZodiacSign.VIRGO -> pick(
            language,
            "analysis, writing, discussion, and iterative refinement",
            "विश्लेषण, लेखन, छलफल र पटक-पटक सुधार"
        )
        ZodiacSign.SAGITTARIUS, ZodiacSign.PISCES -> pick(
            language,
            "synthesis, philosophy, and pattern integration",
            "जोडेर हेर्ने बानी, दर्शन र ढाँचा मिलाउने काम"
        )
        ZodiacSign.TAURUS, ZodiacSign.CAPRICORN -> pick(
            language,
            "steady structure, repetition, and practical application",
            "स्थिर संरचना, दोहोऱ्याइ र व्यावहारिक प्रयोग"
        )
        else -> pick(
            language,
            "active engagement, testing, and real-world feedback",
            "सक्रिय सहभागिता, जाँच र वास्तविक अनुभवको प्रतिक्रिया"
        )
    }

    fun subjects(language: Language, group: SubjectGroup): List<String> = when (group) {
        SubjectGroup.ANALYTIC -> pick(language, "analytics|language|technology|systems", "विश्लेषण|भाषा|प्रविधि|प्रणाली")
        SubjectGroup.PHILOSOPHIC -> pick(language, "philosophy|law|teaching|ethics", "दर्शन|कानुन|शिक्षण|नीतिशास्त्र")
        SubjectGroup.AESTHETIC -> pick(language, "design|arts|aesthetics|relationship studies", "डिजाइन|कला|सौन्दर्यशास्त्र|सम्बन्ध अध्ययन")
        SubjectGroup.GENERAL -> pick(language, "general studies|practical knowledge|communication", "सामान्य अध्ययन|व्यावहारिक ज्ञान|सञ्चार")
    }.split("|")

    enum class SubjectGroup { ANALYTIC, PHILOSOPHIC, AESTHETIC, GENERAL }

    fun practices(planet: Planet?, language: Language): List<String> = when (planet) {
        Planet.SATURN -> pick(language, "discipline-based meditation|service|silence and repetition", "अनुशासनमा आधारित ध्यान|सेवा|मौन र दोहोऱ्याइ")
        Planet.VENUS -> pick(language, "devotional art|beauty in ritual|heart-centered mantra", "भक्तिमय कला|अनुष्ठानमा सौन्दर्य|हृदयकेन्द्रित मन्त्र")
        Planet.MERCURY -> pick(language, "scriptural study|journaling|pattern contemplation", "शास्त्र अध्ययन|दैनिकी लेखन|ढाँचामाथिको मनन")
        Planet.JUPITER -> pick(language, "teacher-guided study|prayer|ethics in action", "गुरुको निर्देशनमा अध्ययन|प्रार्थना|व्यवहारमा नैतिकता")
        Planet.MARS -> pick(language, "tapas with restraint|breath discipline|courage training", "संयमसहितको तपस्या|श्वास अनुशासन|साहसको अभ्यास")
        else -> pick(language, "quiet reflection|mantra|simplification", "शान्त मनन|मन्त्र|सरलीकरण")
    }.split("|")

    fun karmicCleanupPractice(language: Language): String =
        pick(language, "withdrawal and karmic cleanup", "पछि हट्ने अभ्यास र कर्मको सफाइ")

    enum class HealthFlag { SATURN_SIXTH, MARS_SIXTH, NODE_EIGHTH }

    fun healthFlag(flag: HealthFlag, language: Language): String = when (flag) {
        HealthFlag.SATURN_SIXTH -> pick(
            language,
            "chronic fatigue, delay in recovery, or structural issues",
            "लामो थकान, निको हुन ढिलाइ, वा हाडजोर्नीका समस्या"
        )
        HealthFlag.MARS_SIXTH -> pick(
            language,
            "inflammation, heat, sharp episodes, or overexertion",
            "सुन्निने, तातो, अचानकका तीव्र समस्या, वा अति परिश्रम"
        )
        HealthFlag.NODE_EIGHTH -> pick(
            language,
            "unusual or hard-to-classify stress patterns",
            "असामान्य वा छुट्याउन गाह्रो हुने तनावका ढाँचा"
        )
    }

    fun healthForSign(sign: ZodiacSign, language: Language): String = when (sign) {
        ZodiacSign.ARIES -> pick(language, "head, heat, and impulsive overstrain", "टाउको, तातो, र हतारमा गरिने अति जोड")
        ZodiacSign.TAURUS -> pick(language, "throat, sugar balance, and comfort inertia", "घाँटी, चिनीको सन्तुलन, र सुविधाले ल्याउने अल्छी")
        ZodiacSign.GEMINI -> pick(language, "respiration, nerves, and scattered routine", "श्वासप्रश्वास, स्नायु, र छरपस्ट दिनचर्या")
        ZodiacSign.CANCER -> pick(language, "stomach, mood-linked digestion, and retention", "पेट, मनसँग जोडिएको पाचन, र पानी जम्ने समस्या")
        ZodiacSign.LEO -> pick(language, "heart, spine, and pride-driven overpush", "मुटु, ढाड, र अहंकारले गराउने अति जोड")
        ZodiacSign.VIRGO -> pick(language, "gut, anxiety loops, and overprocessing", "आन्द्रा, चिन्ताको चक्र, र अति सोचाइ")
        ZodiacSign.LIBRA -> pick(language, "kidneys, skin, and decision-stress", "मृगौला, छाला, र निर्णयको तनाव")
        ZodiacSign.SCORPIO -> pick(language, "reproductive intensity, detox, and hidden strain", "प्रजनन प्रणालीको तीव्रता, शुद्धीकरण, र लुकेको तनाव")
        ZodiacSign.SAGITTARIUS -> pick(language, "liver, hips, and excess swinging", "कलेजो, पिँडौला, र अतिको उतारचढाव")
        ZodiacSign.CAPRICORN -> pick(language, "bones, joints, and depletion from duty", "हाड, जोर्नी, र कर्तव्यले ल्याउने क्षय")
        ZodiacSign.AQUARIUS -> pick(language, "circulation, nerves, and detachment from body needs", "रक्तसञ्चार, स्नायु, र शरीरको आवश्यकताप्रति बेवास्ता")
        ZodiacSign.PISCES -> pick(language, "immunity, fluid balance, and escape habits", "रोग प्रतिरोध, तरल सन्तुलन, र भाग्ने बानी")
    }

    fun spouseNature(
        seventhSign: ZodiacSign,
        seventhLordHouse: Int,
        venusSign: ZodiacSign?,
        language: Language
    ): String {
        val style = when (seventhSign) {
            ZodiacSign.ARIES, ZodiacSign.LEO, ZodiacSign.SAGITTARIUS ->
                pick(language, "direct, expressive and driven by an ideal", "सिधा, खुलेर बोल्ने र आदर्शले डोरिएको")
            ZodiacSign.TAURUS, ZodiacSign.VIRGO, ZodiacSign.CAPRICORN ->
                pick(language, "grounded, practical and reliable", "जमिनमा टेकेको, व्यावहारिक र भरपर्दो")
            ZodiacSign.GEMINI, ZodiacSign.LIBRA, ZodiacSign.AQUARIUS ->
                pick(language, "talkative, sociable and mentally engaging", "बोल्न रुचाउने, मिलनसार र दिमागी रूपमा रमाइलो")
            ZodiacSign.CANCER, ZodiacSign.SCORPIO, ZodiacSign.PISCES ->
                pick(language, "perceptive, private and comfortable with intensity", "सूक्ष्म देख्ने, आफ्नै कुरा नखोल्ने र तीव्रतासँग सहज")
        }
        val modifier = when (seventhLordHouse) {
            1, 7, 10 -> pick(language, "with a presence people notice", "मान्छेले चाल पाउने उपस्थितिसहित")
            4, 5, 9 -> pick(language, "and supportive in a quiet, values-led way", "र मूल्यमा अडेको चुपचाप साथ दिने खालको")
            6, 8, 12 -> pick(language, "but carrying private burdens or an unfinished history", "तर आफ्नै लुकेका बोझ वा अधुरो विगत बोकेको")
            else -> pick(language, "and adaptable about how life goes", "र जीवन जसरी चले पनि मिल्न सक्ने")
        }
        val venus = venusSign?.let {
            pick(
                language,
                "Venus in ${it.getLocalizedName(Language.ENGLISH)} colours that further.",
                "${it.getLocalizedName(Language.NEPALI)} को शुक्रले त्यसमा थप रङ भर्छ।"
            )
        } ?: ""
        return pick(
            language,
            "Your partner is likely to be $style, $modifier. $venus",
            "तपाईंको जीवनसाथी प्रायः $style, $modifier हुने सम्भावना छ। $venus"
        ).trim()
    }

    fun nakshatraInfluence(
        nakshatra: Nakshatra?,
        pada: Int,
        toneLabel: String,
        language: Language
    ): String {
        if (nakshatra == null) {
            return pick(
                language,
                "The emotional reading here is drawn from the wider chart, because the Moon data is incomplete.",
                "चन्द्रमाको विवरण अपुरो भएकाले यहाँको भावनात्मक पढाइ सिङ्गो कुण्डलीबाट निकालिएको हो।"
            )
        }
        return pick(
            language,
            "Moon in ${nakshatra.getLocalizedName(Language.ENGLISH)} pada $pada gives perception a ${toneLabel.lowercase()} cast: you notice the repetition first, react through it, and build the meaning afterwards.",
            "${nakshatra.getLocalizedName(Language.NEPALI)} नक्षत्रको ${digits(pada, language)} पादमा रहेको चन्द्रमाले तपाईंको बुझाइलाई $toneLabel रङ दिन्छ — तपाईं पहिले दोहोरिएको कुरा देख्नुहुन्छ, त्यसैबाट प्रतिक्रिया दिनुहुन्छ, र अर्थ पछि बनाउनुहुन्छ।"
        )
    }

    fun doNotForce(kind: DoNotForce, language: Language): String = when (kind) {
        DoNotForce.SPEED -> pick(
            language,
            "Do not force speed simply because pressure is high; Saturn, Mars and Rahu periods can charge outcomes with hidden cost.",
            "दबाब उच्च छ भन्दैमा गति जबरजस्ती नबढाउनुहोस्; शनि, मंगल र राहुका अवधिले नतिजामा लुकेको मोल जोडिदिन सक्छन्।"
        )
        DoNotForce.RELATIONSHIP_CERTAINTY -> pick(
            language,
            "Do not force relationship certainty before emotional safety and conflict regulation catch up.",
            "भावनात्मक सुरक्षा र झगडा सम्हाल्ने क्षमता नपुगुन्जेल सम्बन्धको निश्चितता जबरजस्ती नखोज्नुहोस्।"
        )
        DoNotForce.SELF_HARDENING -> pick(
            language,
            "Do not confuse discipline with self-hardening or lifeless persistence.",
            "अनुशासनलाई आफूलाई कडा बनाउने वा निर्जीव अडानसँग नमिसाउनुहोस्।"
        )
        DoNotForce.ESCALATION -> pick(
            language,
            "Do not escalate conflict, speculation, or career gambles just because momentum exists.",
            "गति छ भन्दैमा झगडा, सट्टेबाजी वा करियरको जुवा नबढाउनुहोस्।"
        )
        DoNotForce.DEBT_EXPANSION -> pick(
            language,
            "Do not force large debt-backed expansion while the chart is still asking for liquidity and cleanup.",
            "कुण्डलीले अझै नगद प्रवाह र सफाइ मागिरहेको बेला ऋणमा अडेको ठूलो विस्तार जबरजस्ती नगर्नुहोस्।"
        )
    }
}
