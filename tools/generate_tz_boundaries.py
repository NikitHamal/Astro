#!/usr/bin/env python3
"""
Generate compact offline timezone boundary dataset (app/src/main/assets/tz_boundaries.bin.gz)
from evansiroky/timezone-boundary-builder GeoJSON releases.

Binary format: TBND v1 (big-endian, gzip-compressed)
  - Magic: 4 bytes ASCII "TBND"
  - Version: uint16 (1)
  - Timezone table:
      - tzCount: uint16
      - For each tz: uint16 byteLen + UTF-8 bytes
  - Polygon list:
      - polyCount: int32
      - For each polygon:
          - tzIndex: uint16
          - minLonE4, minLatE4, maxLonE4, maxLatE4: 4 x int32 (degrees * 10_000)
          - ringCount: uint16 (ring 0 = outer ring, rings 1..n-1 = holes)
          - For each ring:
              - vertexCount: int32 (open ring; closing vertex omitted)
              - firstLonE4, firstLatE4: 2 x int32
              - For vertices 1..vertexCount-1:
                  - zigzag-LEB128 varint(dLonE4)
                  - zigzag-LEB128 varint(dLatE4)

Usage:
  python3 tools/generate_tz_boundaries.py --version 2026f
  python3 tools/generate_tz_boundaries.py --input /path/to/timezones.geojson.zip
"""

import argparse
import gzip
import json
import math
import os
import struct
import sys
import tempfile
import urllib.request
import zipfile
from typing import List, Tuple

SCALE = 10_000
DEFAULT_VERSION = "2026f"
DEFAULT_TOLERANCE = 0.005  # ~550m at equator
DEFAULT_OUTPUT = os.path.join("app", "src", "main", "assets", "tz_boundaries.bin.gz")


def perp_dist_sq(p: Tuple[float, float], a: Tuple[float, float], b: Tuple[float, float]) -> float:
    ax, ay = a
    bx, by = b
    px, py = p
    dx = bx - ax
    dy = by - ay
    if dx == 0.0 and dy == 0.0:
        return (px - ax) ** 2 + (py - ay) ** 2
    t = ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)
    if t < 0.0:
        t = 0.0
    elif t > 1.0:
        t = 1.0
    proj_x = ax + t * dx
    proj_y = ay + t * dy
    return (px - proj_x) ** 2 + (py - proj_y) ** 2


def douglas_peucker(points: List[Tuple[float, float]], tol_sq: float) -> List[Tuple[float, float]]:
    """Iterative Douglas-Peucker polyline simplification."""
    n = len(points)
    if n <= 2:
        return points

    keep = bytearray(n)
    keep[0] = 1
    keep[n - 1] = 1
    stack = [(0, n - 1)]

    while stack:
        start, end = stack.pop()
        if end - start <= 1:
            continue
        a = points[start]
        b = points[end]
        max_d2 = -1.0
        max_idx = -1
        for i in range(start + 1, end):
            d2 = perp_dist_sq(points[i], a, b)
            if d2 > max_d2:
                max_d2 = d2
                max_idx = i
        if max_d2 > tol_sq and max_idx != -1:
            keep[max_idx] = 1
            stack.append((start, max_idx))
            stack.append((max_idx, end))

    return [points[i] for i in range(n) if keep[i]]


def simplify_ring(coords: List[List[float]], tolerance: float) -> List[Tuple[int, int]]:
    """Simplify a GeoJSON ring and return quantized (lonE4, latE4) open ring vertices."""
    pts = [(float(c[0]), float(c[1])) for c in coords]
    if len(pts) >= 2 and pts[0] == pts[-1]:
        pts = pts[:-1]
    if len(pts) < 3:
        return []

    tol_sq = tolerance * tolerance
    if len(pts) > 4:
        # Split closed ring at farthest vertex from pts[0] so DP preserves ring shape cleanly
        p0 = pts[0]
        far_idx = max(range(1, len(pts)), key=lambda i: (pts[i][0] - p0[0]) ** 2 + (pts[i][1] - p0[1]) ** 2)
        part1 = douglas_peucker(pts[: far_idx + 1], tol_sq)
        part2 = douglas_peucker(pts[far_idx:] + [p0], tol_sq)
        simplified = part1[:-1] + part2[:-1]
    else:
        simplified = pts

    # Quantize and remove consecutive duplicates
    quantized: List[Tuple[int, int]] = []
    for lon, lat in simplified:
        q = (int(round(lon * SCALE)), int(round(lat * SCALE)))
        if not quantized or quantized[-1] != q:
            quantized.append(q)
    if len(quantized) >= 2 and quantized[0] == quantized[-1]:
        quantized.pop()

    # If simplification collapsed a small island below 3 points, fall back to unsimplified quantized ring
    if len(quantized) < 3:
        fallback: List[Tuple[int, int]] = []
        for lon, lat in pts:
            q = (int(round(lon * SCALE)), int(round(lat * SCALE)))
            if not fallback or fallback[-1] != q:
                fallback.append(q)
        if len(fallback) >= 2 and fallback[0] == fallback[-1]:
            fallback.pop()
        quantized = fallback

    return quantized if len(quantized) >= 3 else []


def encode_varint(buf: bytearray, signed_val: int) -> None:
    """Zigzag + unsigned LEB128 varint encoding for 32-bit signed deltas."""
    u = ((signed_val << 1) ^ (signed_val >> 31)) & 0xFFFFFFFF
    while u >= 0x80:
        buf.append((u & 0x7F) | 0x80)
        u >>= 7
    buf.append(u)


