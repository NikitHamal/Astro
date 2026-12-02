import { PROFILES, type Profile } from "../../profiles";
import { DECK } from "../deck";

export const RASHI = ["Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"];
const RASHI_LORD = ["Mars", "Venus", "Mercury", "Moon", "Sun", "Mercury", "Venus", "Mars", "Jupiter", "Saturn", "Saturn", "Jupiter"];
const GANA = ["Deva", "Manushya", "Rakshasa"] as const;
const NADI = ["Adi", "Madhya", "Antya"] as const;
const VARNA = ["Brahmin", "Kshatriya", "Vaishya", "Shudra"] as const;
const VASHYA = ["Chatushpada", "Manava", "Jalachara", "Vanachara", "Keeta"] as const;
const RAJJU = ["Pada", "Kati", "Nabhi", "Kantha", "Siro"] as const;

const NAK_GANA = [0, 1, 2, 1, 0, 1, 0, 0, 2, 2, 1, 1, 0, 2, 0, 2, 0, 2, 2, 1, 1, 0, 2, 2, 1, 1, 0];
const NAK_YONI = [
  "Horse", "Elephant", "Sheep", "Serpent", "Serpent", "Dog", "Cat", "Sheep", "Cat", "Rat", "Rat", "Cow", "Buffalo", "Tiger",
  "Buffalo", "Tiger", "Deer", "Deer", "Dog", "Monkey", "Mongoose", "Monkey", "Lion", "Horse", "Lion", "Cow", "Elephant",
];
const YONI_ENEMY: [string, string][] = [["Cow", "Tiger"], ["Elephant", "Lion"], ["Horse", "Buffalo"], ["Dog", "Deer"], ["Serpent", "Mongoose"], ["Monkey", "Sheep"], ["Cat", "Rat"]];
const NAK_RAJJU = [0, 1, 2, 3, 4, 3, 2, 1, 0, 0, 1, 2, 3, 4, 3, 2, 1, 0, 0, 1, 2, 3, 4, 3, 2, 1, 0];
const VEDHA: [number, number][] = [[0, 17], [1, 16], [2, 15], [3, 14], [5, 21], [6, 20], [7, 19], [8, 18], [9, 26], [10, 25], [11, 24], [12, 23], [13, 22]];
const FRIEND: Record<string, string[]> = {
  Sun: ["Moon", "Mars", "Jupiter"], Moon: ["Sun", "Mercury"], Mars: ["Sun", "Moon", "Jupiter"], Mercury: ["Sun", "Venus"],
  Jupiter: ["Sun", "Moon", "Mars"], Venus: ["Mercury", "Saturn"], Saturn: ["Mercury", "Venus"],
};
const ENEMY: Record<string, string[]> = {
  Sun: ["Venus", "Saturn"], Moon: [], Mars: ["Mercury"], Mercury: ["Moon"], Jupiter: ["Mercury", "Venus"], Venus: ["Sun", "Moon"], Saturn: ["Sun", "Moon", "Mars"],
};
const VARNA_OF = [1, 2, 3, 0, 1, 2, 3, 0, 1, 2, 3, 0];
const VASHYA_OF = [0, 0, 1, 2, 3, 1, 1, 4, 0, 0, 1, 2];

/** Moon and Mars facts per profile, the inputs the classical tables read. */
export type Natal = { nak: number; pada: number; rashi: number; marsHouse: number; marsSign: number; jupiterAspect: boolean };
export const NATAL: Record<string, Natal> = {
  nh: { nak: 13, pada: 3, rashi: 6, marsHouse: 11, marsSign: 9, jupiterAspect: false },
  ah: { nak: 8, pada: 2, rashi: 3, marsHouse: 7, marsSign: 0, jupiterAspect: false },
  rs: { nak: 16, pada: 3, rashi: 7, marsHouse: 4, marsSign: 6, jupiterAspect: true },
  mg: { nak: 26, pada: 1, rashi: 11, marsHouse: 2, marsSign: 1, jupiterAspect: false },
  sr: { nak: 21, pada: 2, rashi: 9, marsHouse: 6, marsSign: 3, jupiterAspect: false },
};

export type Person = Profile & Natal & { nakName: string; lord: string; gana: string; yoni: string; nadi: string; varna: string; vashya: string; rashiName: string; rajju: string; rashiLord: string };

