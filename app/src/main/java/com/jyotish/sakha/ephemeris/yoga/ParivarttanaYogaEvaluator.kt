package com.jyotish.sakha.ephemeris.yoga

import com.jyotish.sakha.core.model.Planet
import com.jyotish.sakha.core.model.PlanetPosition
import com.jyotish.sakha.core.model.VedicChart
import com.jyotish.sakha.core.model.ZodiacSign

/**
 * Parivarttana (Exchange) Yoga Evaluator - House Lord Mutual Exchanges
 *
 * This evaluator handles all possible Parivarttana (mutual exchange) yogas.
 * When two planets exchange signs (each occupies the other's sign), they create
 * a powerful connection between those houses, as if both are in both houses.
 *
 * Categories of Parivarttana:
 * 1. Maha Parivarttana Yoga - Exchange between lords of 1, 2, 4, 5, 7, 9, 10, 11 (auspicious)
 * 2. Khala Parivarttana Yoga - Exchange involving 3rd house (mixed)
 * 3. Dainya Parivarttana Yoga - Exchange involving 6, 8, or 12 (challenging but can be redirected)
 *
 * There are 66 possible house combinations (12 choose 2), each with unique effects
 * based on the houses involved.
 *
 * Based on classical texts:
 * - Brihat Parasara Hora Shastra (BPHS), Chapter 28
 * - Phaladeepika, Chapter 6
 * - Uttara Kalamrita, Section 4
 * - Jataka Parijata, Chapter 7
 *
 * @author JyotishSakha
 */
class ParivarttanaYogaEvaluator : YogaEvaluator {

    override val category: YogaCategory = YogaCategory.SPECIAL_YOGA

    override fun evaluate(chart: VedicChart): List<Yoga> {
        val yogas = mutableListOf<Yoga>()
        val ascendantSign = ZodiacSign.fromLongitude(chart.ascendant)
        val houseLords = YogaHelpers.getHouseLords(ascendantSign)

        // Find all exchanges in the chart
        val exchanges = findAllExchanges(chart, houseLords)

        for (exchange in exchanges) {
            val yoga = createExchangeYoga(exchange, chart, houseLords)
            if (yoga != null) {
                yogas.add(yoga)
            }
        }

        // Check for multiple exchanges (rare and powerful)
        if (exchanges.size >= 2) {
            yogas.add(createMultipleExchangeYoga(exchanges, chart, houseLords))
        }

        return yogas
    }

    /**
     * Data class to hold exchange information
     */
    private data class Exchange(
        val house1: Int,
        val house2: Int,
        val lord1: Planet,
        val lord2: Planet,
        val type: ExchangeType
    )

    private enum class ExchangeType {
        MAHA,   // Auspicious - involves only 1, 2, 4, 5, 7, 9, 10, 11
        KHALA,  // Mixed - involves 3rd house
        DAINYA  // Challenging - involves 6, 8, or 12
    }

    private fun findAllExchanges(
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): List<Exchange> {
        val exchanges = mutableListOf<Exchange>()
        val mahaHouses = setOf(1, 2, 4, 5, 7, 9, 10, 11)
        val dainyaHouses = setOf(6, 8, 12)

        for (house1 in 1..11) {
            for (house2 in (house1 + 1)..12) {
                val lord1 = houseLords[house1] ?: continue
                val lord2 = houseLords[house2] ?: continue

                // Skip if same planet rules both houses
                if (lord1 == lord2) continue

                val lord1Pos = chart.planetPositions.find { it.planet == lord1 } ?: continue
                val lord2Pos = chart.planetPositions.find { it.planet == lord2 } ?: continue

                // Check for exchange: lord1 in house2's sign, lord2 in house1's sign
                if (lord1Pos.house == house2 && lord2Pos.house == house1) {
                    val type = when {
                        house1 in dainyaHouses || house2 in dainyaHouses -> ExchangeType.DAINYA
                        house1 == 3 || house2 == 3 -> ExchangeType.KHALA
                        house1 in mahaHouses && house2 in mahaHouses -> ExchangeType.MAHA
                        else -> ExchangeType.KHALA
                    }

                    exchanges.add(Exchange(house1, house2, lord1, lord2, type))
                }
            }
        }

        return exchanges
    }

    private fun createExchangeYoga(
        exchange: Exchange,
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): Yoga? {
        val (house1, house2, lord1, lord2, type) = exchange

        val yogaInfo = getExchangeDetails(house1, house2, type)

        val category = when (type) {
            ExchangeType.MAHA -> if (isRajaYogaExchange(house1, house2)) YogaCategory.RAJA_YOGA else YogaCategory.SPECIAL_YOGA
            ExchangeType.KHALA -> YogaCategory.SPECIAL_YOGA
            ExchangeType.DAINYA -> YogaCategory.NEGATIVE_YOGA
        }

        val isAuspicious = type == ExchangeType.MAHA || (type == ExchangeType.KHALA && house1 != 3 && house2 != 3)

        val strength = when (type) {
            ExchangeType.MAHA -> {
                when {
                    isRajaYogaExchange(house1, house2) -> 90.0
                    isDhanaYogaExchange(house1, house2) -> 85.0
                    else -> 80.0
                }
            }
            ExchangeType.KHALA -> 65.0
            ExchangeType.DAINYA -> 40.0
        }

        return Yoga(
            name = yogaInfo.name,
            sanskritName = yogaInfo.sanskritName,
            category = category,
            planets = listOf(lord1, lord2),
            houses = listOf(house1, house2),
            description = yogaInfo.summary,
            effects = yogaInfo.effects,
            strength = YogaHelpers.strengthFromPercentage(strength),
            strengthPercentage = strength,
            isAuspicious = isAuspicious,
            activationPeriod = YogaVoice.window(lord1, lord2, "the exchange pays out and both areas move at once"),
            cancellationFactors = yogaInfo.cancellationFactors
        )
    }

    private fun isRajaYogaExchange(house1: Int, house2: Int): Boolean {
        val kendras = setOf(1, 4, 7, 10)
        val trikonas = setOf(1, 5, 9)
        return (house1 in kendras && house2 in trikonas) ||
                (house2 in kendras && house1 in trikonas) ||
                (house1 == 9 && house2 == 10) ||
                (house1 == 10 && house2 == 9)
    }

    private fun isDhanaYogaExchange(house1: Int, house2: Int): Boolean {
        val dhanaHouses = setOf(1, 2, 5, 9, 11)
        return house1 in dhanaHouses && house2 in dhanaHouses
    }

    private data class YogaInfo(
        val name: String,
        val sanskritName: String,
        val summary: String,
        val effects: String,
        val cancellationFactors: List<String>
    )

