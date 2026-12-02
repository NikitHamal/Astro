export type Profile = { id: string; name: string; initials: string; sun: string; moon: string; asc: string; place: string };

export const PROFILES: Profile[] = [
  { id: "nh", name: "Nikit Hamal", initials: "NH", sun: "Sag", moon: "Lib", asc: "Pis", place: "Kathmandu" },
  { id: "ah", name: "Asha Hamal", initials: "AH", sun: "Leo", moon: "Can", asc: "Vir", place: "Pokhara" },
  { id: "rs", name: "Ravi Sharma", initials: "RS", sun: "Tau", moon: "Sco", asc: "Ari", place: "Lalitpur" },
  { id: "mg", name: "Maya Gurung", initials: "MG", sun: "Aqu", moon: "Pis", asc: "Gem", place: "Biratnagar" },
  { id: "sr", name: "Sita Rai", initials: "SR", sun: "Vir", moon: "Cap", asc: "Sag", place: "Dharan" },
];

/** Tonal avatar pairs: wash behind, token colour on top. All four come from the theme. */
export const TONES = [
  { bg: "var(--pos-wash)", fg: "var(--pos)" },
  { bg: "var(--warn-wash)", fg: "var(--warn)" },
  { bg: "var(--neg-wash)", fg: "var(--neg)" },
  { bg: "var(--chip)", fg: "var(--ink)" },
  { bg: "var(--pos-wash)", fg: "var(--pos)" },
];
