package com.jyotish.sakha.core.common

/**
 * Yoga descriptions — the one line a reader sees before they expand anything.
 *
 * The evaluators write their English description at the point where they know
 * the chart, so English reads those. Nepali had no equivalent and fell through
 * to the English literal, which meant a Nepali reader opened the yoga screen
 * and found half of it in a language they had not chosen. This table is the
 * Nepali side of that field, and the English side is kept as the fallback for
 * the yogas whose evaluator leaves the description blank.
 *
 * Register matches the rest of the app: what the pattern means first, the
 * mechanism only where the mechanism IS the meaning, and no term a reader
 * would have to look up to finish the sentence.
 */
enum class StringKeyYogaDesc(override val en: String, override val ne: String) : StringKeyInterface {
    DESC_RUCHAKA(
        "Mars at full strength in an angular house: a life built on nerve.",
        "मंगल पूर्ण बलसहित केन्द्र भावमा — साहसमा उभिएको जीवन।"
    ),
    DESC_BHADRA(
        "Mercury at full strength in an angular house: the mind is the main asset.",
        "बुध पूर्ण बलसहित केन्द्र भावमा — बुद्धि नै मुख्य सम्पत्ति।"
    ),
    DESC_HAMSA(
        "Jupiter at full strength in an angular house: judgement carries the life.",
        "बृहस्पति पूर्ण बलसहित केन्द्र भावमा — विवेकले चलाउने जीवन।"
    ),
    DESC_MALAVYA(
        "Venus at full strength in an angular house: comfort and taste are structural.",
        "शुक्र पूर्ण बलसहित केन्द्र भावमा — सुख र रुचि जीवनको संरचना।"
    ),
    DESC_SASA(
        "Saturn at full strength in an angular house: authority earned by lasting.",
        "शनि पूर्ण बलसहित केन्द्र भावमा — टिकेर कमाइएको अधिकार।"
    ),
    DESC_GAJA_KESARI(
        "Jupiter angular from the Moon: steadiness under pressure.",
        "चन्द्रमाबाट केन्द्रमा बृहस्पति — दबाबमा अडिने क्षमता।"
    ),
    DESC_SUNAFA(
        "A planet in the second from the Moon: wealth built by your own hand.",
        "चन्द्रमाबाट दोस्रोमा ग्रह — आफ्नै हातले बनाएको सम्पत्ति।"
    ),
    DESC_ANAFA(
        "A planet in the twelfth from the Moon: quiet self-sufficiency.",
        "चन्द्रमाबाट बाह्रौंमा ग्रह — शान्त आत्मनिर्भरता।"
    ),
    DESC_DURUDHARA(
        "Planets on both sides of the Moon: support arrives from either direction.",
        "चन्द्रमाको दुईतिर ग्रह — दुवैतिरबाट सहारा।"
    ),
    DESC_ADHI(
        "Benefics in the sixth, seventh and eighth from the Moon: a protected rise.",
        "चन्द्रमाबाट छैटौं, सातौं र आठौंमा शुभग्रह — सुरक्षित उन्नति।"
    ),
    DESC_BUDHA_ADITYA(
        "Sun and Mercury in one house: confidence joined to intelligence.",
        "सूर्य र बुध एकै भावमा — आत्मविश्वाससँग जोडिएको बुद्धि।"
    ),
    DESC_SARASWATI(
        "Mercury, Jupiter and Venus well placed together: learning as a vocation.",
        "बुध, बृहस्पति र शुक्र राम्रो स्थानमा — विद्या आफैँमा पेशा।"
    ),
    DESC_PARVATA(
        "Benefics holding the angles: a standing that does not shift.",
        "केन्द्र भाव सम्हालेका शुभग्रह — नहल्लिने हैसियत।"
    ),
    DESC_LAKSHMI(
        "The ninth lord strong with a strong ascendant lord: fortune with taste.",
        "बलियो नवमेश र बलियो लग्नेश — रुचिसहितको भाग्य।"
    ),
    DESC_MAHA_RAJA(
        "Several angular and trine lords strong at once: an unusually large life.",
        "केन्द्र र त्रिकोणका धेरै स्वामी एकसाथ बलियो — असामान्य ठूलो जीवन।"
    ),
    DESC_KENDRA_TRIKONA(
        "An angular lord joined to a trine lord: capability meeting fortune.",
        "केन्द्रेश र त्रिकोणेशको मेल — सामर्थ्य र भाग्यको भेट।"
    ),
    DESC_PARIVARTANA(
        "Two house lords exchanging signs: each area feeds the other.",
        "दुई भावका स्वामीको राशि साटासाट — एउटाले अर्कोलाई पाल्छ।"
    ),
    DESC_VIPARITA(
        "The difficult house lords tangled among themselves: gain out of trouble.",
        "दुःस्थानका स्वामी आपसमै जोडिएका — सङ्कटभित्रै लाभ।"
    ),
    DESC_NEECHA_BHANGA(
        "A debilitated planet whose weakness is cancelled: a rise from low ground.",
        "नीच ग्रहको नीचत्व रद्द — तलबाट सुरु भएको उठान।"
    ),
    DESC_KEMADRUMA(
        "The Moon left without any planet beside it: early support is missing.",
        "चन्द्रमाको छेउमा कुनै ग्रह नभएको — सुरुमा सहारा नहुने अवस्था।"
    ),
    DESC_DARIDRA(
        "The house of income tied to the houses of loss: gains leak away.",
        "आयको भाव हानिका भावसँग जोडिएको — कमाइ चुहिने अवस्था।"
    ),
    DESC_SHAKATA(
        "The Moon and Jupiter badly placed from each other: fortune arrives in cycles.",
        "चन्द्रमा र बृहस्पति एकआपसमा प्रतिकूल — चक्रमा आउने भाग्य।"
    ),
    DESC_GURU_CHANDAL(
        "Jupiter with a node: belief gets tested rather than inherited.",
        "बृहस्पतिसँग राहु वा केतु — विश्वास सरासर पाइँदैन, जाँचिन्छ।"
    ),
    DESC_VESI(
        "A planet in the second from the Sun: earning through steady work.",
        "सूर्यबाट दोस्रोमा ग्रह — नियमित मेहनतबाट कमाइ।"
    ),
    DESC_VOSI(
        "A planet in the twelfth from the Sun: standing gained through others.",
        "सूर्यबाट बाह्रौंमा ग्रह — अरूको माध्यमबाट बन्ने हैसियत।"
    ),
    DESC_UBHAYACHARI(
        "Planets on both sides of the Sun: influence from every side.",
        "सूर्यको दुईतिर ग्रह — चारैतिरबाट प्रभाव।"
    ),
    DESC_LABHA(
        "The eleventh house working properly: more than one line of income.",
        "एकादश भाव राम्ररी काम गर्दा — एकभन्दा बढी आयको बाटो।"
    ),
    DESC_KUBERA(
        "The wealth houses linked together: money both arrives and stays.",
        "धनका भाव एकआपसमा जोडिएका — पैसा आउँछ पनि, टिक्छ पनि।"
    ),
    DESC_CHANDRA_MANGALA(
        "Moon with Mars: the appetite for earning.",
        "चन्द्रमासँग मंगल — कमाउने भोक।"
    ),
    DESC_DASA_MULA(
        "Obstruction sitting at the root of undertakings.",
        "सुरु गरेको कामको जरैमा बसेको अवरोध।"
    ),
    DESC_KAHALA(
        "Strength that shows itself in resistance.",
        "प्रतिरोधमा मात्र देखिने बल।"
    ),
    DESC_YAVA(
        "Malefics at the first and seventh, benefics at the fourth and tenth: narrow at both ends of life, full in the middle.",
        "पहिलो र सातौंमा पाप, चौथो र दशौंमा शुभ — जीवनका दुई छेउ साँघुरो, बीच भरिलो।"
    ),
    DESC_SHRINGATAKA(
        "Planets confined to the trines: the life moves in stages.",
        "त्रिकोण भावमा मात्र ग्रह — जीवन चरणमा चल्छ।"
    ),
    DESC_GADA(
        "Planets massed in two adjoining angles: work never stops.",
        "जोडिएका दुई केन्द्रमा ग्रह — काम कहिल्यै रोकिँदैन।"
    ),
    DESC_RAJJU(
        "Every planet in a movable sign: nothing stays put.",
        "सबै ग्रह चर राशिमा — कुनै पनि कुरा एकै ठाउँ बस्दैन।"
    ),
    DESC_MUSALA(
        "Every planet in a fixed sign: whatever is built, holds.",
        "सबै ग्रह स्थिर राशिमा — जे बनाइन्छ, टिक्छ।"
    ),
    DESC_NALA(
        "Every planet in a dual sign: many shapes, one person.",
        "सबै ग्रह द्विस्वभाव राशिमा — रूप धेरै, मान्छे एक।"
    ),
    DESC_KEDARA(
        "All planets inside four houses: growth from the ground up.",
        "सबै ग्रह चार भावभित्र — जमिनबाटै बढ्ने प्रगति।"
    ),
    DESC_SHOOLA(
        "All planets inside three houses: a sharp point, narrowly aimed.",
        "सबै ग्रह तीन भावभित्र — तीखो टुप्पो, साँघुरो निशाना।"
    ),
    DESC_YUGA(
        "All planets inside two houses: a life lived off the common road.",
        "सबै ग्रह दुई भावभित्र — सामान्य बाटोबाहिरको जीवन।"
    ),
    DESC_GOLA(
        "All seven planets in one house: everything concentrated, little spread.",
        "सातै ग्रह एकै भावमा — सबै एकै ठाउँ केन्द्रित, फैलावट कम।"
    ),
    DESC_VEENA(
        "Planets spread across seven houses: many notes, one instrument.",
        "सात भावमा फैलिएका ग्रह — धेरै सुर, एउटै वाद्य।"
    ),
    DESC_SURYA_GRAHAN(
        "The Sun eclipsed by a node: confidence and the father both under strain.",
        "राहु वा केतुले ग्रसित सूर्य — आत्मविश्वास र बुबा दुवैमा चाप।"
    ),
    DESC_SURYA_KETU_GRAHAN(
        "The Sun with Ketu: the self loosened from its usual anchors.",
        "सूर्यसँग केतु — आफ्नै आधारबाट उखेलिएको आत्मबोध।"
    ),
    DESC_CHANDRA_GRAHAN(
        "The Moon eclipsed by a node: the mind runs without rest.",
        "राहु वा केतुले ग्रसित चन्द्रमा — विश्राम नपाउने मन।"
    ),
    DESC_CHANDRA_KETU(
        "The Moon with Ketu: feeling turned inward.",
        "चन्द्रमासँग केतु — भित्रतिर फर्केको भावना।"
    ),
    DESC_ANGARAK(
        "Mars with a node: force with no brake on it.",
        "मंगलसँग राहु वा केतु — ब्रेक नभएको जोर।"
    ),
    DESC_SHRAPIT(
        "Saturn with Rahu: an old account still being paid.",
        "शनिसँग राहु — अझै तिरिँदै रहेको पुरानो हिसाब।"
    ),
    DESC_KALA_SARPA(
        "Every planet between the nodes: the life follows its own script.",
        "राहु–केतुको बीचमा सबै ग्रह — आफ्नै लिपिमा चल्ने जीवन।"
    ),
    DESC_PAPAKARTARI(
        "Malefics closing in from both sides: the room to move is narrow.",
        "दुईतिरबाट पापग्रहले घेरेको — चल्ने ठाउँ साँघुरो।"
    ),
    DESC_SHUBHAKARTARI(
        "Benefics standing on both sides: shelter that holds.",
        "दुईतिर शुभग्रहको पहरा — टिक्ने ओत।"
    ),
    DESC_SANYASA(
        "Several planets gathered in one house: attention withdraws from the world.",
        "एकै भावमा जम्मा भएका ग्रह — संसारबाट फर्कने ध्यान।"
    ),
    DESC_CHAMARA(
        "Speech and learning given full backing.",
        "बोली र विद्यालाई पूरो साथ।"
    ),
    DESC_DHARMA_KARMADHIPATI(
        "The lords of fortune and work joined: the job is the fortune.",
        "भाग्येश र कर्मेशको मेल — काम आफैँ भाग्य।"
    ),
    DESC_MAHA_BHAGYA(
        "Birth at a rare hour: circumstance already favourable.",
        "विरलै जुर्ने घडीमा जन्म — परिस्थिति पहिलेदेखि अनुकूल।"
    ),
    DESC_PUSHAKALA(
        "The ascendant lord and the Moon's lord well linked: voice and standing together.",
        "लग्नेश र चन्द्रराशीशको राम्रो मेल — बोली र हैसियत सँगै।"
    ),
    DESC_AKHANDA_SAMRAJYA(
        "Authority with no break in it.",
        "बीचमा नटुट्ने अधिकार।"
    ),
    DESC_VASUMATHI(
        "The houses of increase occupied: savings that keep growing.",
        "उपचय भाव भरिएका — बढ्दै जाने सञ्चय।"
    ),
    DESC_MAHALAXMI(
        "Wealth arriving with religion intact.",
        "धर्म नबिगारी आउने धन।"
    ),
    DESC_PARIJATA(
        "A slow tree: the fruit comes late and then stays.",
        "ढिलो फल्ने रूख — फल पछि आउँछ, त्यसपछि रहन्छ।"
    ),
    DESC_KUSUMA(
        "Fixed sign with benefic support: comfort available from the start.",
        "स्थिर राशि र शुभ साथ — सुरुदेखि उपलब्ध सुविधा।"
    ),
    DESC_INDU_LAGNA(
        "Wealth read from the lunar point: the earning follows one route.",
        "चन्द्रकिरणबाट पढिने धन — कमाइको एक निश्चित बाटो।"
    ),
    DESC_SAKATA(
        "Fortune on a wheel: up, down, up again.",
        "पाङ्ग्रामा चढेको भाग्य — माथि, तल, फेरि माथि।"
    ),
    DESC_KEMADRUMA_BHANGA(
        "The isolation pattern cancelled: the support was there after all.",
        "एक्लोपनको बनोट रद्द — सहारा थियो, देखिएको थिएन।"
    ),
    DESC_SANKHYA_VALLAKI(
        "Planets across seven houses: the temperament of a musician.",
        "सात भावमा ग्रह — सङ्गीतकारको स्वभाव।"
    ),
    DESC_SANKHYA_DAMINI(
        "Planets across six houses: giving comes before keeping.",
        "छ भावमा ग्रह — राख्नुभन्दा दिनु पहिले।"
    ),
    DESC_SANKHYA_PASA(
        "Planets across five houses: life lived among people.",
        "पाँच भावमा ग्रह — मानिसबीच बित्ने जीवन।"
    ),
    DESC_SANKHYA_KEDARA(
        "Planets across four houses: steady, ground-level growth.",
        "चार भावमा ग्रह — स्थिर, जमिनी प्रगति।"
    ),
    DESC_SANKHYA_SHOOLA(
        "Planets across three houses: force with a narrow aim.",
        "तीन भावमा ग्रह — साँघुरो निशाना भएको जोर।"
    ),
    DESC_SANKHYA_YUGA(
        "Planets across two houses: a road of your own.",
        "दुई भावमा ग्रह — आफ्नै बाटो।"
    ),
    DESC_SANKHYA_GOLA(
        "All planets in one house: a hard start, a single direction.",
        "सबै ग्रह एकै भावमा — कठिन सुरुवात, एउटै दिशा।"
    ),
    DESC_BHERI(
        "Venus, the ascendant lord and the ninth lord in accord: a settled life.",
        "शुक्र, लग्नेश र नवमेशको मेल — बसेको जीवन।"
    ),
    DESC_SREENATHA(
        "The seventh lord exalted with the ninth lord: standing arrives through others.",
        "उच्चको सप्तमेशसँग नवमेश — अरूको माध्यमबाट आउने हैसियत।"
    ),
    DESC_KHADGA(
        "The second and ninth lords exchanged: skill converts into wealth.",
        "द्वितीयेश र नवमेशको साटासाट — सीप धनमा बदलिन्छ।"
    ),
    DESC_KALANIDHI(
        "Jupiter with Venus or Mercury in the wealth houses: art that pays.",
        "धनभावमा बृहस्पतिसँग शुक्र वा बुध — कमाइ दिने कला।"
    ),
    DESC_SIMHASANA(
        "The seat of authority, formally held.",
        "औपचारिक रूपमै हातमा आएको अधिकारको आसन।"
    ),
    DESC_CHATUSSAGARA(
        "All four angles occupied: reach in every direction.",
        "चारै केन्द्र भरिएका — चारै दिशा पहुँच।"
    ),
    DESC_DIGBALA_RAJA(
        "Planets in their strongest directions: weight in whatever you do.",
        "ग्रह आफ्नै दिशाबलमा — जे गर्दा पनि आउने वजन।"
    ),
    DESC_MAHALAKSHMI(
        "The wealth houses under benefic rule: prosperity with ease.",
        "शुभ शासनमा धनभाव — सहजतासँग आउने समृद्धि।"
    ),
    DESC_DHANA_KARAKA(
        "The natural wealth-giver doing its job: income you can count on.",
        "धनको कारक आफ्नो काममा — भरपर्दो आय।"
    ),
    DESC_BUSINESS(
        "The chart set up for trade rather than salary.",
        "तलबभन्दा व्यापार सुहाउने कुण्डली।"
    ),
    DESC_PROPERTY(
        "The fourth house strong: security held in land.",
        "बलियो चतुर्थ भाव — जमिनमा अडेको सुरक्षा।"
    ),
    DESC_INHERITANCE(
        "The eighth house yielding: wealth from what others leave.",
        "फल दिने अष्टम भाव — अरूले छोडेको सम्पत्ति।"
    ),
    DESC_BALARISHTA(
        "The early years need looking after.",
        "सुरुका वर्षमा रेखदेख चाहिने अवस्था।"
    ),
    DESC_ROGAISHTA(
        "The health houses under strain: the body needs a routine.",
        "स्वास्थ्यका भावमा चाप — शरीरलाई दिनचर्या चाहिन्छ।"
    ),
    DESC_BANDHANA(
        "Freedom of movement restricted by circumstance.",
        "परिस्थितिले बाँधेको स्वतन्त्रता।"
    ),
    DESC_DURYOGA(
        "Effort and result do not line up.",
        "प्रयास र प्रतिफल नमिल्ने अवस्था।"
    ),
    DESC_COMBUSTION(
        "A planet too close to the Sun to speak for itself.",
        "सूर्यको अति नजिक परेर आफ्नो कुरा भन्न नसक्ने ग्रह।"
    ),
    DESC_SANNYASA(
        "Four or more planets together: the world loses its grip.",
        "चार वा बढी ग्रह एकै ठाउँ — संसारको पकड खुकुलो।"
    ),
    DESC_MOKSHA_TRIKONA(
        "The fourth, eighth and twelfth linked: the inward triangle.",
        "चतुर्थ, अष्टम र द्वादशको जोड — भित्री त्रिकोण।"
    ),
    DESC_MOKSHA(
        "The twelfth house working for you rather than against.",
        "विपक्षमा नभई पक्षमा काम गर्ने द्वादश भाव।"
    ),
    DESC_PRAVRAJYA(
        "A pull towards the plain life.",
        "सादा जीवनतर्फको खिचाव।"
    ),
    DESC_KETU_MOKSHA(
        "Ketu placed to loosen attachment.",
        "आसक्ति खुकुलो पार्ने ठाउँमा केतु।"
    ),
    DESC_LAGNESH_STRENGTH(
        "The ascendant lord in good shape: the body and the will hold up.",
        "राम्रो अवस्थामा लग्नेश — शरीर र इच्छाशक्ति दुवै टिक्छन्।"
    ),
    DESC_LAGNA_ADHI(
        "Benefics in the sixth, seventh and eighth from the ascendant: cover when it is needed.",
        "लग्नबाट छैटौं, सातौं र आठौंमा शुभग्रह — चाहिएको बेला ओत।"
    ),
    DESC_SUBHAKARTARI_LAGNA(
        "Benefics on both sides of the ascendant: a protected start.",
        "लग्नको दुईतिर शुभग्रह — सुरक्षित सुरुवात।"
    ),
    DESC_PAPAKARTARI_LAGNA(
        "Malefics on both sides of the ascendant: the opening is narrow.",
        "लग्नको दुईतिर पापग्रह — साँघुरो सुरुवात।"
    ),
    DESC_VARGOTTAMA_LAGNA(
        "The ascendant in the same sign in the divisional chart: doubled strength.",
        "अंश कुण्डलीमा पनि उही राशिको लग्न — दोब्बर बल।"
    ),
    DESC_MAHA_PARIVARTTANA(
        "Two benefic house lords exchanged: both areas strengthened.",
        "दुई शुभ भावका स्वामीको साटासाट — दुवै क्षेत्र बलियो।"
    ),
    DESC_KHALA_PARIVARTTANA(
        "An exchange involving the third lord: results come only with effort.",
        "तृतीयेश संलग्न साटासाट — प्रयास गरे मात्र आउने फल।"
    ),
    DESC_DAINYA_PARIVARTTANA(
        "An exchange involving the difficult houses: hard, and transformative.",
        "दुःस्थान संलग्न साटासाट — कठिन, तर बदल्ने।"
    ),
    DESC_PUSHYA_NAKSHATRA(
        "Born under the star of nourishment.",
        "पोषणको नक्षत्रमा जन्म।"
    ),
    DESC_GANDANTA(
        "Born at a joint between signs: a knot to be untied.",
        "राशिको सन्धिमा जन्म — फुकाउनुपर्ने गाँठो।"
    ),
    DESC_NAKSHATRA_DEVA(
        "A star of the divine temperament.",
        "देव स्वभावको नक्षत्र।"
    ),
    DESC_NAKSHATRA_MANUSHYA(
        "A star of the human temperament.",
        "मनुष्य स्वभावको नक्षत्र।"
    ),
    DESC_NAKSHATRA_RAKSHASA(
        "A star of the fierce temperament.",
        "उग्र स्वभावको नक्षत्र।"
    ),
    DESC_KAMALA(
        "Planets in all four angles: the lotus, open on every side.",
        "चारै केन्द्रमा ग्रह — चारैतिर फुलेको कमल।"
    ),
    DESC_VAPI(
        "Every planet outside the angles: a well that fills slowly.",
        "केन्द्रबाहिरका भावमा सबै ग्रह — बिस्तारै भरिने कुवा।"
    ),
    DESC_YUPA(
        "All planets in the first four houses: the sacrificial post.",
        "पहिलादेखि चौथो भावसम्म सबै ग्रह — यज्ञको खम्बा।"
    ),
    DESC_SHARA(
        "All planets from the fourth to the seventh: the arrow.",
        "चौथोदेखि सातौं भावसम्म सबै ग्रह — काँड।"
    ),
    DESC_SHAKTI(
        "All planets from the seventh to the tenth: the spear.",
        "सातौंदेखि दशौं भावसम्म सबै ग्रह — भाला।"
    ),
    DESC_DANDA(
        "All planets from the tenth back to the first: the staff of office.",
        "दशौंदेखि पहिलो भावसम्म सबै ग्रह — अधिकारको लौरो।"
    ),
    DESC_NAUKA(
        "All planets in seven houses from the ascendant: the boat.",
        "लग्नदेखि लगातार सात भावमा सबै ग्रह — नौका।"
    ),
    DESC_KUTA(
        "All planets in the last seven houses: the peak.",
        "अन्तिम सात भावमा सबै ग्रह — शिखर।"
    ),
    DESC_VAJRA(
        "Benefics at the first and seventh, malefics at the fourth and tenth: strong start and finish.",
        "पहिलो र सातौंमा शुभ, चौथो र दशौंमा पाप — सुरु र अन्त बलियो, बीच सङ्घर्षमय।"
    ),
}