def download_release_zip(version: str, dest_path: str) -> None:
    url = f"https://github.com/evansiroky/timezone-boundary-builder/releases/download/{version}/timezones.geojson.zip"
    print(f"Downloading {url} ...")
    req = urllib.request.Request(url, headers={"User-Agent": "JyotishSakha-TZ-Generator/1.0"})
    with urllib.request.urlopen(req, timeout=120) as resp, open(dest_path, "wb") as out:
        while True:
            chunk = resp.read(1024 * 1024)
            if not chunk:
                break
            out.write(chunk)
    print(f"Downloaded {os.path.getsize(dest_path) / (1024 * 1024):.2f} MB")


def build_dataset(zip_path: str, output_path: str, tolerance: float) -> None:
    print(f"Reading GeoJSON from {zip_path} ...")
    with zipfile.ZipFile(zip_path, "r") as zf:
        json_names = [n for n in zf.namelist() if n.endswith(".json")]
        if not json_names:
            raise RuntimeError("No .json file found inside zip")
        with zf.open(json_names[0]) as jf:
            geojson = json.load(jf)

    features = geojson.get("features", [])
    print(f"Loaded {len(features)} timezone features; simplifying with tolerance={tolerance}° ...")

    tz_names: List[str] = []
    tz_to_idx = {}
    polygons = []
    total_vertices = 0

    for feat in features:
        tzid = feat.get("properties", {}).get("tzid")
        geom = feat.get("geometry")
        if not tzid or not geom:
            continue

        if tzid not in tz_to_idx:
            tz_to_idx[tzid] = len(tz_names)
            tz_names.append(tzid)
        tz_idx = tz_to_idx[tzid]

        gtype = geom.get("type")
        if gtype == "Polygon":
            poly_list = [geom.get("coordinates", [])]
        elif gtype == "MultiPolygon":
            poly_list = geom.get("coordinates", [])
        else:
            continue

        for raw_rings in poly_list:
            if not raw_rings:
                continue
            outer = simplify_ring(raw_rings[0], tolerance)
            if len(outer) < 3:
                continue

            holes = []
            for raw_hole in raw_rings[1:]:
                h = simplify_ring(raw_hole, tolerance)
                if len(h) >= 3:
                    holes.append(h)

            min_lon = min(p[0] for p in outer)
            max_lon = max(p[0] for p in outer)
            min_lat = min(p[1] for p in outer)
            max_lat = max(p[1] for p in outer)

            rings = [outer] + holes
            total_vertices += sum(len(r) for r in rings)
            polygons.append((tz_idx, min_lon, min_lat, max_lon, max_lat, rings))

    print(
        f"Encoded {len(tz_names)} timezones, {len(polygons)} polygons, {total_vertices:,} vertices."
    )

    buf = bytearray()
    buf.extend(b"TBND")
    buf.extend(struct.pack(">H", 1))  # version 1
    buf.extend(struct.pack(">H", len(tz_names)))
    for name in tz_names:
        encoded = name.encode("utf-8")
        buf.extend(struct.pack(">H", len(encoded)))
        buf.extend(encoded)

    buf.extend(struct.pack(">i", len(polygons)))
    for tz_idx, min_lon, min_lat, max_lon, max_lat, rings in polygons:
        buf.extend(struct.pack(">HiiiiH", tz_idx, min_lon, min_lat, max_lon, max_lat, len(rings)))
        for ring in rings:
            buf.extend(struct.pack(">iii", len(ring), ring[0][0], ring[0][1]))
            prev_lon, prev_lat = ring[0]
            for lon, lat in ring[1:]:
                encode_varint(buf, lon - prev_lon)
                encode_varint(buf, lat - prev_lat)
                prev_lon, prev_lat = lon, lat

    os.makedirs(os.path.dirname(os.path.abspath(output_path)), exist_ok=True)
    with gzip.open(output_path, "wb", compresslevel=9) as gz:
        gz.write(buf)

    raw_mb = len(buf) / (1024 * 1024)
    gz_mb = os.path.getsize(output_path) / (1024 * 1024)
    print(f"Wrote {output_path}: {gz_mb:.2f} MB gzipped ({raw_mb:.2f} MB uncompressed)")
    if gz_mb >= 10.0:
        print("WARNING: Compressed dataset exceeds 10 MB budget!", file=sys.stderr)
        sys.exit(1)


def main() -> None:
    parser = argparse.ArgumentParser(description="Build offline timezone boundary binary dataset.")
    parser.add_argument("--version", default=DEFAULT_VERSION, help="timezone-boundary-builder release tag")
    parser.add_argument("--input", default=None, help="Path to local timezones.geojson.zip")
    parser.add_argument("--output", default=DEFAULT_OUTPUT, help="Output .bin.gz path")
    parser.add_argument("--tolerance", type=float, default=DEFAULT_TOLERANCE, help="Douglas-Peucker tolerance in degrees")
    args = parser.parse_args()

    if args.input:
        build_dataset(args.input, args.output, args.tolerance)
    else:
        with tempfile.TemporaryDirectory() as tmpdir:
            zip_path = os.path.join(tmpdir, "timezones.geojson.zip")
            download_release_zip(args.version, zip_path)
            build_dataset(zip_path, args.output, args.tolerance)


if __name__ == "__main__":
    main()
