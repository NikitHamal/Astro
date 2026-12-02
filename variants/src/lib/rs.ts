/** A corner radius that follows the Corners setting (Tight / Expressive / Round). */
export const rs = (px: number) => `calc(${px}px * var(--rs))`;

/** Radii for one segment of a connected group: round outside, tight where segments meet. */
export const joined = (i: number, n: number, big: number, small = 8) =>
  `${rs(i === 0 ? big : small)} ${rs(i === n - 1 ? big : small)} ${rs(i === n - 1 ? big : small)} ${rs(i === 0 ? big : small)}`;
