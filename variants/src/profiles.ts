export type Profile = { id: string; name: string; initials: string; sun: string; moon: string; asc: string; place: string; born: string };

export const PROFILES: Profile[] = [
  { id: "nh", name: "Nikit Hamal", initials: "NH", sun: "Sag", moon: "Lib", asc: "Pis", place: "Kathmandu", born: "14 Dec 1998, 06:42" },
  { id: "ah", name: "Asha Hamal", initials: "AH", sun: "Leo", moon: "Can", asc: "Vir", place: "Pokhara", born: "02 Aug 2001, 21:15" },
  { id: "rs", name: "Ravi Sharma", initials: "RS", sun: "Tau", moon: "Sco", asc: "Ari", place: "Lalitpur", born: "09 May 1995, 04:08" },
  { id: "mg", name: "Maya Gurung", initials: "MG", sun: "Aqu", moon: "Pis", asc: "Gem", place: "Biratnagar", born: "17 Feb 2003, 13:30" },
  { id: "sr", name: "Sita Rai", initials: "SR", sun: "Vir", moon: "Cap", asc: "Sag", place: "Dharan", born: "23 Sep 1999, 18:55" },
];

/** Tonal avatar pairs: wash behind, token colour on top. All four come from the theme. */
export const TONES = [
  { bg: "var(--pos-wash)", fg: "var(--pos)" },
  { bg: "var(--warn-wash)", fg: "var(--warn)" },
  { bg: "var(--neg-wash)", fg: "var(--neg)" },
  { bg: "var(--chip)", fg: "var(--ink)" },
  { bg: "var(--pos-wash)", fg: "var(--pos)" },
];
