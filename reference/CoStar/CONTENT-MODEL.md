# Co–Star — content model

> The product's actual domain content: zodiac sign spec sheets, planetary and house meanings,
> aspect definitions, and the FAQ. Extracted from the **rendered pages** (browser `innerText`),
> so the encoding is clean UTF-8 — unlike the copy pulled out of the minified bundle, which was
> mojibake. Use this as the content layer for anything you build in this space.

## 1. Zodiac sign spec sheets

Each sign page is the same template: a definition list of attributes, then long-form prose.
The attribute rows are the reusable part.

### 1.1 Attribute matrix

| Field | Aries | Taurus | Gemini | Cancer | Leo | Virgo | Libra | Scorpio | Sagittarius | Capricorn | Aquarius | Pisces |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| **symbol** | The ram | The bull | The twins | The crab | The lion | The virgin | The Scales | The scorpion | The Archer | The sea goat | The water bearer | The fishes |
| **dates** | March 20 to April 19 for 2026 | April 19 to May 20 for 2026 | May 20 to June 21 for 2026 | June 21 to July 22 for 2026 | July 22 to August 22 for 2026 | August 22 to September 22 for 2026 | September 22 to October 23 for 2026 | October 23 to November 22 for 2026 | November 22 to December 21 for 2026 | December 21 to January 20 for 2026 | January 19 to February 18 for 2026 | February 18 to March 20 for 2026 |
| **element** | Fire | Earth | Air | Water | Fire | Earth | Air | Water | Fire | Earth | Air | Water |
| **modality** | Cardinal | Fixed | Mutable | Cardinal | Fixed | Mutable | Cardinal | Fixed | Mutable | Cardinal | Fixed | Mutable |
| **ruling planet** | Mars | Venus | Mercury | The Moon | The Sun | Mercury | Venus | Pluto | Jupiter | Saturn | Uranus | Neptune |

### 1.2 Sign prose & section structure

#### Aries