export const person = (id: string): Person => {
  const p = PROFILES.find((x) => x.id === id) ?? PROFILES[0];
  const n = NATAL[p.id];
  return {
    ...p, ...n,
    nakName: DECK[n.nak][0], lord: DECK[n.nak][1], gana: GANA[NAK_GANA[n.nak]], yoni: NAK_YONI[n.nak], nadi: NADI[n.nak % 6 === 0 || n.nak % 6 === 5 ? 0 : n.nak % 6 === 1 || n.nak % 6 === 4 ? 1 : 2],
    varna: VARNA[VARNA_OF[n.rashi]], vashya: VASHYA[VASHYA_OF[n.rashi]], rashiName: RASHI[n.rashi], rajju: RAJJU[NAK_RAJJU[n.nak]], rashiLord: RASHI_LORD[n.rashi],
  };
};

export type Koota = { key: string; name: string; area: string; max: number; bride: string; groom: string; pts: number; note: string };

const rel = (a: string, b: string) => (FRIEND[a].includes(b) ? 1 : ENEMY[a].includes(b) ? -1 : 0);
const ord = (n: number) => `${n}${n === 1 ? "st" : n === 2 ? "nd" : n === 3 ? "rd" : "th"}`;
export { ord };

export type Result = {
  kootas: Koota[];
  total: number;
  pct: number;
  verdict: "Excellent" | "Good" | "Average" | "Poor";
  manglik: { bride: Manglik; groom: Manglik; level: "clear" | "balanced" | "caution"; text: string };
  nadi: { present: boolean };
  bhakoot: { present: boolean; gap: string };
  rajju: { conflict: boolean };
  vedha: { present: boolean };
  stree: { count: number; favorable: boolean; mahendra: boolean };
  considerations: string[];
  remedies: string[];
  favorable: number;
  attention: number;
};
export type Manglik = { is: boolean; house: number; factors: string[]; cancel: string[]; cancelled: boolean };

const manglik = (p: Person): Manglik => {
  const is = [1, 2, 4, 7, 8, 12].includes(p.marsHouse);
  const cancel: string[] = [];
  if (is && [0, 7, 9].includes(p.marsSign)) cancel.push(p.marsSign === 9 ? "Mars is exalted in Capricorn" : `Mars is in its own sign, ${RASHI[p.marsSign]}`);
  if (is && p.jupiterAspect) cancel.push("Jupiter aspects Mars");
  if (is && p.rashi === 3) cancel.push("Moon in Cancer softens the placement");
  return { is, house: p.marsHouse, factors: is ? [`Mars in the ${ord(p.marsHouse)} house`, p.marsHouse === 7 || p.marsHouse === 8 ? "Directly touches the partnership houses" : "Colours home and family life"] : [], cancel, cancelled: is && cancel.length > 0 };
};

