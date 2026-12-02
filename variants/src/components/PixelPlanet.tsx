// Web port of ui/components/PixelPlanet.kt: nine grahas on a 16x16 grid,
// generated from a few geometric rules. 0 = empty, 1 = full, 2 = dim.
const G = 16;
const C = G / 2;

export type PlanetName =
  | "Sun"
  | "Moon"
  | "Mars"
  | "Mercury"
  | "Jupiter"
  | "Venus"
  | "Saturn"
  | "Rahu"
  | "Ketu";

const dist = (px: number, py: number, cx: number, cy: number) => Math.hypot(px - cx, py - cy);
const inDisc = (px: number, py: number, cx: number, cy: number, r: number) =>
  dist(px, py, cx, cy) <= r;

function saturn(px: number, py: number): number {
  const body = inDisc(px, py, C, C, 4.6);
  const a = (20 * Math.PI) / 180;
  const dx = px - C;
  const dy = py - C;
  const u = dx * Math.cos(a) + dy * Math.sin(a);
  const v = -dx * Math.sin(a) + dy * Math.cos(a);
  const e = (u / 7.8) ** 2 + (v / 2.5) ** 2;
  const ring = e >= 0.55 && e <= 1.08;
  if (ring && !body) return 2;
  if (ring && body && v > 0) return 0;
  return body ? 1 : 0;
}

function sun(px: number, py: number): number {
  const d = dist(px, py, C, C);
  if (d <= 3.7) return 1;
  const dx = Math.abs(px - C);
  const dy = Math.abs(py - C);
  if (d >= 5 && d <= 7.6) {
    if (dx < 0.9 || dy < 0.9) return 1;
    if (Math.abs(dx - dy) < 0.9 && d < 7) return 2;
  }
  return 0;
}

function moon(px: number, py: number): number {
  const outer = inDisc(px, py, C, C, 5.8);
  const bite = inDisc(px, py, C + 2.8, C - 1.4, 4.8);
  return outer && !bite ? 1 : 0;
}

function mars(x: number, y: number, px: number, py: number): number {
  if (!inDisc(px, py, C, C, 5.2)) return 0;
  if ((x === 6 && y === 7) || (x === 10 && y === 9) || (x === 7 && y === 11)) return 0;
  return y <= 4 ? 2 : 1;
}

function mercury(x: number, y: number, px: number, py: number): number {
  if (!inDisc(px, py, C, C, 3.9)) return 0;
  if ((x === 6 && y === 6) || (x === 8 && y === 9)) return 0;
  return x >= 9 ? 2 : 1;
}

function jupiter(x: number, y: number, px: number, py: number): number {
  if (!inDisc(px, py, C, C, 5.6)) return 0;
  if (y === 6 || y === 9) return 0;
  if ((x === 9 || x === 10) && y === 8) return 2;
  if (y === 11) return 2;
  return 1;
}

function venus(x: number, y: number, px: number, py: number): number {
  if (!inDisc(px, py, C, C, 5.1)) return 0;
  return x >= 8 && (x + y) % 2 === 0 ? 2 : 1;
}

function omega(x: number, y: number, px: number, py: number, flip: boolean): number {
  const yy = flip ? G - 1 - y : y;
  const pyy = flip ? G - py : py;
  const d = dist(px, pyy, C, 7.2);
  if (d >= 3.4 && d <= 5.4 && yy <= 9) return 1;
  if (yy === 10 && ((x >= 2 && x <= 4) || (x >= 11 && x <= 13))) return 1;
  if (yy === 11 && ((x >= 1 && x <= 5) || (x >= 10 && x <= 14))) return 1;
  if (d < 3.4 && yy >= 5 && yy <= 8 && Math.abs(px - C) < 1.6) return 2;
  return 0;
}

const cache = new Map<PlanetName, number[]>();

function grid(planet: PlanetName): number[] {
  const hit = cache.get(planet);
  if (hit) return hit;
  const out: number[] = [];
  for (let i = 0; i < G * G; i++) {
    const x = i % G;
    const y = Math.floor(i / G);
    const px = x + 0.5;
    const py = y + 0.5;
    switch (planet) {
      case "Sun": out.push(sun(px, py)); break;
      case "Moon": out.push(moon(px, py)); break;
      case "Mars": out.push(mars(x, y, px, py)); break;
      case "Mercury": out.push(mercury(x, y, px, py)); break;
      case "Jupiter": out.push(jupiter(x, y, px, py)); break;
      case "Venus": out.push(venus(x, y, px, py)); break;
      case "Saturn": out.push(saturn(px, py)); break;
      case "Rahu": out.push(omega(x, y, px, py, false)); break;
      case "Ketu": out.push(omega(x, y, px, py, true)); break;
    }
  }
  cache.set(planet, out);
  return out;
}

type Props = {
  planet: PlanetName;
  size?: number;
  color?: string;
  dim?: number;
  x?: number;
  y?: number;
  className?: string;
};

export function PixelPlanet({ planet, size = 44, color = "currentColor", dim = 0.55, x, y, className }: Props) {
  const cells = grid(planet);
  return (
    <svg
      x={x}
      y={y}
      width={size}
      height={size}
      viewBox={`0 0 ${G} ${G}`}
      shapeRendering="crispEdges"
      className={className}
      aria-hidden
    >
      {cells.map((v, i) =>
        v === 0 ? null : (
          <rect
            key={i}
            x={i % G}
            y={Math.floor(i / G)}
            width={1.02}
            height={1.02}
            fill={color}
            opacity={v === 1 ? 1 : dim}
          />
        ),
      )}
    </svg>
  );
}