*Section headings:* H1 "Aries" (40px) · H4 "symbol" (12px) · H4 "dates" (12px) · H4 "element" (12px) · H4 "modality" (12px) · H4 "ruling planet" (12px) · H3 "Aries traits" (24px) · H3 "Famous Aries" (24px) · H3 "Best careers" (24px) · H2 "About Aries" (30px) · H3 "What is the personality of an Aries?" (18px) · H3 "What are an Aries' weaknesses?" (18px) · H2 "Aries in Sex, Love, and Romance" (30px) · H3 "How to seduce an Aries" (18px) · H3 "Does Aries fall in love quickly?" (18px) · H3 "Who are Aries attracted to?" (18px) · H3 "How do you love an Aries?" (18px) · H3 "Who is an Aries' soulmate?" (18px) · H2 "Aries in Friendship" (30px) · H3 "Are Aries loyal?" (18px) · H3 "What upsets an Aries?" (18px) · H4 "all zodiac sun signs — 2026" (12px) · H6 "Aries" (18px) · H6 "Taurus" (18px) · H6 "Gemini" (18px) · H6 "Cancer" (18px) · H6 "Leo" (18px) · H6 "Virgo" (18px) · H6 "Libra" (18px) · H6 "Scorpio" (18px) · H6 "Sagittarius" (18px) · H6 "Capricorn" (18px) · H6 "Aquarius" (18px) · H6 "Pisces" (18px) · H4 "NEXT SECTION" (12px) · H1 "rising sign" (18px) · H4 "ALL SECTIONS" (12px) · H4 "what is astrology?" (12px) · H4 "natal chart" (12px) · H4 "zodiac sun signs" (12px) · H4 "rising sign" (12px) · H4 "houses" (12px) · H4 "house systems" (12px) · H4 "aspects" (12px) · H4 "transits & orbs" (12px) · H4 "Natal Chart" (12px) · H4 "Learn Astrology" (12px) · H4 "About" (12px) · H4 "FAQ" (12px) · H4 "Shop" (12px) · H4 "Contact" (12px) · H4 "Privacy" (12px) · H4 "Jobs" (12px) · H4 "Team" (12px) · H4 "Haskell" (12px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H3 "Co – Star" (23px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H4 "Natal chart" (12px) · H4 "Learn Astrology" (12px) · H4 "Shop" (12px)

> At their core, Aries do things their own way. They are unafraid of conflict, highly competitive, and honest. They throw themselves at the world eagerly and without fear.

> Aries are driven by a desire to prove themselves and their strength. They have high energy, and are competitive and ambitious. They naturally take charge because they are good at initiating new projects. They can also be impatient, but are naturally active and don’t like to waste time.

> While Aries like competition, they don’t like to play games. They are highly self-aware, have strong opinions and are always ready to defend them.

> Aries are attracted to people who can keep up with them. For Aries, emotions are fleeting and they like being around people who embrace that. They are drawn to physicality, directness, and warmth. Being upfront about your intentions and desires will put an Aries at ease—it conveys that it’s safe for them to be themselves around you.

> Aries can sometimes get carried away and end up hurting people they love. They need to learn how to compromise and that strength doesn’t come from force. You may need to help them see that their first impulses are not always the right ones.

#### Taurus

*Section headings:* H1 "Taurus" (40px) · H4 "symbol" (12px) · H4 "dates" (12px) · H4 "element" (12px) · H4 "modality" (12px) · H4 "ruling planet" (12px) · H3 "Taurus traits" (24px) · H3 "Famous Tauruses" (24px) · H3 "Best careers" (24px) · H2 "About Taurus" (30px) · H3 "What is the personality of a Taurus?" (18px) · H3 "What bad traits do Taureses have?" (18px) · H2 "Taurus in Sex, Love, and Romance" (30px) · H3 "How to seduce a Taurus" (18px) · H3 "Do Tauruses fall in love fast?" (18px) · H3 "Do Tauruses hide their feelings?" (18px) · H3 "Who is a Taurus attracted to?" (18px) · H2 "Taurus in Friendship" (30px) · H3 "How bad is the temper of a Taurus?" (18px) · H3 "Who is a Taurus' best friend?" (18px) · H4 "all zodiac sun signs — 2026" (12px) · H6 "Aries" (18px) · H6 "Taurus" (18px) · H6 "Gemini" (18px) · H6 "Cancer" (18px) · H6 "Leo" (18px) · H6 "Virgo" (18px) · H6 "Libra" (18px) · H6 "Scorpio" (18px) · H6 "Sagittarius" (18px) · H6 "Capricorn" (18px) · H6 "Aquarius" (18px) · H6 "Pisces" (18px) · H4 "NEXT SECTION" (12px) · H1 "rising sign" (18px) · H4 "ALL SECTIONS" (12px) · H4 "what is astrology?" (12px) · H4 "natal chart" (12px) · H4 "zodiac sun signs" (12px) · H4 "rising sign" (12px) · H4 "houses" (12px) · H4 "house systems" (12px) · H4 "aspects" (12px) · H4 "transits & orbs" (12px) · H4 "Natal Chart" (12px) · H4 "Learn Astrology" (12px) · H4 "About" (12px) · H4 "FAQ" (12px) · H4 "Shop" (12px) · H4 "Contact" (12px) · H4 "Privacy" (12px) · H4 "Jobs" (12px) · H4 "Team" (12px) · H4 "Haskell" (12px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H3 "Co – Star" (23px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H4 "Natal chart" (12px) · H4 "Learn Astrology" (12px) · H4 "Shop" (12px)

> Tauruses are the human equivalent of moss. A handmade wooden chair. They are normally satisfied with the way things are. They embody stability. Sitting in a patch of grass admiring the breeze. When everything else seems to be falling apart, Tauruses are a rock of dependability in an oasis of calm.  Practical knowledge and experience is their modus operandi.

> Tauruses are oriented around the physical world. They tend to be grounded and logical. They love routine and they’re committed to their own comfort. They like to be in control. They’re patient and steady, and their materialism is an extension of their pursuit of stability.

> Tauruses have a regal quality about them. They are graceful and diligent laborers. They can be stubborn, bull-headed, and set in their ways, but they are also great listeners and very dependable.

> Tauruses can absolutely go on forever. They are tireless machines. And no matter what someone throws at them, they will inevitably overcome their obstacles because they’ve already prepared for every contingency. They are the hand-built truck that will never break down.

> Some of Tauruses' bad traits have to do with their materialistic tendencies. Sometimes they are overly determined to achieve material success. They are not immune to greed. They can be apathetic to the needs of others if they are motivated to achieve their own goals.

#### Gemini

*Section headings:* H1 "Gemini" (40px) · H4 "symbol" (12px) · H4 "dates" (12px) · H4 "element" (12px) · H4 "modality" (12px) · H4 "ruling planet" (12px) · H3 "Gemini traits" (24px) · H3 "Famous Geminis" (24px) · H3 "Best careers" (24px) · H2 "About Gemini" (30px) · H3 "What kind of person is a Gemini?" (18px) · H3 "What are a Gemini's weaknesses?" (18px) · H2 "Gemini in Sex, Love, and Romance" (30px) · H3 "How to seduce a Gemini" (18px) · H3 "Do Geminis fall in love fast?" (18px) · H3 "How do Geminis break up?" (18px) · H3 "Who is a Gemini's soulmate?" (18px) · H3 "What does it mean when Geminis say they love you?" (18px) · H2 "Gemini in Friendship" (30px) · H3 "What are Geminis like as friends?" (18px) · H3 "How do Geminis fight?" (18px) · H3 "How dangerous are Geminis?" (18px) · H4 "all zodiac sun signs — 2026" (12px) · H6 "Aries" (18px) · H6 "Taurus" (18px) · H6 "Gemini" (18px) · H6 "Cancer" (18px) · H6 "Leo" (18px) · H6 "Virgo" (18px) · H6 "Libra" (18px) · H6 "Scorpio" (18px) · H6 "Sagittarius" (18px) · H6 "Capricorn" (18px) · H6 "Aquarius" (18px) · H6 "Pisces" (18px) · H4 "NEXT SECTION" (12px) · H1 "rising sign" (18px) · H4 "ALL SECTIONS" (12px) · H4 "what is astrology?" (12px) · H4 "natal chart" (12px) · H4 "zodiac sun signs" (12px) · H4 "rising sign" (12px) · H4 "houses" (12px) · H4 "house systems" (12px) · H4 "aspects" (12px) · H4 "transits & orbs" (12px) · H4 "Natal Chart" (12px) · H4 "Learn Astrology" (12px) · H4 "About" (12px) · H4 "FAQ" (12px) · H4 "Shop" (12px) · H4 "Contact" (12px) · H4 "Privacy" (12px) · H4 "Jobs" (12px) · H4 "Team" (12px) · H4 "Haskell" (12px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H3 "Co – Star" (23px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H4 "Natal chart" (12px) · H4 "Learn Astrology" (12px) · H4 "Shop" (12px)

> Geminis are very intelligent and pick up knowledge quickly. They are perceptive, analytical, and often very funny. They have an unreserved, childlike curiosity, always asking new questions.

> Geminis have an uncanny ability to size up a person’s character in a matter of seconds, even if they only just met them. If someone’s bluffing, they’ll be the first to notice. They are great communicators because they tend to be very responsive and sensitive listeners.

> Geminis are versatile, comfortable being both introverts and extroverts. They are quick to adapt to the energy of a room–they can be the life of the party or a complete wallflower. Geminis know how to bring dissimilar people together and make them get along.

> Geminis are afraid of being alone. This is why they tend to have large social circles and always have a companion. They’re afraid of being trapped in their own minds. It’s not that Geminis aren’t creative or intelligent, it’s that they’re afraid of the power of their own imagination. They’re afraid of what they’ll find once they finally find themselves.

> A Gemini mind is an endless race track. They’re constantly scanning under the surface of their current reality for something that they haven’t seen before.

#### Cancer

*Section headings:* H1 "Cancer" (40px) · H4 "symbol" (12px) · H4 "dates" (12px) · H4 "element" (12px) · H4 "modality" (12px) · H4 "ruling planet" (12px) · H3 "Cancer traits" (24px) · H3 "Famous Cancers" (24px) · H3 "Best careers" (24px) · H2 "About Cancer" (30px) · H3 "What is the personality of a Cancer?" (18px) · H3 "What are Cancers attracted to?" (18px) · H2 "Cancer in Sex, Love, and Romance" (30px) · H3 "How to seduce a Cancer" (18px) · H3 "Do Cancers fall in love easily?" (18px) · H3 "Do Cancers flirt?" (18px) · H3 "Do Cancers go back to their exes?" (18px) · H3 "Do Cancers like to cuddle?" (18px) · H3 "What are Cancers like in relationships?" (18px) · H2 "Cancer in Friendship" (30px) · H3 "Are Cancers stubborn?" (18px) · H3 "Are Cancers controlling?" (18px) · H3 "Who is a Cancer's soulmate?" (18px) · H4 "all zodiac sun signs — 2026" (12px) · H6 "Aries" (18px) · H6 "Taurus" (18px) · H6 "Gemini" (18px) · H6 "Cancer" (18px) · H6 "Leo" (18px) · H6 "Virgo" (18px) · H6 "Libra" (18px) · H6 "Scorpio" (18px) · H6 "Sagittarius" (18px) · H6 "Capricorn" (18px) · H6 "Aquarius" (18px) · H6 "Pisces" (18px) · H4 "NEXT SECTION" (12px) · H1 "rising sign" (18px) · H4 "ALL SECTIONS" (12px) · H4 "what is astrology?" (12px) · H4 "natal chart" (12px) · H4 "zodiac sun signs" (12px) · H4 "rising sign" (12px) · H4 "houses" (12px) · H4 "house systems" (12px) · H4 "aspects" (12px) · H4 "transits & orbs" (12px) · H4 "Natal Chart" (12px) · H4 "Learn Astrology" (12px) · H4 "About" (12px) · H4 "FAQ" (12px) · H4 "Shop" (12px) · H4 "Contact" (12px) · H4 "Privacy" (12px) · H4 "Jobs" (12px) · H4 "Team" (12px) · H4 "Haskell" (12px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H3 "Co – Star" (23px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H4 "Natal chart" (12px) · H4 "Learn Astrology" (12px) · H4 "Shop" (12px)

> A Cancer’s personality is like wading chest deep in a lake of warm water. It feels sparkling and cool while you're in the shallow end, but you know that if you were to dive in, it would feel warm.

> The self-awareness of a Cancer is like the tides–constantly moving in and out of focus. Their personalities are layered. Cancers have many moods, some of which are contradictory, but they also have a deep, core self that persists.

> Their emotions are like an exposed nerve. Cancers can feel everything. They’re like a tuning fork that vibrates at the slightest provocation. They tend to carry deep grudges because they can’t forget the emotional sting of even a slight.

> Grab their hand while you’re walking together down the street. Make sure to clutch it gently but firmly like you’re holding on to a baby bird.

> Take them to the home you grew up in. Play sad music. While you lay on the bed together, look at photos of your family members and talk about your childhoods.

#### Leo

*Section headings:* H1 "Leo" (40px) · H4 "symbol" (12px) · H4 "dates" (12px) · H4 "element" (12px) · H4 "modality" (12px) · H4 "ruling planet" (12px) · H3 "Leo traits" (24px) · H3 "Famous Leos" (24px) · H3 "Best careers" (24px) · H2 "About Leo" (30px) · H3 "What is the personality of a Leo?" (18px) · H3 "What are a Leo's weaknesses?" (18px) · H3 "What do Leos hate the most?" (18px) · H2 "Leo in Sex, Love, and Romance" (30px) · H3 "How to seduce a Leo" (18px) · H3 "What are Leos attracted to?" (18px) · H3 "Who is a Leo's soulmate?" (18px) · H3 "Are Leos good kissers?" (18px) · H2 "Leo in Friendship" (30px) · H3 "What are Leos like as friends?" (18px) · H3 "Why are Leos so lonely?" (18px) · H4 "all zodiac sun signs — 2026" (12px) · H6 "Aries" (18px) · H6 "Taurus" (18px) · H6 "Gemini" (18px) · H6 "Cancer" (18px) · H6 "Leo" (18px) · H6 "Virgo" (18px) · H6 "Libra" (18px) · H6 "Scorpio" (18px) · H6 "Sagittarius" (18px) · H6 "Capricorn" (18px) · H6 "Aquarius" (18px) · H6 "Pisces" (18px) · H4 "NEXT SECTION" (12px) · H1 "rising sign" (18px) · H4 "ALL SECTIONS" (12px) · H4 "what is astrology?" (12px) · H4 "natal chart" (12px) · H4 "zodiac sun signs" (12px) · H4 "rising sign" (12px) · H4 "houses" (12px) · H4 "house systems" (12px) · H4 "aspects" (12px) · H4 "transits & orbs" (12px) · H4 "Natal Chart" (12px) · H4 "Learn Astrology" (12px) · H4 "About" (12px) · H4 "FAQ" (12px) · H4 "Shop" (12px) · H4 "Contact" (12px) · H4 "Privacy" (12px) · H4 "Jobs" (12px) · H4 "Team" (12px) · H4 "Haskell" (12px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H3 "Co – Star" (23px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H4 "Natal chart" (12px) · H4 "Learn Astrology" (12px) · H4 "Shop" (12px)

> Leos are bold, warm, and loving. They are also the ultimate performers. They can dazzle with the theatrical flair of a Broadway star and the charisma of a politician. They are captivating personalities. No matter how quickly they’ve just been introduced to a topic, they can speak eloquently about almost anything because they have such a way with words.

> Leos inject ambition into everything they do. They are ruled by the heart. Their actions are natural and effortless because they are brash and confident and trust their instincts.

> Leos have an unrelenting appetite for growth that is easily satiated by the praise of others. When they are hurting, it shows. They will use their anger as a protective wall to shield their vulnerabilities. They want to be perceived as unbreakable because they are scared of admitting vulnerability, needing things from other people, or being incomplete.

> A Leo's bad sides appear when their admirable character traits cross over into excess. They can be perceived as overbearing, but this is due to their hyper-presence and warmth.

> Leos have a reputation for bragging a lot. They see bragging as sharing. Sharing their accomplishments with others makes Leos feel connected, and they expect the same in return from their friends. They want to be celebrated, but they are equally happy to celebrate you.

#### Virgo

*Section headings:* H1 "Virgo" (40px) · H4 "symbol" (12px) · H4 "dates" (12px) · H4 "element" (12px) · H4 "modality" (12px) · H4 "ruling planet" (12px) · H3 "Virgo traits" (24px) · H3 "Famous Virgos" (24px) · H3 "Best careers" (24px) · H2 "About Virgo" (30px) · H3 "What is the personality of a Virgo?" (18px) · H3 "What makes Virgos happy?" (18px) · H3 "What type of person is a Virgo?" (18px) · H2 "Virgo in Sex, Love, and Romance" (30px) · H3 "How to seduce a Virgo" (18px) · H3 "Are Virgos pretty?" (18px) · H3 "How do Virgos fall in love?" (18px) · H3 "Who are Virgos attracted to?" (18px) · H3 "Why are Virgos' expectations so high?" (18px) · H2 "Virgo in Friendship" (30px) · H3 "Who is a Virgo's enemy?" (18px) · H3 "What are Virgos like as friends?" (18px) · H4 "all zodiac sun signs — 2026" (12px) · H6 "Aries" (18px) · H6 "Taurus" (18px) · H6 "Gemini" (18px) · H6 "Cancer" (18px) · H6 "Leo" (18px) · H6 "Virgo" (18px) · H6 "Libra" (18px) · H6 "Scorpio" (18px) · H6 "Sagittarius" (18px) · H6 "Capricorn" (18px) · H6 "Aquarius" (18px) · H6 "Pisces" (18px) · H4 "NEXT SECTION" (12px) · H1 "rising sign" (18px) · H4 "ALL SECTIONS" (12px) · H4 "what is astrology?" (12px) · H4 "natal chart" (12px) · H4 "zodiac sun signs" (12px) · H4 "rising sign" (12px) · H4 "houses" (12px) · H4 "house systems" (12px) · H4 "aspects" (12px) · H4 "transits & orbs" (12px) · H4 "Natal Chart" (12px) · H4 "Learn Astrology" (12px) · H4 "About" (12px) · H4 "FAQ" (12px) · H4 "Shop" (12px) · H4 "Contact" (12px) · H4 "Privacy" (12px) · H4 "Jobs" (12px) · H4 "Team" (12px) · H4 "Haskell" (12px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H3 "Co – Star" (23px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H4 "Natal chart" (12px) · H4 "Learn Astrology" (12px) · H4 "Shop" (12px)

> Virgos are known for being perfectionists. They are known for their attention to detail, which helps them find patterns where there are none. At times, Virgos can be finicky and critical to a fault.

> To be happy, Virgos need to feel like they’re being useful. They feel productive by contributing to something larger than themselves. This is how they derive self-worth–by feeling needed.

> Virgos need a sense of purpose and achievement. They love setting goals and checking things off their to-do lists. What makes them happy is the feeling that they’re making an impact, or at least trying to.

> Virgos are generally very modest. They want to feel acknowledged for their contributions, but they don’t need grandiose gestures of appreciation to feel valuable. They are little geniuses. They notice the details. Virgo knows when their toothbrush has been moved even a centimeter.

> Virgos are insecure about the fact that they’re not perfect. They’re aware that their actions have consequences, and that they can, at times, be responsible for their own suffering. This is why you’ll often hear them saying things like “It’s my fault,” and “I did this to myself.

#### Libra

*Section headings:* H1 "Libra" (40px) · H4 "symbol" (12px) · H4 "dates" (12px) · H4 "element" (12px) · H4 "modality" (12px) · H4 "ruling planet" (12px) · H3 "Libra traits" (24px) · H3 "Famous Libras" (24px) · H3 "Best careers" (24px) · H2 "About Libra" (30px) · H3 "What is the personality of a Libra?" (18px) · H3 "What are a Libra's weaknesses?" (18px) · H3 "What are Libras afraid of?" (18px) · H3 "Why are Libras so angry?" (18px) · H3 "Do Libras get bored easily?" (18px) · H2 "Libra in Sex, Love, and Romance" (30px) · H3 "How to seduce a Libra" (18px) · H3 "Why are Libras so beautiful?" (18px) · H3 "Who is a Libra's soulmate?" (18px) · H2 "Libra in Friendship" (30px) · H3 "What sign does Libra hate?" (18px) · H3 "What is Libra like as a friend?" (18px) · H4 "all zodiac sun signs — 2026" (12px) · H6 "Aries" (18px) · H6 "Taurus" (18px) · H6 "Gemini" (18px) · H6 "Cancer" (18px) · H6 "Leo" (18px) · H6 "Virgo" (18px) · H6 "Libra" (18px) · H6 "Scorpio" (18px) · H6 "Sagittarius" (18px) · H6 "Capricorn" (18px) · H6 "Aquarius" (18px) · H6 "Pisces" (18px) · H4 "NEXT SECTION" (12px) · H1 "rising sign" (18px) · H4 "ALL SECTIONS" (12px) · H4 "what is astrology?" (12px) · H4 "natal chart" (12px) · H4 "zodiac sun signs" (12px) · H4 "rising sign" (12px) · H4 "houses" (12px) · H4 "house systems" (12px) · H4 "aspects" (12px) · H4 "transits & orbs" (12px) · H4 "Natal Chart" (12px) · H4 "Learn Astrology" (12px) · H4 "About" (12px) · H4 "FAQ" (12px) · H4 "Shop" (12px) · H4 "Contact" (12px) · H4 "Privacy" (12px) · H4 "Jobs" (12px) · H4 "Team" (12px) · H4 "Haskell" (12px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H3 "Co – Star" (23px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H4 "Natal chart" (12px) · H4 "Learn Astrology" (12px) · H4 "Shop" (12px)

> Libras are difficult to really understand because they seem so contradictory. They’re simultaneously extroverted and introverted, strategic and spontaneous, focused and intuitive. This variability makes it difficult to pin down their true character. They are an entire constellation of personalities.

> Libras are different depending on who they're around. This is because they value empathy and want to be receptive. They can be other people’s mirrors. While they have strong opinions about other people, it can take a long time for them to understand themselves.

> Libras want to be admired not for their talents but for their charm. They want to be seen as the responsible figure who can balance out the turbulent elements around them. Libras feel an intense amount of guilt and shame when they are unhappy because they know that their unhappiness affects everyone around them.

> Libras are compassionate and empathetic people. They are willing to go out of their way to help others. They dislike conflict and avoid confrontations. These traits lead them to be manipulated by others. Libras also have a tendency to be indecisive. They are so concerned about other people's feelings that they let other people make decisions for them.

> Libras put a lot of weight on the opinions of others. Although they are secretly terrified of negative judgment, they have a hard time avoiding the spotlight. They need to be noticed in order to feel validated.

#### Scorpio

*Section headings:* H1 "Scorpio" (40px) · H4 "symbol" (12px) · H4 "dates" (12px) · H4 "element" (12px) · H4 "modality" (12px) · H4 "ruling planet" (12px) · H3 "Scorpio traits" (24px) · H3 "Famous Scorpios" (24px) · H3 "Best careers" (24px) · H2 "About Scorpio" (30px) · H3 "What is the personality of a Scorpio?" (18px) · H3 "What are Scorpios afraid of?" (18px) · H3 "What is a Scorpio's favorite color?" (18px) · H2 "Scorpio in Sex, Love, and Romance" (30px) · H3 "How to seduce a Scorpio" (18px) · H3 "Do Scorpios fall in love quickly?" (18px) · H3 "How do Scorpios flirt?" (18px) · H3 "What are Scorpios attracted to?" (18px) · H3 "How do you know a Scorpio likes you?" (18px) · H2 "Scorpio in Friendship" (30px) · H3 "What makes Scorpios happy?" (18px) · H3 "Are Scorpios good friends?" (18px) · H4 "all zodiac sun signs — 2026" (12px) · H6 "Aries" (18px) · H6 "Taurus" (18px) · H6 "Gemini" (18px) · H6 "Cancer" (18px) · H6 "Leo" (18px) · H6 "Virgo" (18px) · H6 "Libra" (18px) · H6 "Scorpio" (18px) · H6 "Sagittarius" (18px) · H6 "Capricorn" (18px) · H6 "Aquarius" (18px) · H6 "Pisces" (18px) · H4 "NEXT SECTION" (12px) · H1 "rising sign" (18px) · H4 "ALL SECTIONS" (12px) · H4 "what is astrology?" (12px) · H4 "natal chart" (12px) · H4 "zodiac sun signs" (12px) · H4 "rising sign" (12px) · H4 "houses" (12px) · H4 "house systems" (12px) · H4 "aspects" (12px) · H4 "transits & orbs" (12px) · H4 "Natal Chart" (12px) · H4 "Learn Astrology" (12px) · H4 "About" (12px) · H4 "FAQ" (12px) · H4 "Shop" (12px) · H4 "Contact" (12px) · H4 "Privacy" (12px) · H4 "Jobs" (12px) · H4 "Team" (12px) · H4 "Haskell" (12px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H3 "Co – Star" (23px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H4 "Natal chart" (12px) · H4 "Learn Astrology" (12px) · H4 "Shop" (12px)

> A Scorpio's personality is a chasm of infinite complexity (or at least how they project themselves). They are difficult people to get to know because they are psychological trap doors.

> Scorpios aren’t afraid of most things other people fear. Not darkness. Not pain. Not death. They confront these truths head on.

> Instead of instilling fear, this acknowledgement of darkness is the whetstone that hones their appreciation for life. Scorpios teeter on the fine edge of the unknowable. Life is more bearable that way.

> Scorpios do fear vulnerability because they are scared of being known. Darkness can be a hiding place. Pain can be an excuse not to trust. When they open up, it gives other people power over them, and Scorpios need to be in control. Control–over themselves and others–is an illusion to make them feel secure in an otherwise uncertain world.

> Wear an outfit that makes you look innocent. Pair it with slightly smudged eyeliner so they can tell you’re a little unhinged under the surface.

#### Sagittarius

*Section headings:* H1 "Sagittarius" (40px) · H4 "symbol" (12px) · H4 "dates" (12px) · H4 "element" (12px) · H4 "modality" (12px) · H4 "ruling planet" (12px) · H3 "Sagittarius traits" (24px) · H3 "Famous Sagittarians" (24px) · H3 "Best careers" (24px) · H2 "About Sagittarius" (30px) · H3 "What is the personality of a Sagittarius?" (18px) · H3 "What are a Sagittarian's weaknesses?" (18px) · H3 "Why is Sagittarius so special?" (18px) · H2 "Sagittarius in Sex, Love, and Romance" (30px) · H3 "How to seduce a Sagittarius" (18px) · H3 "Do Sagittarians fall in love quickly?" (18px) · H3 "What do Sagittarians find attractive?" (18px) · H3 "Why are Sagittarians single?" (18px) · H2 "Sagittarius in Friendship" (30px) · H3 "Are Sagittarians loyal?" (18px) · H3 "Who is the enemy of Sagittarians?" (18px) · H4 "all zodiac sun signs — 2026" (12px) · H6 "Aries" (18px) · H6 "Taurus" (18px) · H6 "Gemini" (18px) · H6 "Cancer" (18px) · H6 "Leo" (18px) · H6 "Virgo" (18px) · H6 "Libra" (18px) · H6 "Scorpio" (18px) · H6 "Sagittarius" (18px) · H6 "Capricorn" (18px) · H6 "Aquarius" (18px) · H6 "Pisces" (18px) · H4 "NEXT SECTION" (12px) · H1 "rising sign" (18px) · H4 "ALL SECTIONS" (12px) · H4 "what is astrology?" (12px) · H4 "natal chart" (12px) · H4 "zodiac sun signs" (12px) · H4 "rising sign" (12px) · H4 "houses" (12px) · H4 "house systems" (12px) · H4 "aspects" (12px) · H4 "transits & orbs" (12px) · H4 "Natal Chart" (12px) · H4 "Learn Astrology" (12px) · H4 "About" (12px) · H4 "FAQ" (12px) · H4 "Shop" (12px) · H4 "Contact" (12px) · H4 "Privacy" (12px) · H4 "Jobs" (12px) · H4 "Team" (12px) · H4 "Haskell" (12px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H3 "Co – Star" (23px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H4 "Natal chart" (12px) · H4 "Learn Astrology" (12px) · H4 "Shop" (12px)

> On an unbounded quest to discover the whole of the universe inside of themselves, Sagittarians are unshackled from any particular worldly attachment. They are reckless in their pursuit of what they want, and often end up doing and experiencing things that defy conceptions of the possible.

> Sagittarians are explorers. They are both the fearless adventurers and the jaded critics. They understand that knowledge comes in two forms: the shallow, disposable kind that comes from external sources, and the kind that comes from within. Sagittarians know that external knowledge can be easily gained while internal knowledge is exponentially deeper and more powerful.

> Sagittarians can be overly aspirational. They want to believe so intensely that they can transcend the limitations of reality that it’s hard for them to accept life's simple joys. Sagittarians can be so focused on achieving their goals that they don’t stop to appreciate the small victories along the way. At times, their high standards make them seem dismissive and arrogant.

> Sagittarians don’t believe in playing it safe. They are always looking for the next great breakthrough, and almost never look back. This tendency to abandon things before they even get started often leaves them feeling like they never quite get anything done.

> Share with them your personal philosophy: that the world would be a much better place if everyone learned to laugh a little more and cry a little less.

#### Capricorn

*Section headings:* H1 "Capricorn" (40px) · H4 "symbol" (12px) · H4 "dates" (12px) · H4 "element" (12px) · H4 "modality" (12px) · H4 "ruling planet" (12px) · H3 "Capricorn traits" (24px) · H3 "Famous Capricorns" (24px) · H3 "Best careers" (24px) · H2 "About Capricorn" (30px) · H3 "Do Capricorns like attention?" (18px) · H3 "What kind of person is a Capricorn?" (18px) · H2 "Capricorn in Sex, Love, and Romance" (30px) · H3 "How to seduce a Capricorn" (18px) · H3 "Are Capricorns good in bed?" (18px) · H3 "Do Capricorns fall in love easily?" (18px) · H3 "What do Capricorns find attractive?" (18px) · H2 "Capricorn in Friendship" (30px) · H3 "What are Capricorns like as friends?" (18px) · H3 "Are Capricorns loyal?" (18px) · H4 "all zodiac sun signs — 2026" (12px) · H6 "Aries" (18px) · H6 "Taurus" (18px) · H6 "Gemini" (18px) · H6 "Cancer" (18px) · H6 "Leo" (18px) · H6 "Virgo" (18px) · H6 "Libra" (18px) · H6 "Scorpio" (18px) · H6 "Sagittarius" (18px) · H6 "Capricorn" (18px) · H6 "Aquarius" (18px) · H6 "Pisces" (18px) · H4 "NEXT SECTION" (12px) · H1 "rising sign" (18px) · H4 "ALL SECTIONS" (12px) · H4 "what is astrology?" (12px) · H4 "natal chart" (12px) · H4 "zodiac sun signs" (12px) · H4 "rising sign" (12px) · H4 "houses" (12px) · H4 "house systems" (12px) · H4 "aspects" (12px) · H4 "transits & orbs" (12px) · H4 "Natal Chart" (12px) · H4 "Learn Astrology" (12px) · H4 "About" (12px) · H4 "FAQ" (12px) · H4 "Shop" (12px) · H4 "Contact" (12px) · H4 "Privacy" (12px) · H4 "Jobs" (12px) · H4 "Team" (12px) · H4 "Haskell" (12px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H3 "Co – Star" (23px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H4 "Natal chart" (12px) · H4 "Learn Astrology" (12px) · H4 "Shop" (12px)

> Capricorns are constantly competing with themselves. They do want praise, though. Praise is a simple acknowledgment of a job well done. Praise is a pat on the back. They use this as validation to compensate for general feelings of incompetence and inferiority.

> Capricorns are masters of discipline. The wringing of the hands, the constant reminders, the exacting structure, the ever-increasing goals, the tidal wave of self-criticism that lasts forever. They are the ultimate perfectionists. They can be so absorbed in their own internal monologue that it becomes impossible to get them to look away from themselves. Capricorns are often called “workaholics.”

> It takes a Capricorn a while to develop a crush. You’ll probably have to become their best friend and drop subtle hints slowly over the years until one day they realize that they were in love with you all along.

> Capricorns try hard to be good at whatever they do. This can be dispassionate, maybe mechanical. They may view sex as a math equation. Slightly disconnected from carnal undercurrents, but generally responsive to criticism.

> They might not express their affections overtly, but Capricorns are very sentimental. They value family, tradition, and stability. They want to build something real.

#### Aquarius

*Section headings:* H1 "Aquarius" (40px) · H4 "symbol" (12px) · H4 "dates" (12px) · H4 "element" (12px) · H4 "modality" (12px) · H4 "ruling planet" (12px) · H3 "Aquarius traits" (24px) · H3 "Famous Aquarians" (24px) · H3 "Best careers" (24px) · H2 "About Aquarius" (30px) · H3 "What kind of person is an Aquarius?" (18px) · H2 "Aquarius in Sex, Love, and Romance" (30px) · H3 "How to seduce an Aquarius" (18px) · H3 "Are Aquarians hard to date?" (18px) · H3 "How do Aquarians fall in love?" (18px) · H3 "How do Aquarians flirt?" (18px) · H2 "Aquarius in Friendship" (30px) · H3 "Are Aquarians loyal?" (18px) · H3 "What makes Aquarians angry?" (18px) · H4 "all zodiac sun signs — 2026" (12px) · H6 "Aries" (18px) · H6 "Taurus" (18px) · H6 "Gemini" (18px) · H6 "Cancer" (18px) · H6 "Leo" (18px) · H6 "Virgo" (18px) · H6 "Libra" (18px) · H6 "Scorpio" (18px) · H6 "Sagittarius" (18px) · H6 "Capricorn" (18px) · H6 "Aquarius" (18px) · H6 "Pisces" (18px) · H4 "NEXT SECTION" (12px) · H1 "rising sign" (18px) · H4 "ALL SECTIONS" (12px) · H4 "what is astrology?" (12px) · H4 "natal chart" (12px) · H4 "zodiac sun signs" (12px) · H4 "rising sign" (12px) · H4 "houses" (12px) · H4 "house systems" (12px) · H4 "aspects" (12px) · H4 "transits & orbs" (12px) · H4 "Natal Chart" (12px) · H4 "Learn Astrology" (12px) · H4 "About" (12px) · H4 "FAQ" (12px) · H4 "Shop" (12px) · H4 "Contact" (12px) · H4 "Privacy" (12px) · H4 "Jobs" (12px) · H4 "Team" (12px) · H4 "Haskell" (12px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H3 "Co – Star" (23px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H4 "Natal chart" (12px) · H4 "Learn Astrology" (12px) · H4 "Shop" (12px)

> Walk around with a blasé air, as if the world is just happening around you without your permission. Maybe get a weird haircut.

> Stay up until 6:00 AM talking about “the system” and your shared hatred of it, without ever getting specific about what you actually mean.

> Aquarians are lofty philosophers evaluating the dating pool from their perch on a mountain top. Everything they know about love they’ve learned from the many books they’ve read. Love to them is just a practical theory. A philosophical musing. A meshing of minds. No head rush. No warm blood needed. It’s a science. It’s chemistry. It’s a psychological phenomenon.

> Aquarians are attracted to intelligence. Inspiration is a romantic spark for them. Sharing the same sense of humor is the same thing as a connection. They aren’t necessarily attracted to people who share their interests, but they are drawn to people with niche pursuits that they don’t fully understand.

> Aquarians make very good acquaintances. They are friendly people, but their enigmatic nature makes them difficult to get close to. You can know an Aquarius for years and still feel like you don’t know anything about their personal lives. When you ask them about themselves, they talk about the impending environmental catastrophe, or repeat facts from the last documentary they watched.

#### Pisces

*Section headings:* H1 "Pisces" (40px) · H4 "symbol" (12px) · H4 "dates" (12px) · H4 "element" (12px) · H4 "modality" (12px) · H4 "ruling planet" (12px) · H3 "Pisces traits" (24px) · H3 "Famous Pisces" (24px) · H3 "Best careers" (24px) · H2 "About Pisces" (30px) · H3 "Is Pisces a good sign?" (18px) · H3 "What is the personality of a Pisces?" (18px) · H3 "What are Pisces weaknesses?" (18px) · H2 "Pisces in Sex, Love, and Romance" (30px) · H3 "How to seduce a Pisces" (18px) · H3 "Who is attracted to Pisces?" (18px) · H3 "Who is a Pisces's soulmate?" (18px) · H2 "Pisces in Friendship" (30px) · H3 "Do Pisces make friends easily?" (18px) · H3 "Are Pisces loyal?" (18px) · H3 "What makes a Pisces angry?" (18px) · H3 "What makes a Pisces happy?" (18px) · H4 "all zodiac sun signs — 2026" (12px) · H6 "Aries" (18px) · H6 "Taurus" (18px) · H6 "Gemini" (18px) · H6 "Cancer" (18px) · H6 "Leo" (18px) · H6 "Virgo" (18px) · H6 "Libra" (18px) · H6 "Scorpio" (18px) · H6 "Sagittarius" (18px) · H6 "Capricorn" (18px) · H6 "Aquarius" (18px) · H6 "Pisces" (18px) · H4 "NEXT SECTION" (12px) · H1 "rising sign" (18px) · H4 "ALL SECTIONS" (12px) · H4 "what is astrology?" (12px) · H4 "natal chart" (12px) · H4 "zodiac sun signs" (12px) · H4 "rising sign" (12px) · H4 "houses" (12px) · H4 "house systems" (12px) · H4 "aspects" (12px) · H4 "transits & orbs" (12px) · H4 "Natal Chart" (12px) · H4 "Learn Astrology" (12px) · H4 "About" (12px) · H4 "FAQ" (12px) · H4 "Shop" (12px) · H4 "Contact" (12px) · H4 "Privacy" (12px) · H4 "Jobs" (12px) · H4 "Team" (12px) · H4 "Haskell" (12px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H3 "Co – Star" (23px) · H4 "Download iOS" (12px) · H4 "Download Android" (12px) · H4 "Natal chart" (12px) · H4 "Learn Astrology" (12px) · H4 "Shop" (12px)

> If you're asking this question, you’re probably a Pisces who is insecure. If you don’t feel valued, it’s not because being a Pisces is bad, but because society as a whole generally undervalues soft skills like intuition and sensitivity. Your challenge is to start viewing these things as talents instead of impediments.

> Describing a Pisces’ personality can be difficult because Pisces tend to evade distinction. Their behavior changes significantly based on who they’re around. Pisces are just permeable membranes that pensively let things flow through them. They are cerebral sea sponges. They are boundless, diluting themselves with larger personalities to avoid having to form coherent identities.

> Most of the qualities usually associated with Pisces (dreaminess, emotionality, imagination) are internal processes that are difficult to observe from the outside. Pisces are primarily inward-facing. They are not self-absorbed, but they are absorbed in themselves.

> Ultimately, a Pisces wants to dissolve. To wrest themselves of a physical form and diffuse into everything they touch as love. To exist in the gossamer liminal layer that hangs just barely above the material. To live their life like a romantic poem. To understand that reality and fantasy are neighbors on the same infinite plane.

> Bring a copy of a classic romantic novel to a park that they frequent. Wear a little musk or patchouli. Put a wildflower behind your ear. When you notice them looking, meet their gaze. Stare deeply, but not creepily.

## 2. Planetary, house and aspect meanings

### 2.1 Planets

```
What do the planets stand for in astrology?
Typical horoscopes are written only to a person’s sun sign. But that’s only one part of your astrological chart. It doesn’t take into account the moon and the other planets in the solar system, each of which represents a different kind of energy:
☉  Sun: ego, identity, and role in life
☽  Moon: emotions, moods, and feelings
☿  Mercury: how you communicate, talk, think, and process information
♀  Venus: how and what you love
♂  Mars: sex and aggression
♃  Jupiter: growth, expansion, progress, and philosophy
♄  Saturn: responsibility, restrictions, limits, boundaries, fears, and self-discipline
♅  Uranus: innovation, progression, rebellion, and change
♆  Neptune: dreams, imagination, and the unconscious
♇  Pluto: power, intensity, obsession, control, and transformation
```

### 2.2 Houses

```
What do all the houses stand for in astrology?
Beginning from the sign that was rising from the east when and where you were born, the sky is divided into 12 sections, which symbolize areas of your life. These also map to the signs.
These also map to the signs.
1st house: Self-image
2nd house: Your personal resources
3rd house: What you know
4th house: Home life
5th house: Pleasure & creativity
6th house: Productivity
7th house: Significant relationships
8th house: Beginnings and endings
9th house: Open-mindedness
10th house: How people see you
11th house: Friends & acquaintances
12th house: Unconscious
```

### 2.3 Aspects

```
What are aspects?
Conjunction (0°): transformation
Opposition (180°): conflict and challenges
Square (90°): unlucky accidents
Semi-Square (45°): irritation and obstacles
Sesqui-Quadrate (135°): frustrations and delays
Trine (120°): acceleration
Sextile (60°): opportunity
Semi-Sextile (30°): luck
Quincunx (a.k.a. inconjunct)(150°): change and separation
```

## 3. FAQ — full Q&A

**136 question headings.** Structure: 5 top-level sections — *The app* ·
*Ask the stars* · *The company* · *Astrology* · *Shop* — each with H3/H4 questions and prose answers.

- H4 **About the app** (12px)
- H4 **Ask the stars** (12px)
- H4 **About the company** (12px)
- H4 **About astrology** (12px)
- H4 **About the shop** (12px)
- H3 **What is Co–Star?** (23px)
- H3 **How do I use the Co–Star app?** (23px)
- H3 **How does it work?** (23px)
- H3 **How does Co–Star utilize user data?** (23px)
- H3 **Does Co–Star sell user data?** (23px)
- H3 **How does Co–Star make money?** (23px)
- H3 **Where do I find the reading I paid for?** (23px)
- H3 **How do I delete my account?** (23px)
- H3 **Can I suggest features?** (23px)
- H3 **How can I contact you?** (23px)
- H3 **What is this?** (23px)
- H3 **Why did Co–Star build this now?** (23px)
- H3 **How do I ask a question?** (23px)
- H3 **What can I ask?** (23px)
- H3 **What does my answer mean? Where do the answers come from?** (23px)
- H3 **My question did not produce an answer, what does that mean?** (23px)
- H3 **How do I get a refund for an in-app purchase?** (23px)
- H3 **Who is the Co–Star CEO?** (23px)
- H3 **Do astrologers work at Co–Star?** (23px)
- H3 **How do I apply for a job at Co–Star?** (23px)
- H3 **Is Co–Star Astrology Society affiliated with CoStar Commercial Real Estate?** (23px)
- H3 **How do I submit a media inquiry?** (23px)
- H3 **What is astrology?** (23px)
- H3 **What's a natal chart?** (23px)
- H4 **Cast your chart →** (12px)
- H3 **What are aspects?** (23px)
- H3 **What do the planets stand for in astrology?** (23px)
- H3 **What do all the houses stand for in astrology?** (23px)
- H3 **What's the relationship between houses, planets, and signs?** (23px)
- H3 **Are all the houses equally important?** (23px)
- H3 **Are some houses better than others?** (23px)
- H3 **What method does Co–Star use to determine birth chart placements?** (23px)
- H3 **What is a cusp?** (23px)
- H3 **What is a house ruler?** (23px)
- H3 **What does it mean that a sign is intercepted by a house?** (23px)
- H3 **Does Co–Star use the tropical or the sidereal zodiac?** (23px)
- H3 **How popular is astrology?** (23px)
- H3 **No returns** (23px)
- H3 **Free Shipping within the US** (23px)
- H3 **International Shipping** (23px)
- H3 **Anything else?** (23px)
- H3 **“Download Co – Star right now.”** (23px)
- H4 **Bustle** (11px)
- H3 **“Wildly popular.”** (23px)
- H4 **New York Times** (11px)
- H3 **“Minimalist, genderless, slick, and of-the-moment, Co–Star is currently the app to beat.”** (23px)
- H4 **Financial Times** (11px)
- H3 **“The astrology app that’s intriguing millennials everywhere.”** (23px)
- H4 **Vogue** (11px)
- H3 **“Nothing has been a more useful tool than Co–Star.”** (23px)
- H4 **Buzzfeed** (11px)
- H3 **“The perfect app for the current moment.”** (23px)
- H4 **The Verge** (11px)
- H3 **“Part self-help advice, part real-talk sound bite.”** (23px)
- H4 **Cosmo** (11px)
- H3 **“I check the Co-Star astrology app every day.”** (23px)
- H4 **Phoebe Bridgers** (11px)
- H3 **“Everyone already has the Co–Star app.”** (23px)
- H4 **New Yorker** (11px)
- H3 **“Something of a godsend.”** (23px)
- H4 **Vanity Fair** (11px)
- H3 **“The very best app.”** (23px)
- H4 **Gizmodo** (11px)
- H3 **“Good advice.”** (23px)
- H4 **New York Times** (11px)
- H3 **“Disconcertingly accurate and reflective.”** (23px)
- H4 **HuffPo** (11px)
- H3 **“Millenials ditch religion for witchcraft, astrology.”** (23px)
- H4 **Drudge Report** (11px)
- H3 **“Can feel like a free therapy session.”** (23px)
- H4 **Gizmodo** (11px)
- H3 **“Download Co – Star right now.”** (23px)
- H4 **Bustle** (11px)
- H3 **“Wildly popular.”** (23px)
- H4 **New York Times** (11px)
- H3 **“Minimalist, genderless, slick, and of-the-moment, Co–Star is currently the app to beat.”** (23px)
- H4 **Financial Times** (11px)
- H3 **“The astrology app that’s intriguing millennials everywhere.”** (23px)
- H4 **Vogue** (11px)
- H3 **“Nothing has been a more useful tool than Co–Star.”** (23px)
- H4 **Buzzfeed** (11px)
- H3 **“The perfect app for the current moment.”** (23px)
- H4 **The Verge** (11px)
- H3 **“Part self-help advice, part real-talk sound bite.”** (23px)
- H4 **Cosmo** (11px)
- H3 **“I check the Co-Star astrology app every day.”** (23px)
- H4 **Phoebe Bridgers** (11px)
- H3 **“Everyone already has the Co–Star app.”** (23px)
- H4 **New Yorker** (11px)
- H3 **“Something of a godsend.”** (23px)
- H4 **Vanity Fair** (11px)
- H3 **“The very best app.”** (23px)
- H4 **Gizmodo** (11px)
- H3 **“Good advice.”** (23px)
- H4 **New York Times** (11px)
- H3 **“Disconcertingly accurate and reflective.”** (23px)
- H4 **HuffPo** (11px)
- H3 **“Millenials ditch religion for witchcraft, astrology.”** (23px)
- H4 **Drudge Report** (11px)
- H3 **“Can feel like a free therapy session.”** (23px)
- H4 **Gizmodo** (11px)
- H3 **“Download Co – Star right now.”** (23px)
- H4 **Bustle** (11px)
- H3 **“Wildly popular.”** (23px)
- H4 **New York Times** (11px)
- H3 **“Minimalist, genderless, slick, and of-the-moment, Co–Star is currently the app to beat.”** (23px)
- H4 **Financial Times** (11px)
- H3 **“The astrology app that’s intriguing millennials everywhere.”** (23px)
- H4 **Vogue** (11px)
- H3 **“Nothing has been a more useful tool than Co–Star.”** (23px)
- H4 **Buzzfeed** (11px)
- H3 **“The perfect app for the current moment.”** (23px)
- H4 **The Verge** (11px)
- H4 **Natal Chart** (12px)
- H4 **Learn Astrology** (12px)
- H4 **About** (12px)
- H4 **FAQ** (12px)
- H4 **Shop** (12px)
- H4 **Contact** (12px)
- H4 **Privacy** (12px)
- H4 **Jobs** (12px)
- H4 **Team** (12px)
- H4 **Haskell** (12px)
- H4 **Download iOS** (12px)
- H4 **Download Android** (12px)
- H3 **Co – Star** (23px)
- H4 **Download iOS** (12px)
- H4 **Download Android** (12px)
- H4 **Natal chart** (12px)
- H4 **Learn Astrology** (12px)
- H4 **Shop** (12px)

Full answer text is in `raw/pages/faq.json` (the `textBlocks` array) and
`raw/pages5/*.txt` for the recovered routes.

## 4. Team

Team page is 14,950px — the longest on the site. Structure: a full-bleed statement, the
founder's letter (justified prose, 7em first-line indent, 500px measure), then a grid of
bordered name/role cards.

## 5. Voice — canonical lines

The lines that define the brand voice, verbatim from the live pages:

| Where | Line |
|---|---|
| Homepage hero | *"The astrology app that deciphers the mystery of human relations through NASA data and biting truth."* |
| Section eyebrow | *"WHAT IS THIS"* |
| Body | *"Astrology puts our temporary bodies in context with our universe's vastness, allowing irrationality to invade our techno-rationalist ways of living."* |
| Feature | *"Unlike the broad and vague magazine horoscopes that only use your sun sign, we use a complete picture of the sky when and where you were born to generate your full birth chart."* |
| Feature | *"Real-time insights, as the planets move"* |
| About | *"Reality is unraveling faster than we can scroll."* |
| About | *"Astrology is an exit."* |
| About | *"Where technorationalism ends, we begin."* |
| FAQ | *"There are no bad zodiac signs, only complicated dynamics."* |
| FAQ | *"do not follow the stars blindly. Astrology describes the conditions. No star can compromise the human faculty of will."* |
| App Store | *"Blame the stars."* |
| App Store | *"You're not sad, just bored."* |
| Why Haskell | *"Co–Star is built by a small team of thirty. Thirty humans… create software for 25% of young women in the US."* |

## 6. The chart-analysis grammar

The reusable data grammar behind every placement description, measured from the live sample
chart at `/natal-chart/19`. Each row is three values plus prose, at a **525px** measure:

```
┌ 525×238  analysis block
│ ├ 525×58   header row
│ │ ├ "SUN"                      ← planet      (mono caps)
│ │ ├ "SCORPIO, 19°12'33\""      ← sign + degree (mono caps)
│ │ └ "FIFTH HOUSE"              ← house       (mono caps)
│ └ 525×140  description prose
```

**The three-part key is always `PLANET · SIGN + DEGREE · HOUSE`.** 88 such elements render on a
single sample chart (11 placements + ascendant/midheaven, each with a header and prose).

### 6.1 Planet → meaning

| Glyph | Planet | Meaning |
|---|---|---|
| ☉ | **Sun** | ego, identity, and role in life |
| ☽ | **Moon** | emotions, moods, and feelings |
| ☿ | **Mercury** | how you communicate, talk, think, and process information |
| ♀ | **Venus** | how and what you love |
| ♂ | **Mars** | sex and aggression |
| ♃ | **Jupiter** | growth, expansion, progress, and philosophy |
| ♄ | **Saturn** | responsibility, restrictions, limits, boundaries, fears, and self-discipline |
| ♅ | **Uranus** | innovation, progression, rebellion, and change |
| ♆ | **Neptune** | dreams, imagination, and the unconscious |
| ♇ | **Pluto** | power, intensity, obsession, control, and transformation |
| ↑ | **Ascendant / Rising** | the "mask" you present to people |

### 6.2 House → life area

| House | Life area |
|---|---|
| 1st | Self-image |
| 2nd | Your personal resources |
| 3rd | What you know |
| 4th | Home life |
| 5th | Pleasure & creativity |
| 6th | Productivity |
| 7th | Significant relationships |
| 8th | Beginnings and endings |
| 9th | Open-mindedness |
| 10th | How people see you |
| 11th | Friends & acquaintances |
| 12th | Unconscious |

### 6.3 Aspect → angle → energy

| Aspect | Angle | Energy |
|---|---|---|
| Conjunction | 0° | transformation |
| Semi-Sextile | 30° | luck |
| Semi-Square | 45° | irritation and obstacles |
| Sextile | 60° | opportunity |
| Square | 90° | unlucky accidents |
| Trine | 120° | acceleration |
| Sesqui-Quadrate | 135° | frustrations and delays |
| Quincunx (inconjunct) | 150° | change and separation |
| Opposition | 180° | conflict and challenges |

*The app names only six of these (Conjunction, Sextile, Square, Trine, Quincunx, Opposition);*
*the full nine appear in the FAQ.*

### 6.4 Sign ruler → planet

| Sign | Ruling planet |
|---|---|
| Aries | Mars |
| Taurus | Venus |
| Gemini | Mercury |
| Cancer | the Moon |
| Leo | the Sun |
| Virgo | Mercury |
| Libra | Venus |
| Scorpio | Pluto (traditionally Mars) |
| Sagittarius | Jupiter |
| Capricorn | Saturn |
| Aquarius | Uranus (traditionally Saturn) |
| Pisces | Neptune (traditionally Jupiter) |

### 6.5 Method

- **House system: Porphyry** — *"the oldest system of quadrant style house division… uses the
  ascendant as the 1st house cusp and midheaven as the 10th."*
- **Zodiac: Tropical** (not sidereal), stated explicitly on every sign page:
  *"Note that there is an offset between Sun Sign in the Tropical and Sidereal zodiac. We use the
  Tropical zodiac."*
- **Precision:** coordinates are published to arcseconds (`19°12'33\"`).
