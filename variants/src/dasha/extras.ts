import { SIGN_NAMES } from "./systems";

type Tone = "pos" | "neg" | "warn";
export type Block =
  | { t: "pairs"; items: [string, string][] }
  | { t: "text"; title?: string; body: string }
  | { t: "rows"; title?: string; rows: { k: string; sub?: string; v?: string; tone?: Tone }[] }
  | { t: "meter"; title?: string; rows: { k: string; v: number; tone?: Tone }[] }
  | { t: "chips"; title: string; items: string[]; tone?: Tone };
export type Tab = { label: string; blocks: (sel: string) => Block[] };

/** Stable pseudo-score so a chosen period always reads the same. */
const score = (seed: string, salt: number) => {
  let h = salt * 31;
  for (const c of seed) h = (h * 33 + c.charCodeAt(0)) % 997;
  return 38 + (h % 55);
};
const meters = (seed: string, keys: string[]): Block => ({
  t: "meter",
  rows: keys.map((k, i) => {
    const v = score(seed, i + 3);
    return { k, v, tone: v > 70 ? "pos" : v < 48 ? "neg" : undefined };
  }),
});

type Planet = { nature: string; themes: string; good: string[]; care: string[]; mantra: string; day: string; gem: string };
const PLANETS: Record<string, Planet> = {
  Sun: { nature: "Authority", themes: "Status, vitality and recognition rise; the father and employers matter.", good: ["Government", "Leadership", "Health"], care: ["Ego clashes", "Heat and eyes"], mantra: "Om Suryaya Namah", day: "Sunday", gem: "Ruby" },
  Moon: { nature: "Nourishing", themes: "Home, mind and public mood; the mother and emotional life lead.", good: ["Family", "Travel by water", "Public dealings"], care: ["Mood swings", "Sleep"], mantra: "Om Chandraya Namah", day: "Monday", gem: "Pearl" },
  Mars: { nature: "Driving", themes: "Energy, property and courage; competition is close at hand.", good: ["Property", "Sport", "Engineering"], care: ["Haste", "Injury", "Conflict"], mantra: "Om Angarakaya Namah", day: "Tuesday", gem: "Red coral" },
  Mercury: { nature: "Adaptive", themes: "Trade, study and speech; contracts and short journeys multiply.", good: ["Business", "Learning", "Writing"], care: ["Nerves", "Over-thinking"], mantra: "Om Budhaya Namah", day: "Wednesday", gem: "Emerald" },
  Jupiter: { nature: "Expansive", themes: "Wisdom, teachers, children and fortune; faith widens the field.", good: ["Education", "Marriage", "Wealth"], care: ["Excess", "Weight"], mantra: "Om Gurave Namah", day: "Thursday", gem: "Yellow sapphire" },
  Venus: { nature: "Harmonising", themes: "Relationships, comfort and the arts; money flows toward pleasure.", good: ["Partnership", "Arts", "Vehicles"], care: ["Indulgence", "Kidney and sugar"], mantra: "Om Shukraya Namah", day: "Friday", gem: "Diamond" },
  Saturn: { nature: "Disciplining", themes: "Work, duty and delay; slow structures built through patience.", good: ["Long projects", "Service", "Property"], care: ["Delays", "Joints", "Isolation"], mantra: "Om Shanaye Namah", day: "Saturday", gem: "Blue sapphire" },
  Rahu: { nature: "Ambitious", themes: "Foreign ties, technology and sudden gains; appetite outruns calm.", good: ["Abroad", "Technology", "Research"], care: ["Illusion", "Anxiety"], mantra: "Om Rahave Namah", day: "Saturday", gem: "Hessonite" },
  Ketu: { nature: "Detaching", themes: "Release, insight and solitude; old attachments fall away.", good: ["Spiritual work", "Research", "Healing"], care: ["Confusion", "Sudden loss"], mantra: "Om Ketave Namah", day: "Tuesday", gem: "Cat's eye" },
};
const planet = (s: string) => PLANETS[s] ?? PLANETS.Saturn;
const AREAS = ["Career", "Relationships", "Health", "Finance", "Spirit"];