    private fun getExchangeDetails(house1: Int, house2: Int, type: ExchangeType): YogaInfo {
        // For readability, using smaller house first
        val (h1, h2) = if (house1 < house2) house1 to house2 else house2 to house1

        return when {
            // 1st house exchanges (Self)
            h1 == 1 && h2 == 2 -> YogaInfo(
                "Lagna-Dhana Parivarttana",
                "लग्न-धन परिवर्तन",
                "Your money and your sense of self are the same thing, for better and for " +
                    "worse.",
                "You earn through your own name, voice and effort rather than through " +
                    "anyone's patronage, and family money tends to arrive in your hands rather " +
                    "than around you. The cost is that your self-worth moves with your balance, " +
                    "so a thin year reads to you as a verdict on you rather than a season.",
                listOf(
                    "If either lord is weak the earning stays theoretical while the " +
                        "identification with money remains.",
                    "Trouble in the family, or a careless tongue, reaches your income " +
                        "directly."
                )
            )
            h1 == 1 && h2 == 3 -> YogaInfo(
                "Lagna-Sahaja Parivarttana",
                "लग्न-सहज परिवर्तन",
                "You are what you can make and say, so you only feel real while producing.",
                "Skill, nerve and voice do the work of identity here: writing, speaking, " +
                    "selling, building your own thing. Siblings and near peers shape how you see " +
                    "yourself more than they should. The cost is that idleness reads as " +
                    "worthlessness, so you take on work you do not want rather than sit still.",
                listOf(
                    "Third-house exchanges reward effort and nothing here arrives unasked.",
                    "A sibling's judgement lands harder than a stranger's and can redirect " +
                        "years."
                )
            )
            h1 == 1 && h2 == 4 -> YogaInfo(
                "Lagna-Sukha Parivarttana",
                "लग्न-सुख परिवर्तन",
                "You cannot be well in an unsettled house: home and self are one system here.",
                "Your character was shaped at home and by your mother, property comes through " +
                    "your own effort rather than inheritance, and people find you steadying to be " +
                    "near. The cost is the same wiring in reverse: a move, a rift with your " +
                    "mother, or a house in disorder shows up in your body and mood before you " +
                    "connect the two.",
                listOf(
                    "If either lord is afflicted you get the sensitivity without the settled " +
                        "home.",
                    "You will defend the house past the point of sense, including staying too " +
                        "long."
                )
            )
            h1 == 1 && h2 == 5 -> YogaInfo(
                "Lagna-Putra Parivarttana",
                "लग्न-पुत्र परिवर्तन",
                "Your intelligence and what you create are the visible part of who you are.",
                "This is a working raja yoga of the mind: you think well, you make things, " +
                    "and recognition comes through what you produce rather than what post you " +
                    "hold. Children reflect your nature closely. The cost is that praise for the " +
                    "work is heard as praise for you, so criticism cuts deeper than it should and " +
                    "speculation tempts you.",
                listOf(
                    "Weak lords turn the creativity into restlessness with nothing finished.",
                    "Gambling and shortcuts are genuinely dangerous while this pair is " +
                        "active."
                )
            )
            h1 == 1 && h2 == 6 -> YogaInfo(
                "Lagna-Ripu Parivarttana",
                "लग्न-रिपु परिवर्तन",
                "You define yourself by what you fight: illness, rivals, disorder, your own " +
                    "habits.",
                "Difficulty is the material you work with, so you do well in medicine, " +
                    "service, law, repair, anything with an opponent or a defect to correct. Your " +
                    "body is an early warning system for overwork. The cost is that peace feels " +
                    "like idleness, so you supply a new enemy whenever the last one is beaten.",
                listOf(
                    "Chronic complaints follow strain rather than age here, which makes them " +
                        "legible and fixable.",
                    "Without a real opponent you will make one out of whoever is nearest."
                )
            )
            h1 == 1 && h2 == 7 -> YogaInfo(
                "Lagna-Kalatra Parivarttana",
                "लग्न-कलत्र परिवर्तन",
                "You come to know yourself through whoever you are closest to.",
                "Marriage and partnership are how this life develops rather than a side " +
                    "arrangement: your work often runs through a partner and your standing rises " +
                    "with theirs. The cost is that you borrow your outline from the other person, " +
                    "so you stay too long in a bad match and feel unformed while single.",
                listOf(
                    "Weak lords give dependence rather than partnership, the same wiring " +
                        "without the benefit.",
                    "Business and marriage tend to be the same relationship, and when one " +
                        "fails both do."
                )
            )
            h1 == 1 && h2 == 8 -> YogaInfo(
                "Lagna-Randhra Parivarttana",
                "लग्न-रन्ध्र परिवर्तन",
                "Your life reinvents itself on a schedule most people never have to face.",
                "You are built for what is hidden: research, crisis, other people's money, " +
                    "anything needing someone unafraid of the bottom of things. Endings arrive " +
                    "early and rearrange you rather than ruin you. The cost is real, though, " +
                    "because health and identity both take the strain and you court risk to feel " +
                    "awake.",
                listOf(
                    "This needs a strong first lord; without it the upheavals cost more than " +
                        "they teach.",
                    "Recklessness with the body and with other people's money is the failure " +
                        "mode."
                )
            )
            h1 == 1 && h2 == 9 -> YogaInfo(
                "Lagna-Bhagya Parivarttana",
                "लग्न-भाग्य परिवर्तन",
                "Belief is personal to you: your convictions are the actual machinery of your " +
                    "fortune.",
                "Teachers, a father or a tradition set your direction early, travel and study " +
                    "change you materially, and help arrives once you have committed to " +
                    "something. The cost is certainty: you mistake your own conviction for the " +
                    "moral order, and you are slow to hear that a guide was wrong.",
                listOf(
                    "If the ninth lord is afflicted the faith stays and the luck does not.",
                    "Dogma is the trap, and the same belief that carried you will not let you " +
                        "revise."
                )
            )
            h1 == 1 && h2 == 10 -> YogaInfo(
                "Lagna-Karma Parivarttana",
                "लग्न-कर्म परिवर्तन",
                "Your work is your name, so you are only as settled as your position is.",
                "You rise by being recognisable rather than by hiding inside an organisation, " +
                    "and effort translates into standing with unusual directness. The cost is " +
                    "having no self outside the job: a demotion or a gap between roles is felt as " +
                    "annihilation, and rest reads as decline.",
                listOf(
                    "Weak lords give visibility without substance, known for the wrong " +
                        "things.",
                    "Reputation is load-bearing here, so one public failure costs more than " +
                        "it should."
                )
            )
            h1 == 1 && h2 == 11 -> YogaInfo(
                "Lagna-Labha Parivarttana",
                "लग्न-लाभ परिवर्तन",
                "What you want, you generally get, and that is the whole problem.",
                "Income, networks and elder allies come to you, and desire converts into " +
                    "result faster than it does for most people. The cost is that nothing ever " +
                    "teaches you to want less, so the gains arrive ahead of any judgement about " +
                    "what to do with them and friends get assessed by usefulness.",
                listOf(
                    "If the eleventh lord is afflicted the appetite outruns the income.",
                    "Company decides everything with this pair; the wrong circle is a slow " +
                        "fortune."
                )
            )
            h1 == 1 && h2 == 12 -> YogaInfo(
                "Lagna-Vyaya Parivarttana",
                "लग्न-व्यय परिवर्तन",
                "You are not built for the middle of the crowd: distance and solitude suit " +
                    "you.",
                "Life moves abroad, inward, or into places that ask for withdrawal, such as " +
                    "hospitals, monasteries, research, night work. There is genuine contemplative " +
                    "capacity here. The cost is that money and energy leak, sleep and health go " +
                    "first, and you can disappear from your own life without noticing.",
                listOf(
                    "Weak lords give the loss without the depth: expense, isolation, no " +
                        "insight.",
                    "Escape routes, whether substances, sleep or a fantasy of leaving, are " +
                        "the real risk."
                )
            )

            // 2nd house exchanges (Wealth/Speech)
            h1 == 2 && h2 == 3 -> YogaInfo(
                "Dhana-Sahaja Parivarttana",
                "धन-सहज परिवर्तन",
                "You earn by talking, writing and selling, so your voice is the asset.",
                "Income follows communication, short trips, trading, and work done alongside " +
                    "siblings or peers, arriving in several small streams rather than one salary. " +
                    "The cost is instability: every stream needs constant feeding, and family " +
                    "money and sibling money get mixed until nobody can say who owns what.",
                listOf(
                    "Weak lords give talk without turnover, plenty of pitching and thin " +
                        "receipts.",
                    "Lending to or borrowing from a sibling ends both the money and the " +
                        "relationship."
                )
            )
            h1 == 2 && h2 == 4 -> YogaInfo(
                "Dhana-Sukha Parivarttana",
                "धन-सुख परिवर्तन",
                "Money here is family money, and it lives in land and houses rather than " +
                    "cash.",
                "Wealth accumulates through property, inheritance and the household's own " +
                    "effort, and a comfortable home is the point of the earning rather than a " +
                    "by-product. The cost is that your finances are hostage to the family: their " +
                    "decisions move your net worth, and a domestic rift has a price you can total " +
                    "up.",
                listOf(
                    "Weak lords give the attachment to property without the means to hold it.",
                    "Keeping an asset for sentiment past the point of sense is the pattern to " +
                        "watch."
                )
            )
            h1 == 2 && h2 == 5 -> YogaInfo(
                "Dhana-Putra Parivarttana",
                "धन-पुत्र परिवर्तन",
                "You get paid for what you invent, and you are tempted to bet it.",
                "Income comes from creativity, teaching, markets and speculation rather than " +
                    "wages, and children or students end up connected to the money. The cost sits " +
                    "right beside the gift: the instinct that reads a market reads it wrong " +
                    "exactly when you are confident, and that is when you stake the most.",
                listOf(
                    "This pair genuinely funds speculation, and the losses are as real as the " +
                        "gains.",
                    "If either lord is weak the creative income stays irregular and " +
                        "undervalued."
                )
            )
            h1 == 2 && h2 == 6 -> YogaInfo(
                "Dhana-Ripu Parivarttana",
                "धन-रिपु परिवर्तन",
                "Money comes in and is immediately claimed, by debt, dependants or " +
                    "obligation.",
                "You can earn well from service, medicine, law or anything that repairs what " +
                    "is broken, and you handle other people's debts competently. The cost is the " +
                    "direction of flow: loans, medical costs and family obligations absorb the " +
                    "income, and your speech turns sharp whenever the accounts are tight.",
                listOf(
                    "Borrowing to bridge a gap quietly becomes the permanent arrangement " +
                        "here.",
                    "Health spending is the recurring leak, and treating it early is cheaper " +
                        "than it looks."
                )
            )
            h1 == 2 && h2 == 7 -> YogaInfo(
                "Dhana-Kalatra Parivarttana",
                "धन-कलत्र परिवर्तन",
                "Your money and your marriage are the same account, whether or not you " +
                    "planned it.",
                "Income arrives through partnership, a spouse's family, or dealing with the " +
                    "public, and business partners tend to become close in a way that blurs the " +
                    "terms. The cost is that a bad partner is expensive twice over, and money " +
                    "talk in this house is never only about money.",
                listOf(
                    "Weak lords give the entanglement without the earning.",
                    "Put the terms in writing with anyone this close; the chart argues " +
                        "against it, which is the reason."
                )
            )
            h1 == 2 && h2 == 8 -> YogaInfo(
                "Dhana-Randhra Parivarttana",
                "धन-रन्ध्र परिवर्तन",
                "Money reaches you through other people: inheritance, settlements, sudden " +
                    "turns.",
                "There is real capacity for finance, tax, research or anything holding funds " +
                    "that are not yours, and unexpected sums do arrive. The cost is that the flow " +
                    "is not yours to schedule, so one year is abundance and the next is a hole, " +
                    "and family money often comes with a death or a dispute attached.",
                listOf(
                    "Weak lords give the volatility without the windfall.",
                    "Keep your own funds and other people's strictly separate; this is where " +
                        "it goes wrong."
                )
            )
            h1 == 2 && h2 == 9 -> YogaInfo(
                "Dhana-Bhagya Parivarttana",
                "धन-भाग्य परिवर्तन",
                "Your fortune is old fortune: the money follows belief, family and teachers.",
                "Income comes with a blessing on it, through inheritance, patronage, work " +
                    "connected to a tradition, or earnings from travel and study, and you give " +
                    "away more than most people do. The cost is that the money is tied to the " +
                    "belief, so when you outgrow the teaching or the family line the support goes " +
                    "with it.",
                listOf(
                    "If the ninth lord is weak the faith stays and the patronage does not.",
                    "Generosity outruns income here, so the giving needs a number set in " +
                        "advance."
                )
            )
            h1 == 2 && h2 == 10 -> YogaInfo(
                "Dhana-Karma Parivarttana",
                "धन-कर्म परिवर्तन",
                "You are paid for your position, so what you earn and what you are worth get " +
                    "confused.",
                "A clean earning pattern: work produces standing, standing produces money, " +
                    "and the family name is part of the credential. The cost is that the whole " +
                    "structure rests on the role, so you price yourself by the title and stay in " +
                    "a job you have finished because leaving costs the number.",
                listOf(
                    "Weak lords give the title without the pay, or the pay without the " +
                        "standing.",
                    "Family reputation is wired into the income, which makes a scandal a pay " +
                        "cut."
                )
            )
            h1 == 2 && h2 == 11 -> YogaInfo(
                "Dhana-Labha Parivarttana",
                "धन-लाभ परिवर्तन",
                "This is the straightforward money pair: what comes in actually accumulates.",
                "Several streams of income, a useful network, and family and gains " +
                    "reinforcing each other, so savings build rather than pass through. The cost " +
                    "is that accumulation becomes the aim itself: you count what is there more " +
                    "often than you use it, and friendships get quietly scored by return.",
                listOf(
                    "Weak lords give the appetite for money without the inflow.",
                    "The hoarding habit hardens with age, so decide early what the money is " +
                        "for."
                )
            )
            h1 == 2 && h2 == 12 -> YogaInfo(
                "Dhana-Vyaya Parivarttana",
                "धन-व्यय परिवर्तन",
                "The money is real but the account never fills: it leaves as fast as it " +
                    "arrives.",
                "Earnings come through foreign connections, charity, institutions or work " +
                    "needing seclusion, and spending on other people is a genuine part of your " +
                    "nature. The cost is plain: expenses track income exactly, so raises vanish, " +
                    "and you underprice yourself while giving too much away.",
                listOf(
                    "Weak lords make the leak structural rather than seasonal.",
                    "An automatic transfer out of reach on payday does more here than any " +
                        "resolve."
                )
            )

            // 3rd house exchanges (Courage/Siblings)
            h1 == 3 && h2 == 4 -> YogaInfo(
                "Sahaja-Sukha Parivarttana",
                "सहज-सुख परिवर्तन",
                "Home is your base of operations, and your nerve was built inside it.",
                "You work from or near the house, family and siblings are involved in " +
                    "whatever you do, and short journeys and local ties carry real weight. The " +
                    "cost is a small radius: you keep the operation within reach of home, so " +
                    "outgrowing the place means outgrowing the support that made it possible.",
                listOf(
                    "Weak lords give restlessness at home rather than a base to work from.",
                    "Sibling and mother pull in opposite directions, and you will be asked to " +
                        "choose."
                )
            )
            h1 == 3 && h2 == 5 -> YogaInfo(
                "Sahaja-Putra Parivarttana",
                "सहज-पुत्र परिवर्तन",
                "You have the hand and the idea in one person, so you can make what you " +
                    "imagine.",
                "Writing, performing, teaching, craft: the creative impulse arrives with the " +
                    "skill to execute it, which is rarer than either alone, and peers and " +
                    "students sharpen the work. The cost is output for its own sake, because you " +
                    "produce constantly, finish selectively, and measure yourself against whoever " +
                    "is nearest.",
                listOf(
                    "Weak lords give volume without quality, or ideas without execution.",
                    "Rivalry with peers can consume the work it was supposed to fuel."
                )
            )
            h1 == 3 && h2 == 6 -> YogaInfo(
                "Sahaja-Ripu Parivarttana",
                "सहज-रिपु परिवर्तन",
                "You are good in a fight, which is exactly why you keep finding one.",
                "Competition, argument, service and repair are your strong ground: sport, " +
                    "litigation, medicine, trades, anything adversarial where nerve settles it. " +
                    "Physical stamina is real. The cost is the same reflex off the field, in " +
                    "disputes with siblings and neighbours and a body that pays for the strain.",
                listOf(
                    "Quarrels with brothers and sisters are the classical reading and it " +
                        "holds up.",
                    "Injuries here come from effort rather than accident, and the warning " +
                        "signs are early."
                )
            )
            h1 == 3 && h2 == 7 -> YogaInfo(
                "Sahaja-Kalatra Parivarttana",
                "सहज-कलत्र परिवर्तन",
                "You negotiate for a living, and you argue with the person closest to you.",
                "Communication skill turns into deals: sales, diplomacy, agency, anything " +
                    "where the conversation is the product. Partners are peers rather than " +
                    "protectors. The cost is that the directness closing your deals also cuts in " +
                    "private, so you debate the marriage instead of tending it.",
                listOf(
                    "Weak lords give the argument without the deal.",
                    "Siblings involving themselves in the marriage is the recurring " +
                        "interference."
                )
            )
            h1 == 3 && h2 == 8 -> YogaInfo(
                "Sahaja-Randhra Parivarttana",
                "सहज-रन्ध्र परिवर्तन",
                "You go towards what other people avoid, and your nerve is why it works.",
                "Investigation, surgery, rescue, hard reporting, anything requiring somebody " +
                    "to walk into it: courage and the hidden meet here usefully. The cost is that " +
                    "risk stops registering as risk, siblings bring their crises to your door, " +
                    "and travel and machinery need genuine care.",
                listOf(
                    "Weak lords give the exposure without the capability, which means " +
                        "accidents rather than work.",
                    "A sibling's life is unusually entangled with yours, including its " +
                        "losses."
                )
            )
            h1 == 3 && h2 == 9 -> YogaInfo(
                "Sahaja-Bhagya Parivarttana",
                "सहज-भाग्य परिवर्तन",
                "You learn by going rather than by being told, so the road does the teaching.",
                "Writing, teaching, publishing and long travel run together, and your own " +
                    "effort takes the place of inherited fortune; you are the one in the family " +
                    "who leaves and comes back with something. The cost is friction with the " +
                    "tradition that raised you, so you argue with teachers and fathers and lose " +
                    "useful support that way.",
                listOf(
                    "Weak lords give the argument without the learning.",
                    "Pride in being self-taught closes you to correction later than it " +
                        "should."
                )
            )
            h1 == 3 && h2 == 10 -> YogaInfo(
                "Sahaja-Karma Parivarttana",
                "सहज-कर्म परिवर्तन",
                "You talked your way into the career, and you will have to keep talking.",
                "Communication is the job, in media, sales, teaching or management, and short " +
                    "repeated effort builds the position rather than one decisive break. The cost " +
                    "is that the rise never consolidates: you are always pitching, and the " +
                    "reputation needs maintenance you did not budget for.",
                listOf(
                    "Weak lords give the activity without the advancement.",
                    "Siblings and colleagues are one category here, with the same rivalry in " +
                        "both."
                )
            )
            h1 == 3 && h2 == 11 -> YogaInfo(
                "Sahaja-Labha Parivarttana",
                "सहज-लाभ परिवर्तन",
                "Your network is the asset, and effort turns into income through people.",
                "Income comes from communication, trade and a circle you keep warm, with " +
                    "siblings and friends part of the earning apparatus, and small consistent " +
                    "effort compounds visibly. The cost is that the circle needs constant " +
                    "tending, so you mistake being busy with people for making progress.",
                listOf(
                    "Weak lords give the socialising without the return.",
                    "Money between siblings and friends is the specific risk, so keep it " +
                        "formal."
                )
            )
            h1 == 3 && h2 == 12 -> YogaInfo(
                "Sahaja-Vyaya Parivarttana",
                "सहज-व्यय परिवर्तन",
                "Your effort goes somewhere you cannot see it: abroad, inward, or into " +
                    "another life.",
                "Work runs quietly here, in research, writing done in private, foreign " +
                    "postings, service nobody watches, and there is real ability to sustain work " +
                    "alone. The cost is effort with no visible return, unsettled sleep, and " +
                    "siblings who cost you rather than support you.",
                listOf(
                    "Weak lords make the invisibility permanent and the work never surfaces.",
                    "Nervous exhaustion, not dramatic failure, is how this one breaks you."
                )
            )

            // 4th house exchanges (Home/Mother)
            h1 == 4 && h2 == 5 -> YogaInfo(
                "Sukha-Putra Parivarttana",
                "सुख-पुत्र परिवर्तन",
                "The home is where the good things happen: children, learning, the settled " +
                    "life.",
                "House and heart run together, giving a warm household, education that " +
                    "actually takes, and property and children arriving in the same decade. The " +
                    "cost is concentration: everything is in one place, so a crisis at home " +
                    "reaches your creativity, your studies and your peace of mind at once.",
                listOf(
                    "Weak lords give the attachment without the comfort.",
                    "Over-investment in children repeats what you were given at home, " +
                        "including the bad parts."
                )
            )
            h1 == 4 && h2 == 6 -> YogaInfo(
                "Sukha-Ripu Parivarttana",
                "सुख-रिपु परिवर्तन",
                "The trouble in this life is domestic: the house is where the conflict is.",
                "You can build a career out of care, in medicine, property, food or service " +
                    "run from a base, and family health matters take real time that you handle " +
                    "well. The cost is that the home never rests, between disputes over land, a " +
                    "dependant's illness, or a quarrel that never fully closes.",
                listOf(
                    "Property disputes are the classical reading here and they do recur.",
                    "Your mother's health and your own peace of mind are wired to each other."
                )
            )
            h1 == 4 && h2 == 7 -> YogaInfo(
                "Sukha-Kalatra Parivarttana",
                "सुख-कलत्र परिवर्तन",
                "Marriage is where you go for home, which is more weight than one person can " +
                    "carry.",
                "Partnership and household are a single project: a spouse's family becomes " +
                    "yours, the business runs from the house, property is joint. The cost is " +
                    "having no second base, so when the relationship is unsettled you have " +
                    "nowhere to stand and you keep a bad peace to keep the home.",
                listOf(
                    "Weak lords give the dependence without the shared comfort.",
                    "Mother and spouse in the same house is the specific pressure point."
                )
            )
            h1 == 4 && h2 == 8 -> YogaInfo(
                "Sukha-Randhra Parivarttana",
                "सुख-रन्ध्र परिवर्तन",
                "Home does not stay put in this life: the ground moves more than once.",
                "Property comes and goes, inheritance is involved, and your inner life has " +
                    "genuine depth because the surface keeps breaking; you do well with what is " +
                    "buried, including in your own family. The cost is that security is never " +
                    "simply had, since moves, deaths and hidden family matters arrive at the " +
                    "foundations.",
                listOf(
                    "Weak lords give the upheaval without the depth it is supposed to buy.",
                    "Inherited property comes with a dispute attached, so expect it and " +
                        "document early."
                )
            )
            h1 == 4 && h2 == 9 -> YogaInfo(
                "Sukha-Bhagya Parivarttana",
                "सुख-भाग्य परिवर्तन",
                "You were given a foundation: belief, family, and somewhere to stand.",
                "Fortunate at the root, with a home that had values in it, a father or " +
                    "teacher who mattered, and property and pilgrimage both in the picture, and " +
                    "help arrives from the family line. The cost is that an inheritance is also a " +
                    "set of instructions, so leaving the tradition feels like leaving the house.",
                listOf(
                    "Weak lords leave the obligation to the family and remove the support.",
                    "Comfort here can end the search before it starts."
                )
            )
            h1 == 4 && h2 == 10 -> YogaInfo(
                "Sukha-Karma Parivarttana",
                "सुख-कर्म परिवर्तन",
                "Work and home compete directly, and both of them are load-bearing.",
                "A classical rise: the household funds the career and the career keeps the " +
                    "household, often literally as a business run through the family. The cost is " +
                    "that both cannot be served at once, so you are always paying one with the " +
                    "other, and your mother and your job want the same hours.",
                listOf(
                    "Weak lords give the conflict without the achievement.",
                    "Working from home blurs until neither place restores you, so the " +
                        "boundary has to be built."
                )
            )
            h1 == 4 && h2 == 11 -> YogaInfo(
                "Sukha-Labha Parivarttana",
                "सुख-लाभ परिवर्तन",
                "Property and network turn into each other: the house earns and the money " +
                    "buys houses.",
                "Income through land, vehicles, family enterprise and a circle overlapping " +
                    "the household, with gains that are solid rather than quick. The cost is that " +
                    "friends and family occupy the same space, so a falling-out is expensive and " +
                    "comfort can quietly substitute for ambition.",
                listOf(
                    "Weak lords give the wish for property without the means.",
                    "Business with people who visit your home is where this one goes wrong."
                )
            )
            h1 == 4 && h2 == 12 -> YogaInfo(
                "Sukha-Vyaya Parivarttana",
                "सुख-व्यय परिवर्तन",
                "You end up living away from where you started, by choice or otherwise.",
                "Home is somewhere else: foreign residence, an institution, a life arranged " +
                    "around leaving, and the inner life is genuinely deep because you are not " +
                    "distracted by belonging. The cost is the missing root, showing as expense on " +
                    "property, distance from your mother, and sleep that never quite settles.",
                listOf(
                    "Weak lords give the displacement without the peace it can bring.",
                    "Selling or losing the family property is the specific event to plan " +
                        "around."
                )
            )

            // 5th house exchanges (Children/Intelligence)
            h1 == 5 && h2 == 6 -> YogaInfo(
                "Putra-Ripu Parivarttana",
                "पुत्र-रिपु परिवर्तन",
                "You make things out of what is wrong, because the difficulty is the " +
                    "material.",
                "Healing, teaching, service and craft come together here: you are good with " +
                    "patients, students and problems, and your creative work has a use to it. The " +
                    "cost is that the work is always remedial, so you rarely make anything for " +
                    "pleasure, and worry about children or health drains the faculty you work " +
                    "with.",
                listOf(
                    "Weak lords give the anxiety without the competence.",
                    "Children's health, or delay in having them, is the recurring strain."
                )
            )
            h1 == 5 && h2 == 7 -> YogaInfo(
                "Putra-Kalatra Parivarttana",
                "पुत्र-कलत्र परिवर्तन",
                "Romance and creativity are one current here, and both of them need an " +
                    "audience.",
                "You attract easily, you create in company, and partnership tends to produce " +
                    "something, whether a business, a child or a body of work. The cost is that " +
                    "the current needs replenishing: attention is fuel, so a quiet partner reads " +
                    "as a dead one and you mistake stimulation for love.",
                listOf(
                    "Weak lords give the infatuations without the partnership.",
                    "Children and marriage share a timetable, so trouble in one disturbs the " +
                        "other."
                )
            )
            h1 == 5 && h2 == 8 -> YogaInfo(
                "Putra-Randhra Parivarttana",
                "पुत्र-रन्ध्र परिवर्तन",
                "Your intelligence goes where it is dark, and it finds real things there.",
                "Depth psychology, research, occult study, surgery, anything needing a good " +
                    "mind unafraid of what it uncovers, with insight arriving in jumps rather " +
                    "than by steps. The cost is the same mind turning on itself in the quiet, " +
                    "anxiety around children and creative work, and speculation that is genuinely " +
                    "ruinous.",
                listOf(
                    "Weak lords give the obsession without the insight.",
                    "Markets and gambling are the classical warning for this pair and it " +
                        "holds."
                )
            )
            h1 == 5 && h2 == 9 -> YogaInfo(
                "Putra-Bhagya Parivarttana",
                "पुत्र-भाग्य परिवर्तन",
                "Mind and belief reinforce each other: this is the scholar's exchange.",
                "The strongest of the fortunate pairs, giving intelligence with a direction, " +
                    "teaching that carries a tradition, children and students both, and luck that " +
                    "turns up while you are working. The cost arrives with the gift: you teach " +
                    "before you have finished learning, then defend the position afterwards.",
                listOf(
                    "If either lord is weak the confidence outruns the knowledge.",
                    "Your own teaching becomes the one thing you cannot revise, and that is " +
                        "the trap."
                )
            )
            h1 == 5 && h2 == 10 -> YogaInfo(
                "Putra-Karma Parivarttana",
                "पुत्र-कर्म परिवर्तन",
                "You are paid for what only you can make, which is strong and fragile at " +
                    "once.",
                "Creative work becomes the career and the recognition is personal, with your " +
                    "name on the output, and children and profession both take real investment. " +
                    "The cost is that the work cannot be delegated, so the career stalls whenever " +
                    "you do and every review of the work is a review of you.",
                listOf(
                    "Weak lords give the visibility without the substance behind it.",
                    "Burnout here feels like losing the gift, when it is usually just " +
                        "overuse."
                )
            )
            h1 == 5 && h2 == 11 -> YogaInfo(
                "Putra-Labha Parivarttana",
                "पुत्र-लाभ परिवर्तन",
                "What you make sells, and that is both the fortune and the hazard.",
                "Creative output converts to income, a network amplifies it, and children and " +
                    "friends belong to the same good fortune; speculation sometimes actually " +
                    "pays. The cost is the market getting a vote in the work, so you start making " +
                    "what returns, and the appetite grows faster than the skill.",
                listOf(
                    "Weak lords give the wish for easy money without the capacity behind it.",
                    "This pair funds real gambling losses as readily as gains."
                )
            )
            h1 == 5 && h2 == 12 -> YogaInfo(
                "Putra-Vyaya Parivarttana",
                "पुत्र-व्यय परिवर्तन",
                "The good in your mind is private: it does not come out where people can " +
                    "applaud.",
                "Imagination runs deep and inward, through contemplation, research, art made " +
                    "in seclusion, and genuine spiritual capacity. The cost is the absent " +
                    "audience, delay or distance regarding children, and a mind that spends " +
                    "itself on what it never shows anyone.",
                listOf(
                    "Weak lords give the withdrawal without the depth.",
                    "Speculative losses and hidden spending both belong to this pair."
                )
            )

            // 6th house exchanges (Enemies/Service)
            h1 == 6 && h2 == 7 -> YogaInfo(
                "Ripu-Kalatra Parivarttana",
                "रिपु-कलत्र परिवर्तन",
                "The person closest to you is also the opposition, and that is the " +
                    "arrangement.",
                "You are competent at conflict inside relationships, which suits negotiation, " +
                    "law, mediation and dealing with difficult people professionally. The cost is " +
                    "that it comes home: the marriage runs on friction, the partner's health or " +
                    "habits become your work, and you settle other people's disputes better than " +
                    "your own.",
                listOf(
                    "Open enemies come out of business and marriage here rather than from " +
                        "strangers.",
                    "The partner's health is a running cost in this chart, so attend to it " +
                        "early."
                )
            )
            h1 == 6 && h2 == 8 -> YogaInfo(
                "Ripu-Randhra Parivarttana",
                "रिपु-रन्ध्र परिवर्तन",
                "Trouble handles trouble here: two hard houses cancelling more than they " +
                    "compound.",
                "Unusually durable. You survive what should have ended you, and debt, illness " +
                    "and crisis are ground you know how to work, which suits medicine, insurance, " +
                    "recovery and investigation. The cost is a life organised around emergency, " +
                    "and a body that has been pushed through too much of it.",
                listOf(
                    "This is a Vipareeta pattern: it protects, it does not comfort.",
                    "Chronic strain accumulates quietly, so the cost arrives long after the " +
                        "cause."
                )
            )
            h1 == 6 && h2 == 9 -> YogaInfo(
                "Ripu-Bhagya Parivarttana",
                "रिपु-भाग्य परिवर्तन",
                "Your fortune arrives through the difficulty rather than around it.",
                "Service is your dharma in a literal sense, through medicine, law, or " +
                    "teaching in hard places, and luck appears once you have taken the harder " +
                    "option. The cost is friction with the tradition and with the father, and a " +
                    "private belief that suffering is the payment for whatever you are given.",
                listOf(
                    "Weak lords give the struggle without the meaning.",
                    "Legal and health matters tend to follow travel and religious commitments " +
                        "here."
                )
            )
            h1 == 6 && h2 == 10 -> YogaInfo(
                "Ripu-Karma Parivarttana",
                "रिपु-कर्म परिवर्तन",
                "You get ahead by handling what other people cannot, so the job is the " +
                    "conflict.",
                "The career runs on competence with difficulty, in management, medicine, law, " +
                    "enforcement or turnarounds, and rivals actually advance you because you " +
                    "handle them well. The cost is that the work is adversarial by design, so you " +
                    "cannot put it down, and your health is the line item nobody audits.",
                listOf(
                    "Workplace enmity is structural here rather than bad luck.",
                    "The body pays the professional bill, so it is the first thing to check " +
                        "and not the last."
                )
            )
            h1 == 6 && h2 == 11 -> YogaInfo(
                "Ripu-Labha Parivarttana",
                "रिपु-लाभ परिवर्तन",
                "You profit from problems: other people's debts, disputes and disorder pay " +
                    "you.",
                "A genuinely lucrative pair, through service, finance, recovery or medicine, " +
                    "anything where trouble is the demand, and income rises through competition " +
                    "rather than despite it. The cost is that network and opposition overlap, so " +
                    "allies become creditors and the earning depends on there being a crisis.",
                listOf(
                    "Money and friendship conflict directly here, and the loans are the " +
                        "flashpoint.",
                    "Debt is a working tool in this chart and it turns on you without " +
                        "warning."
                )
            )
            h1 == 6 && h2 == 12 -> YogaInfo(
                "Ripu-Vyaya Parivarttana",
                "रिपु-व्यय परिवर्तन",
                "The enemies dissolve and so does the ground: protection bought by " +
                    "subtraction.",
                "Opposition tends to defeat itself, debts get written off, and illness " +
                    "resolves in ways nobody fully explains, with real capacity for work in " +
                    "hospitals, prisons, institutions or abroad. The cost is that things leave " +
                    "rather than resolve, so relief and loss arrive as the same event.",
                listOf(
                    "Vipareeta protection again, which means relief rather than gain.",
                    "Hidden enemies and hidden expenses are the same problem here."
                )
            )

            // 7th house exchanges (Marriage/Partnerships)
            h1 == 7 && h2 == 8 -> YogaInfo(
                "Kalatra-Randhra Parivarttana",
                "कलत्र-रन्ध्र परिवर्तन",
                "The marriage is where the transformation happens, and it is not gentle.",
                "Partnership brings inheritance, shared money and genuine psychological " +
                    "depth, and you are changed by whoever you marry. The cost is that the " +
                    "intimacy runs through crisis: the partner's finances and health become your " +
                    "business, and secrecy between you is structural rather than accidental.",
                listOf(
                    "Weak lords give the upheaval without the depth.",
                    "Joint finances are where this breaks, so separate what does not need to " +
                        "be shared."
                )
            )
            h1 == 7 && h2 == 9 -> YogaInfo(
                "Kalatra-Bhagya Parivarttana",
                "कलत्र-भाग्य परिवर्तन",
                "Your partner is part of your fortune, and usually part of your education.",
                "Marriage brings luck, teachers, travel or a tradition: the spouse's family " +
                    "raises you, or the relationship redirects what you believe, and work with " +
                    "foreigners and long journeys fits. The cost is that belief and marriage are " +
                    "tied, so outgrowing one destabilises the other.",
                listOf(
                    "Weak lords give the foreign connection without the benefit.",
                    "Two traditions in one household needs handling early rather than later."
                )
            )
            h1 == 7 && h2 == 10 -> YogaInfo(
                "Kalatra-Karma Parivarttana",
                "कलत्र-कर्म परिवर्तन",
                "Your public life and your private one are the same life.",
                "Business and marriage reinforce each other: the partner is in the work, the " +
                    "work is how you met, and standing rises together, with public dealing as " +
                    "your real competence. The cost is that there is no separation, so a bad " +
                    "domestic week is a bad professional one and the relationship is always " +
                    "partly a negotiation.",
                listOf(
                    "Weak lords give the exposure without the standing.",
                    "When the partnership ends the career takes the same hit, so build the " +
                        "structure for that."
                )
            )
            h1 == 7 && h2 == 11 -> YogaInfo(
                "Kalatra-Labha Parivarttana",
                "कलत्र-लाभ परिवर्तन",
                "Your partner and your network are where the money is.",
                "Income through partnership, clients and a circle that overlaps the marriage, " +
                    "with a spouse who earns and friends who become business, and desire " +
                    "converting to result through other people. The cost is that relationships " +
                    "get assessed for return, so the marriage sits inside the same social economy " +
                    "as everything else.",
                listOf(
                    "Weak lords give the wish for an advantageous partnership without the " +
                        "advantage.",
                    "Friends in the business, or business with friends, is the specific " +
                        "hazard."
                )
            )
            h1 == 7 && h2 == 12 -> YogaInfo(
                "Kalatra-Vyaya Parivarttana",
                "कलत्र-व्यय परिवर्तन",
                "The person you are closest to is also where you disappear.",
                "A foreign marriage, a partner met far from home, or a relationship asking " +
                    "for renunciation, and real intimacy because you do not hold yourself back. " +
                    "The cost is separation built in: time apart, secrets, expense through the " +
                    "partner, and a tendency to lose yourself entirely in whoever you love.",
                listOf(
                    "Weak lords give the separation without the depth.",
                    "Distance and hidden spending are the two recurring facts of this pair."
                )
            )

            // 8th house exchanges (Transformation/Occult)
            h1 == 8 && h2 == 9 -> YogaInfo(
                "Randhra-Bhagya Parivarttana",
                "रन्ध्र-भाग्य परिवर्तन",
                "Your beliefs will be broken and rebuilt, and more than once.",
                "Fortune and the hidden meet here, in occult study, research with a moral " +
                    "point, and sudden turns arriving through a teacher, a father or a journey, " +
                    "with insight bought at cost rather than given. The cost is that the crises " +
                    "land on faith itself, and the father or guide is involved in the hardest of " +
                    "them.",
                listOf(
                    "Weak lords give the loss of faith without whatever was meant to replace " +
                        "it.",
                    "Long journeys need real caution in this pair, and so does inherited " +
                        "money."
                )
            )
            h1 == 8 && h2 == 10 -> YogaInfo(
                "Randhra-Karma Parivarttana",
                "रन्ध्र-कर्म परिवर्तन",
                "Your career changes shape completely at least once, and the rebuild is the " +
                    "point.",
                "Work in research, finance, medicine, crisis or reform, because you are " +
                    "trusted with what is going wrong, and reputation gets rebuilt on ground that " +
                    "has already broken. The cost is that the position is never stable, since " +
                    "reversals arrive from outside and the work pulls you into other people's " +
                    "disasters.",
                listOf(
                    "Weak lords give the instability without the mastery.",
                    "Scandal and hidden dealings are the failure mode, so keep the paperwork " +
                        "clean."
                )
            )
            h1 == 8 && h2 == 11 -> YogaInfo(
                "Randhra-Labha Parivarttana",
                "रन्ध्र-लाभ परिवर्तन",
                "Money arrives in unexpected lumps rather than in a line.",
                "Windfalls, inheritance, settlements and income from other people's capital, " +
                    "with a network reaching into places most people cannot. The cost is the " +
                    "rhythm: nothing is predictable, the sums come attached to a death or a " +
                    "dispute, and your friends are drawn from the same volatile ground.",
                listOf(
                    "Weak lords give the volatility without the windfall.",
                    "Gains through others' money need clean terms, because this is where it " +
                        "fails."
                )
            )
            h1 == 8 && h2 == 12 -> YogaInfo(
                "Randhra-Vyaya Parivarttana",
                "रन्ध्र-व्यय परिवर्तन",
                "Two houses of dissolution feeding each other: everything ends, something is " +
                    "learned.",
                "The deepest of the difficult pairs, with real capacity for research, occult " +
                    "work, medicine and service in institutions or abroad, and a genuine " +
                    "indifference to what other people cling to. The cost is a life of endings, " +
                    "including losses that are never compensated and long stretches with nothing " +
                    "visible to show.",
                listOf(
                    "This protects and it empties, and both are true at the same time.",
                    "Health and money both need external structure here rather than " +
                        "willpower."
                )
            )

            // 9th house exchanges (Fortune/Dharma)
            h1 == 9 && h2 == 10 -> YogaInfo(
                "Bhagya-Karma Parivarttana",
                "भाग्य-कर्म परिवर्तन",
                "The strongest exchange in the chart: what you believe and what you do are " +
                    "one thing.",
                "The career carries a purpose, in teaching, law, medicine, publishing, " +
                    "anything where the work is also a position on how things should be, and luck " +
                    "and effort arrive together because a father or teacher opened the door. The " +
                    "cost is that the two cannot be separated, so losing faith in the work ends " +
                    "the career and losing the career reads as losing the faith.",
                listOf(
                    "If either lord is weak this becomes conviction without a platform.",
                    "Certainty is the occupational hazard, and you will be slow to hear you " +
                        "are wrong."
                )
            )
            h1 == 9 && h2 == 11 -> YogaInfo(
                "Bhagya-Labha Parivarttana",
                "भाग्य-लाभ परिवर्तन",
                "Fortune and income run together, and the luck arrives as money and allies.",
                "One of the cleanest wealth pairs: gains through teachers, travel, publishing " +
                    "and a network that shares your convictions, with elder figures helping " +
                    "materially. The cost is that belief and advantage get hard to tell apart, so " +
                    "you keep company for the return and call it principle.",
                listOf(
                    "Weak lords give the wish without the gain.",
                    "A circle that agrees with you is comfortable and stops correcting you."
                )
            )
            h1 == 9 && h2 == 12 -> YogaInfo(
                "Bhagya-Vyaya Parivarttana",
                "भाग्य-व्यय परिवर्तन",
                "Your fortune is abroad, or inward: it is not where you were born.",
                "This is the pilgrimage pair, giving foreign lands, retreat, study far from " +
                    "home, and real spiritual capacity because withdrawal genuinely suits you, " +
                    "with charity that is not performed. The cost is distance from the father and " +
                    "the tradition, expense on the search, and a fortune that does not translate " +
                    "back home.",
                listOf(
                    "Weak lords give the wandering without arriving anywhere.",
                    "Money spent on the search is the largest single outflow, so set the " +
                        "number yourself."
                )
            )

            // 10th house exchanges (Career/Authority)
            h1 == 10 && h2 == 11 -> YogaInfo(
                "Karma-Labha Parivarttana",
                "कर्म-लाभ परिवर्तन",
                "The work pays and the network multiplies it: a clean earning structure.",
                "Position converts to income directly, colleagues become allies, and ambition " +
                    "finds a channel instead of spinning, with promotion and profit arriving in " +
                    "the same stretch. The cost is that the career becomes purely instrumental, " +
                    "so you take the role that pays and audit relationships for usefulness.",
                listOf(
                    "Weak lords give the ambition without the position.",
                    "Nothing here tells you when to stop, and the number keeps moving."
                )
            )
            h1 == 10 && h2 == 12 -> YogaInfo(
                "Karma-Vyaya Parivarttana",
                "कर्म-व्यय परिवर्तन",
                "Your work happens away from where it can be seen.",
                "A career abroad, behind the scenes, or inside an institution, in research, " +
                    "hospitals, prisons, anything requiring anonymity or distance, and you do the " +
                    "work for its own sake more than most. The cost is recognition that does not " +
                    "arrive, posts that end without a clear reason, and standing you keep " +
                    "rebuilding elsewhere.",
                listOf(
                    "Weak lords make the obscurity permanent rather than chosen.",
                    "Leaving a job quietly, more than once, is the pattern to plan for."
                )
            )

            // 11th house exchanges (Gains)
            h1 == 11 && h2 == 12 -> YogaInfo(
                "Labha-Vyaya Parivarttana",
                "लाभ-व्यय परिवर्तन",
                "The income is real and so is the outflow, because they are the same pipe.",
                "Gains come from abroad, from institutions, and from charitable or spiritual " +
                    "work, with a wide network reaching into distant places and giving that is " +
                    "genuine rather than performed. The cost is that nothing settles: money " +
                    "arrives and leaves, desires get renounced rather than met, and friends are " +
                    "far away when needed.",
                listOf(
                    "Weak lords make the leak structural: gains promised, expenses delivered.",
                    "Desire and renunciation alternate here, and neither one ever resolves."
                )
            )

            else -> YogaInfo(
                "Parivarttana Yoga ($h1-$h2)",
                "परिवर्तन योग",
                "The ${h1}th and ${h2}th houses run each other's affairs, so neither one moves alone.",
                "The lords of these two houses have swapped signs, so each area is governed by the " +
                    "other's ruler. Whatever happens in one shows up in the other, in both " +
                    "directions, which means the strengths travel together and so do the problems.",
                listOf(
                    "The exchange is only as good as the two planets making it.",
                    "Neither of these two areas can be dealt with in isolation."
                )
            )
        }
    }