export function compute(bId: string, gId: string): Result {
  const b = person(bId);
  const g = person(gId);
  const k: Koota[] = [];
  const vb = VARNA_OF[b.rashi];
  const vg = VARNA_OF[g.rashi];
  k.push({ key: "varna", name: "Varna", area: "Ego and work", max: 1, bride: b.varna, groom: g.varna, pts: vg <= vb ? 1 : 0, note: "Spiritual temperament and how the pair carries its roles." });
  const sameV = b.vashya === g.vashya;
  const wild = [b.vashya, g.vashya].some((x) => x === "Keeta" || x === "Vanachara");
  k.push({ key: "vashya", name: "Vashya", area: "Mutual pull", max: 2, bride: b.vashya, groom: g.vashya, pts: sameV ? 2 : wild ? 0 : 1, note: "Who leads, who yields, and how easily each influences the other." });
  const t1 = ((g.nak - b.nak + 27) % 27) % 9 + 1;
  const t2 = ((b.nak - g.nak + 27) % 27) % 9 + 1;
  const bad = (t: number) => [3, 5, 7].includes(t);
  k.push({ key: "tara", name: "Tara", area: "Health and destiny", max: 3, bride: `Tara ${t1}`, groom: `Tara ${t2}`, pts: (bad(t1) ? 0 : 1.5) + (bad(t2) ? 0 : 1.5), note: "Birth star harmony, counted both ways in nines." });
  const enemy = YONI_ENEMY.some(([x, y]) => (b.yoni === x && g.yoni === y) || (b.yoni === y && g.yoni === x));
  k.push({ key: "yoni", name: "Yoni", area: "Intimacy", max: 4, bride: b.yoni, groom: g.yoni, pts: b.yoni === g.yoni ? 4 : enemy ? 0 : 2, note: "Physical and instinctive compatibility drawn from the birth star animal." });
  const r = rel(b.rashiLord, g.rashiLord) + rel(g.rashiLord, b.rashiLord);
  const gm = b.rashiLord === g.rashiLord || r >= 2 ? 5 : r === 1 ? 4 : r === 0 ? 3 : r === -1 ? 0.5 : 0;
  k.push({ key: "maitri", name: "Graha Maitri", area: "Mental rapport", max: 5, bride: b.rashiLord, groom: g.rashiLord, pts: gm, note: "Friendship between the two Moon sign lords: how the minds meet." });
  const gb = NAK_GANA[b.nak];
  const gg = NAK_GANA[g.nak];
  const gp = gb === gg ? 6 : [gb, gg].sort().join() === "0,1" ? 5 : [gb, gg].sort().join() === "0,2" ? 1 : 0;
  k.push({ key: "gana", name: "Gana", area: "Temperament", max: 6, bride: b.gana, groom: g.gana, pts: gp, note: "Deva, Manushya or Rakshasa nature, and whether the two tempers fit." });
  const d = ((g.rashi - b.rashi + 12) % 12) + 1;
  const bhBad = [2, 12, 5, 9, 6, 8].includes(d);
  k.push({ key: "bhakoot", name: "Bhakoot", area: "Prosperity", max: 7, bride: b.rashiName, groom: g.rashiName, pts: bhBad ? 0 : 7, note: "Moon sign distance. 2/12, 5/9 and 6/8 are the strained pairs." });
  k.push({ key: "nadi", name: "Nadi", area: "Health and progeny", max: 8, bride: b.nadi, groom: g.nadi, pts: b.nadi === g.nadi ? 0 : 8, note: "Constitutional channel. The same nadi doubles a tendency." });

  const total = k.reduce((s, x) => s + x.pts, 0);
  const pct = Math.round((total / 36) * 100);
  const verdict = total >= 28 ? "Excellent" : total >= 21 ? "Good" : total >= 18 ? "Average" : "Poor";
  const mb = manglik(b);
  const mg = manglik(g);
  const live = (m: Manglik) => m.is && !m.cancelled;
  const level = !mb.is && !mg.is ? "clear" : (mb.is && mg.is) || (!live(mb) && !live(mg)) ? "balanced" : "caution";
  const text =
    level === "clear" ? "Neither chart carries Manglik dosha. Nothing to offset."
    : level === "balanced" ? "Mars is active in both charts or cancelled where it sits. The two cancel each other."
    : "Only one chart carries uncancelled Manglik dosha. Offset it with remedies before committing.";

  const dist = ((g.nak - b.nak + 27) % 27) + 1;
  const vedha = VEDHA.some(([x, y]) => (b.nak === x && g.nak === y) || (b.nak === y && g.nak === x));
  const rajju = NAK_RAJJU[b.nak] === NAK_RAJJU[g.nak];
  const nadiBad = b.nadi === g.nadi;
  const out: Result = {
    kootas: k, total, pct, verdict,
    manglik: { bride: mb, groom: mg, level, text },
    nadi: { present: nadiBad }, bhakoot: { present: bhBad, gap: `${d}/${((b.rashi - g.rashi + 12) % 12) + 1}` },
    rajju: { conflict: rajju }, vedha: { present: vedha },
    stree: { count: dist, favorable: dist >= 13, mahendra: [4, 7, 10, 13, 16, 19, 22, 25].includes(dist) },
    considerations: [], remedies: [], favorable: k.filter((x) => x.pts >= x.max * 0.5).length, attention: k.filter((x) => x.pts < x.max * 0.5).length,
  };
  if (nadiBad) out.considerations.push("Same nadi: health and children need attention.");
  if (bhBad) out.considerations.push(`Bhakoot ${out.bhakoot.gap}: money and family harmony are strained.`);
  if (rajju) out.considerations.push("Rajju conflict: both stars sit on the same body part.");
  if (vedha) out.considerations.push("Vedha: the two stars obstruct each other.");
  if (level === "caution") out.considerations.push("One partner carries live Manglik dosha.");
  if (!out.considerations.length) out.considerations.push("No major dosha. The pairing is structurally sound.");
  if (nadiBad) out.remedies.push("Nadi nivaran puja and charity of grain, gold or a cow before the wedding.");
  if (bhBad) out.remedies.push("Chant the Vishnu Sahasranama together; donate white items on Fridays.");
  if (level !== "clear") out.remedies.push("Mangal shanti puja; fast on Tuesdays and recite the Hanuman Chalisa.");
  if (rajju) out.remedies.push("Rajju dosha shanti with a Mrityunjaya japa for the couple.");
  if (vedha) out.remedies.push("Offer water to the deities of both birth stars on their nakshatra day.");
  if (total < 21) out.remedies.push("Navagraha puja and a gemstone only after a full chart reading.");
  out.remedies.push("Choose the wedding muhurta with Moon and Venus strong and Mars quiet.");
  return out;
}