const YOGINIS: Record<string, { n: string; tone: Tone | undefined; line: string; planet: string }> = {
  mangala: { n: "Highly auspicious", tone: "pos", line: "Gentle gains, comfort and goodwill.", planet: "Moon" },
  pingala: { n: "Mixed", tone: "warn", line: "Authority and friction in turn.", planet: "Sun" },
  dhanya: { n: "Auspicious", tone: "pos", line: "Wealth, teachers and steady luck.", planet: "Jupiter" },
  bhramari: { n: "Challenging", tone: "neg", line: "Restless travel and conflict.", planet: "Mars" },
  bhadrika: { n: "Auspicious", tone: "pos", line: "Skill, trade and clear speech.", planet: "Mercury" },
  ulka: { n: "Challenging", tone: "neg", line: "Heavy duty, loss and delay.", planet: "Saturn" },
  siddha: { n: "Highly auspicious", tone: "pos", line: "Success, status and the arts.", planet: "Venus" },
  sankata: { n: "Very challenging", tone: "neg", line: "Crisis that forces change.", planet: "Rahu" },
};

const HOUSE_THEMES = ["Self and body", "Money and speech", "Effort and siblings", "Home and mother", "Children and learning", "Debt and health", "Partnership", "Change and inheritance", "Fortune and dharma", "Career and status", "Gains and friends", "Loss and release"];

const KARAKAS: [string, string, string][] = [
  ["Atmakaraka", "Saturn", "29 deg 04"],
  ["Amatyakaraka", "Moon", "22 deg 41"],
  ["Bhratrikaraka", "Venus", "18 deg 12"],
  ["Matrikaraka", "Jupiter", "15 deg 37"],
  ["Putrakaraka", "Sun", "11 deg 02"],
  ["Gnatikaraka", "Mercury", "8 deg 19"],
  ["Darakaraka", "Mars", "3 deg 46"],
];

const dashaFor = (sel: string): Block[] => {
  const p = planet(sel);
  return [
    { t: "text", title: `${sel}: ${p.nature}`, body: p.themes },
    meters(sel, AREAS),
  ];
};