    private fun createMultipleExchangeYoga(
        exchanges: List<Exchange>,
        chart: VedicChart,
        houseLords: Map<Int, Planet>
    ): Yoga {
        val mahaCount = exchanges.count { it.type == ExchangeType.MAHA }
        val allPlanets = exchanges.flatMap { listOf(it.lord1, it.lord2) }.distinct()
        val allHouses = exchanges.flatMap { listOf(it.house1, it.house2) }.distinct()

        val strength = when {
            mahaCount >= 2 -> 95.0
            mahaCount == 1 && exchanges.size == 2 -> 80.0
            else -> 70.0
        }

        return Yoga(
            name = "Bahudha Parivarttana Yoga",
            sanskritName = "बहुधा परिवर्तन योग",
            category = if (mahaCount >= 2) YogaCategory.RAJA_YOGA else YogaCategory.SPECIAL_YOGA,
            planets = allPlanets,
            houses = allHouses,
            description = "${exchanges.size} pairs of house lords have swapped signs, which ties most " +
                "of your life into one system.",
            effects = "Exchanges this numerous are rare, and they mean almost nothing in your life " +
                "stands alone: ${allHouses.size} different areas are wired to each other through " +
                "${allPlanets.size} planets, so a good stretch lifts several at once and a bad one " +
                "does the same in reverse. ${if (mahaCount >= 2) "Most of these are the favourable " +
                "kind, so the compounding runs your way more often than not." else "Not all of these " +
                "are favourable, so the compounding cuts both ways."} The cost of that much " +
                "connection is that you cannot quarantine a problem; it reaches the rest.",
            strength = YogaHelpers.strengthFromPercentage(strength),
            strengthPercentage = strength,
            isAuspicious = mahaCount >= exchanges.size / 2,
            activationPeriod = YogaVoice.window(allPlanets, "several of these areas move together"),
            cancellationFactors = listOf(
                "Each exchange is only as strong as the weaker of its two planets.",
                "With this many links, one afflicted planet is felt across several areas at once."
            )
        )
    }
}