export const EXTRAS: Record<string, Tab[]> = {
  vimshottari: [
    {
      label: "Balance",
      blocks: () => [
        { t: "pairs", items: [["Nakshatra", "Swati"], ["Pada", "2"], ["Lord", "Rahu"]] },
        { t: "meter", title: "Moon through nakshatra", rows: [{ k: "Elapsed at birth", v: 62 }, { k: "Dasha balance", v: 38 }] },
        { t: "text", body: "Birth fell 62 percent through Swati, so Rahu had 6 years 10 months left. The cycle then runs Jupiter, Saturn, Mercury, Ketu, Venus." },
      ],
    },
    { label: "Meaning", blocks: dashaFor },
    {
      label: "Guidance",
      blocks: (sel) => {
        const p = planet(sel);
        return [
          { t: "chips", title: "Favours", items: p.good, tone: "pos" },
          { t: "chips", title: "Take care", items: p.care, tone: "neg" },
          {
            t: "rows",
            title: "Remedies",
            rows: [
              { k: "Mantra", sub: p.mantra, v: "108x" },
              { k: "Day", sub: `Fast or give on ${p.day}` },
              { k: "Gem", sub: `${p.gem}, on advice` },
            ],
          },
        ];
      },
    },
  ],
  yogini: [
    {
      label: "Reading",
      blocks: (sel) => {
        const y = YOGINIS[sel] ?? YOGINIS.mangala;
        return [
          { t: "rows", rows: [{ k: sel.charAt(0).toUpperCase() + sel.slice(1), sub: `${y.planet}. ${y.line}`, v: y.n, tone: y.tone }] },
          meters(sel, ["Career", "Relationships", "Health", "Spirit"]),
        ];
      },
    },
    {
      label: "Sequence",
      blocks: () => [
        {
          t: "rows",
          title: "Eight yoginis, 36 years",
          rows: Object.entries(YOGINIS).map(([k, y], i) => ({ k: k.charAt(0).toUpperCase() + k.slice(1), sub: `${y.planet}, ${i + 1} year${i ? "s" : ""}`, v: y.n.split(" ")[0], tone: y.tone })),
        },
      ],
    },
    {
      label: "Birth",
      blocks: () => [
        { t: "pairs", items: [["Nakshatra", "Swati"], ["Start", "Dhanya"], ["Balance", "1y 8m"]] },
        { t: "text", title: "Applicable", body: "Yogini suits this chart: the Moon is strong and the nakshatra count lands inside the first cycle." },
      ],
    },
  ],
  ashtottari: [
    {
      label: "Reading",
      blocks: (sel) => dashaFor(sel),
    },
    {
      label: "Cycle",
      blocks: () => [
        {
          t: "meter",
          title: "Share of 108 years",
          rows: [["Sun", 6], ["Moon", 15], ["Mars", 8], ["Mercury", 17], ["Saturn", 10], ["Jupiter", 19], ["Rahu", 12], ["Venus", 21]].map(([k, y]) => ({ k: `${k}, ${y}y`, v: Math.round((Number(y) / 21) * 100) })),
        },
      ],
    },
    {
      label: "Fit",
      blocks: () => [
        { t: "pairs", items: [["Rahu from lagna lord", "5th"], ["Moon star", "Swati"], ["Seed", "Venus"]] },
        { t: "text", title: "Applicable", body: "Ashtottari applies when Rahu sits in a kendra or trikona from the lagna lord. Here Rahu is fifth, so the system fits." },
      ],
    },
  ],
  chara: [
    {
      label: "Sign",
      blocks: (sel) => [
        { t: "text", title: sel, body: `Karakamsha activation runs through ${sel}. Its lord and the signs that aspect it colour the years.` },
        { t: "chips", title: "Favourable", items: ["Career", "Study", "Travel"], tone: "pos" },
        { t: "chips", title: "Challenging", items: ["Health", "Home"], tone: "neg" },
      ],
    },
    {
      label: "Karakas",
      blocks: () => [
        { t: "rows", title: "Chara karakas", rows: KARAKAS.map(([k, p, d]) => ({ k, sub: p, v: d })) },
      ],
    },
    {
      label: "Setup",
      blocks: () => [
        { t: "pairs", items: [["Lagna", "Pisces"], ["Direction", "Backward"], ["Karakamsha", "Cancer"]] },
        { t: "text", body: "An even-sign lagna counts the dasha order backward through the zodiac. The first period is the lagna sign itself." },
      ],
    },
  ],
  narayana: [
    {
      label: "Sign",
      blocks: (sel) => [
        { t: "text", title: sel, body: `${sel} runs this period. Its antars follow the Narayana order, counted from the sign itself.` },
        meters(sel, ["Career", "Relationships", "Health", "Finance"]),
      ],
    },
    {
      label: "Setup",
      blocks: () => [
        { t: "pairs", items: [["Lagna", "Pisces"], ["Seventh", "Virgo"], ["Start", "Pisces"]] },
        { t: "text", body: "The stronger of lagna and seventh begins the order. Each sign's length is the count to its lord, forward or back by parity." },
      ],
    },
  ],
  kalachakra: [
    {
      label: "Deha and Jeeva",
      blocks: () => [
        { t: "pairs", items: [["Deha", "Sagittarius"], ["Jeeva", "Pisces"], ["Path", "Savya"]] },
        { t: "meter", title: "Pillars", rows: [{ k: "Deha, body", v: 64, tone: "pos" }, { k: "Jeeva, life force", v: 72, tone: "pos" }] },
      ],
    },
    {
      label: "Health",
      blocks: (sel) => [
        meters(sel, ["Physical", "Mental", "Spiritual"]),
        { t: "chips", title: "Watch", items: ["Digestion", "Sleep rhythm"], tone: "warn" },
      ],
    },
    {
      label: "Advice",
      blocks: (sel) => [
        { t: "text", title: sel, body: "Keep routines steady in deha periods and give time to practice in jeeva periods." },
        { t: "rows", title: "Recommendations", rows: [{ k: "Practice", sub: "Short daily pranayama" }, { k: "Charity", sub: "Weekly, on the lord's day" }] },
      ],
    },
  ],
  shoola: [
    {
      label: "Health",
      blocks: (sel) => [
        meters(sel, ["Body", "Stress", "Recovery"]),
        { t: "chips", title: "Body areas", items: ["Joints", "Digestion", "Skin"], tone: "warn" },
        { t: "text", body: `In ${sel} keep checkups regular and avoid long fasting.` },
      ],
    },
    {
      label: "Tri-murti",
      blocks: () => [
        {
          t: "rows",
          rows: [
            { k: "Brahma", sub: "Jupiter in Sagittarius", v: "Strong", tone: "pos" },
            { k: "Rudra", sub: "Mars in Scorpio", v: "Medium", tone: "warn" },
            { k: "Maheshwara", sub: "Saturn in Capricorn", v: "Strong", tone: "pos" },
          ],
        },
      ],
    },
    {
      label: "Life span",
      blocks: () => [
        { t: "pairs", items: [["Category", "Long"], ["Range", "75-100"], ["Applies", "88%"]] },
        { t: "chips", title: "Supports", items: ["Strong lagna lord", "Jupiter aspect"], tone: "pos" },
        { t: "chips", title: "Challenges", items: ["Rahu in 8th"], tone: "neg" },
      ],
    },
  ],
  drig: [
    {
      label: "Sign",
      blocks: (sel) => [
        { t: "text", title: sel, body: `${sel} aspects the signs joined to it by the chords above; periods of those signs echo this one.` },
        { t: "chips", title: "Critical antars", items: ["Cancer", "Scorpio"], tone: "neg" },
      ],
    },
    {
      label: "Maraka",
      blocks: () => [
        {
          t: "rows",
          title: "Maraka periods",
          rows: [
            { k: "Virgo", sub: "Seventh lord with Rahu", v: "Watch", tone: "warn" },
            { k: "Scorpio", sub: "Second house aspect", v: "High", tone: "neg" },
          ],
        },
      ],
    },
    {
      label: "Sthira",
      blocks: () => [
        { t: "pairs", items: [["Brahma", "Taurus"], ["Rudra", "Virgo"], ["Maheshwara", "Sagittarius"]] },
        { t: "rows", title: "Sthira karakas", rows: [{ k: "Atma", sub: "Sun" }, { k: "Body", sub: "Moon" }, { k: "Mind", sub: "Mercury" }] },
      ],
    },
  ],
  sudarshana: [
    {
      label: "Year",
      blocks: (sel) => {
        const h = Number(sel) % 12;
        return [
          { t: "text", title: `House ${h + 1}`, body: `${HOUSE_THEMES[h]} is the focus at age ${sel}, read from lagna, Moon and Sun at once.` },
          meters(sel, ["Lagna wheel", "Moon wheel", "Sun wheel"]),
        ];
      },
    },
    {
      label: "Ahead",
      blocks: (sel) => {
        const a = Number(sel);
        return [
          {
            t: "rows",
            title: "Next three years",
            rows: [1, 2, 3].map((n) => ({ k: `Age ${a + n}`, sub: HOUSE_THEMES[(a + n) % 12], v: SIGN_NAMES[(a + n + 11) % 12].slice(0, 3) })),
          },
        ];
      },
    },
  ],
  sandhi: [
    {
      label: "Volatility",
      blocks: () => [
        { t: "meter", rows: [{ k: "Overall", v: 62, tone: "warn" }, { k: "Next 6 months", v: 78, tone: "neg" }, { k: "Next 2 years", v: 41, tone: "pos" }] },
        { t: "text", body: "Junctions cluster in the next half year. Plan large commitments before or after the window, not inside it." },
      ],
    },
    {
      label: "Remedies",
      blocks: () => [
        { t: "rows", rows: [{ k: "Ketu", sub: "Mantra on Tuesdays", v: "108x" }, { k: "Mercury", sub: "Green gram on Wednesdays" }, { k: "Pause", sub: "No new contracts on the exact day" }] },
      ],
    },
    {
      label: "Calendar",
      blocks: () => [
        { t: "rows", title: "Key dates", rows: [{ k: "Antar change", sub: "Jan 2027", v: "Antar", tone: "warn" }, { k: "Antar change", sub: "Nov 2027", v: "Antar", tone: "warn" }, { k: "Maha change", sub: "Apr 2039", v: "Maha", tone: "neg" }] },
      ],
    },
  ],
};
