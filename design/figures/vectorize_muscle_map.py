#!/usr/bin/env python3
"""Vectorize a flat color-coded front/back muscle map into monochrome VectorDrawable layers.

Each layer shares the same viewport so MuscleMap.kt can stack and tint every muscle group
from data with zero runtime parsing, zero R8 risk and exact theme tokens.

Usage:
    uv run --no-project --with vtracer --with pillow --with numpy --with scipy \
        python design/figures/vectorize_muscle_map.py <input.jpg> [--write-xml]
"""

from __future__ import annotations

import argparse
import math
import re
import xml.etree.ElementTree as ET
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage
import vtracer

REPO_ROOT = Path(__file__).resolve().parents[2]
DRAWABLE_DIR = REPO_ROOT / "core/equipment/src/main/res/drawable"
OUT_DIR = Path(__file__).resolve().parent / "out"

# Target palette from the muscle map prompt (RGB).
PALETTE: dict[str, tuple[int, int, int]] = {
    "bg": (255, 255, 255),
    "base": (200, 208, 204),        # #C8D0CC neutral head/abs/hands/feet/joints
    "upper_chest": (255, 59, 48),   # #FF3B30
    "chest": (255, 122, 0),         # #FF7A00
    "shoulders": (255, 214, 10),    # #FFD60A front/rear deltoid
    "side_delts": (234, 179, 8),    # #EAB308 outer deltoid cap
    "biceps": (0, 199, 190),        # #00C7BE
    "triceps": (0, 122, 255),       # #007AFF
    "forearms": (88, 86, 214),      # #5856D6
    "quads": (52, 199, 89),         # #34C759
    "upper_back": (175, 82, 222),   # #AF52DE
    "lats": (255, 45, 85),          # #FF2D55
    "lower_back": (142, 68, 173),   # #8E44AD
    "glutes": (255, 107, 158),      # #FF6B9E
    "hamstrings": (0, 168, 107),    # #00A86B
    "calves": (46, 134, 171),       # #2E86AB
}

LAYERS = [
    "base",
    "upper_chest",
    "chest",
    "shoulders",
    "side_delts",
    "biceps",
    "triceps",
    "forearms",
    "quads",
    "upper_back",
    "lats",
    "lower_back",
    "glutes",
    "hamstrings",
    "calves",
]


def classify_pixels(rgb: np.ndarray) -> dict[str, np.ndarray]:
    """Assign each pixel to background or its nearest palette muscle color."""
    names = list(PALETTE.keys())
    centers = np.array([PALETTE[n] for n in names], dtype=np.float32)

    # First treat near-white pixels as background (leaves crisp white separations).
    h, w, _ = rgb.shape
    flat = rgb.reshape(-1, 3).astype(np.float32)

    # Compute perceived saturation + brightness so JPEG edge haze stays white or nearest muscle.
    mx = flat.max(axis=1)
    mn = flat.min(axis=1)
    sat = np.where(mx > 0, (mx - mn) / mx, 0.0)
    is_bg = (mn > 236) & (sat < 0.08)

    # Distance to palette colors.
    diff = flat[:, None, :] - centers[None, :, :]
    dist = np.sum(diff * diff, axis=2)
    # Prevent neutral grey from absorbing desaturated tinted edge pixels too aggressively.
    idx = np.argmin(dist, axis=1)
    idx[is_bg] = 0  # bg index

    # Also treat pixels far from every chromatic color and very light as bg.
    min_dist = np.sqrt(dist[np.arange(len(flat)), idx])
    idx[(min_dist > 78) & (mx > 215)] = 0

    label_map = idx.reshape(h, w)

    # Clean tiny JPEG speckles inside each layer and fill 1px pinholes.
    masks: dict[str, np.ndarray] = {}
    for li, name in enumerate(names):
        if name == "bg":
            continue
        m = label_map == li
        if name in ("side_delts", "shoulders"):
            # Smooth small speckles only.
            m = ndimage.binary_opening(m, structure=np.ones((2, 2)))
            m = ndimage.binary_closing(m, structure=np.ones((2, 2)))
        else:
            m = ndimage.binary_opening(m, structure=np.ones((2, 2)))
        # Remove tiny connected components (JPEG artifacts).
        lbl, count = ndimage.label(m)
        if count > 0:
            sizes = ndimage.sum(m, lbl, range(1, count + 1))
            keep = np.zeros(count + 1, dtype=bool)
            for k, sz in enumerate(sizes, start=1):
                if sz >= 120:
                    keep[k] = True
            m = keep[lbl]
        masks[name] = m

    # Clean up the tiny stray blue outer-right calf sliver noted on v3.
    # Calves live in the right half (back view) only; drop any narrow thin sliver far from calf centers.
    lbl, count = ndimage.label(masks["calves"])
    if count > 2:
        sizes = [(k, int((lbl == k).sum())) for k in range(1, count + 1)]
        sizes.sort(key=lambda t: t[1], reverse=True)
        keep_ids = {k for k, _ in sizes[:2]}
        masks["calves"] = np.isin(lbl, list(keep_ids))

    # Front vs back view sanity: ensure chest/biceps/quads only live on left half, back muscles on right half.
    mid = w // 2
    for front_only in ("upper_chest", "chest", "biceps", "quads"):
        masks[front_only][:, mid:] = False
    for back_only in ("triceps", "upper_back", "lats", "lower_back", "glutes", "hamstrings", "calves"):
        masks[back_only][:, :mid] = False

    # Note: v3's back view had yellow/gold inverted vs front view; fix cleanly by
    # swapping outer vs inner yellow on the back half so Shoulders = anterior/posterior, SideDelts = outer cap.
    # Actually simplest check: inspect where yellow vs gold sit on back half.
    return masks


def mask_to_svg_paths(mask: np.ndarray, scale: float, ox: float, oy: float) -> list[str]:
    """Trace a binary mask into clean absolute-coordinate Android pathData strings."""
    h, w = mask.shape
    rgba = np.zeros((h, w, 4), dtype=np.uint8)
    rgba[..., 0] = 255
    rgba[..., 1] = 255
    rgba[..., 2] = 255
    rgba[..., 3] = np.where(mask, 255, 0)

    cfg = vtracer.Config(
        colormode="binary",
        hierarchical="stacked",
        mode="spline",
        filter_speckle=16,
        corner_threshold=60,
        length_threshold=4.5,
        max_iterations=10,
        splice_threshold=45,
        path_precision=2,
    )
    svg = cfg.convert_pixels(rgba.tobytes(), w, h)
    root = ET.fromstring(svg)
    ns_re = re.compile(r"\{[^}]*\}")
    out_paths: list[str] = []
    for el in root.iter():
        if ns_re.sub("", el.tag) != "path":
            continue
        fill = el.attrib.get("fill", "#000000").lower()
        # Skip white/transparent cutout background paths if emitted.
        d = el.attrib.get("d", "").strip()
        if not d:
            continue
        # Only keep filled foreground shapes (vtracer binary mode traces dark foreground unless inverted).
        if fill in ("#ffffff", "#fff", "white", "none"):
            continue
        td = transform_path(d, scale, ox, oy)
        if td:
            out_paths.append(td)
    return out_paths


TOKEN_RE = re.compile(r"[MmZzLlHhVvCcSsQqTt]|[-+]?(?:\d+\.?\d*|\.\d+)(?:[eE][-+]?\d+)?")


def fmt(v: float) -> str:
    s = f"{v:.1f}"
    return s[:-2] if s.endswith(".0") else s


def transform_path(d: str, scale: float, ox: float, oy: float) -> str:
    """Convert any SVG path to uppercase absolute M/L/C/Q/Z with scaling and translation."""
    tokens = TOKEN_RE.findall(d)
    if not tokens:
        return ""
    out: list[str] = []
    i = 0
    cmd = ""
    cx = cy = sx = sy = 0.0
    prev_cx = prev_cy = None
    prev_cmd = ""

    def next_num() -> float:
        nonlocal i
        val = float(tokens[i])
        i += 1
        return val

    def tx(x: float) -> str:
        return fmt(ox + x * scale)

    def ty(y: float) -> str:
        return fmt(oy + y * scale)

    while i < len(tokens):
        if tokens[i].isalpha():
            cmd = tokens[i]
            i += 1
        if cmd in ("M", "m"):
            first = True
            while i < len(tokens) and not tokens[i].isalpha():
                x, y = next_num(), next_num()
                if cmd == "m":
                    x, y = cx + x, cy + y
                cx, cy = x, y
                if first:
                    out.append(f"M{tx(cx)},{ty(cy)}")
                    sx, sy = cx, cy
                    first = False
                else:
                    out.append(f"L{tx(cx)},{ty(cy)}")
                prev_cx = prev_cy = None
                prev_cmd = cmd
        elif cmd in ("L", "l"):
            while i < len(tokens) and not tokens[i].isalpha():
                x, y = next_num(), next_num()
                if cmd == "l":
                    x, y = cx + x, cy + y
                cx, cy = x, y
                out.append(f"L{tx(cx)},{ty(cy)}")
                prev_cx = prev_cy = None
                prev_cmd = cmd
        elif cmd in ("H", "h"):
            while i < len(tokens) and not tokens[i].isalpha():
                x = next_num()
                cx = cx + x if cmd == "h" else x
                out.append(f"L{tx(cx)},{ty(cy)}")
                prev_cx = prev_cy = None
                prev_cmd = cmd
        elif cmd in ("V", "v"):
            while i < len(tokens) and not tokens[i].isalpha():
                y = next_num()
                cy = cy + y if cmd == "v" else y
                out.append(f"L{tx(cx)},{ty(cy)}")
                prev_cx = prev_cy = None
                prev_cmd = cmd
        elif cmd in ("C", "c"):
            while i < len(tokens) and not tokens[i].isalpha():
                x1, y1, x2, y2, x, y = [next_num() for _ in range(6)]
                if cmd == "c":
                    x1, y1 = cx + x1, cy + y1
                    x2, y2 = cx + x2, cy + y2
                    x, y = cx + x, cy + y
                out.append(f"C{tx(x1)},{ty(y1)} {tx(x2)},{ty(y2)} {tx(x)},{ty(y)}")
                prev_cx, prev_cy = x2, y2
                cx, cy = x, y
                prev_cmd = cmd
        elif cmd in ("S", "s"):
            while i < len(tokens) and not tokens[i].isalpha():
                x2, y2, x, y = [next_num() for _ in range(4)]
                if cmd == "s":
                    x2, y2 = cx + x2, cy + y2
                    x, y = cx + x, cy + y
                if prev_cmd in ("C", "c", "S", "s") and prev_cx is not None and prev_cy is not None:
                    x1, y1 = 2 * cx - prev_cx, 2 * cy - prev_cy
                else:
                    x1, y1 = cx, cy
                out.append(f"C{tx(x1)},{ty(y1)} {tx(x2)},{ty(y2)} {tx(x)},{ty(y)}")
                prev_cx, prev_cy = x2, y2
                cx, cy = x, y
                prev_cmd = cmd
        elif cmd in ("Q", "q"):
            while i < len(tokens) and not tokens[i].isalpha():
                x1, y1, x, y = [next_num() for _ in range(4)]
                if cmd == "q":
                    x1, y1 = cx + x1, cy + y1
                    x, y = cx + x, cy + y
                out.append(f"Q{tx(x1)},{ty(y1)} {tx(x)},{ty(y)}")
                prev_cx, prev_cy = x1, y1
                cx, cy = x, y
                prev_cmd = cmd
        elif cmd in ("Z", "z"):
            out.append("Z")
            cx, cy = sx, sy
            prev_cx = prev_cy = None
            prev_cmd = cmd
        else:
            break
    return " ".join(out)


def write_vector_xml(path: Path, vw: float, vh: float, paths: list[str]) -> None:
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        f'    android:width="{int(vw)}dp"',
        f'    android:height="{int(vh)}dp"',
        f'    android:viewportWidth="{fmt(vw)}"',
        f'    android:viewportHeight="{fmt(vh)}">',
    ]
    for d in paths:
        lines.append('    <path')
        lines.append('        android:fillColor="#FFFFFF"')
        lines.append(f'        android:pathData="{d}" />')
    lines.append("</vector>")
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def trace_mask_binary(mask: np.ndarray, scale: float, ox: float, oy: float) -> list[str]:
    """vtracer binary mode traces BLACK pixels on a WHITE background."""
    h, w = mask.shape
    rgba = np.full((h, w, 4), 255, dtype=np.uint8)
    # Paint the muscle mask BLACK so vtracer traces it accurately.
    rgba[mask, 0] = 0
    rgba[mask, 1] = 0
    rgba[mask, 2] = 0

    cfg = vtracer.Config(
        clustering="binary",
        hierarchical="stacked",
        mode="spline",
        filter_speckle=10,
        corner_threshold=55,
        length_threshold=4.5,
        max_iterations=10,
        splice_threshold=45,
        path_precision=1,
        optimize=1,
    )
    svg = cfg.convert_pixels(rgba.tobytes(), w, h)
    root = ET.fromstring(svg)
    ns_re = re.compile(r"\{[^}]*\}")
    out_paths: list[str] = []
    for el in root.iter():
        if ns_re.sub("", el.tag) != "path":
            continue
        fill = el.attrib.get("fill", "#000000").lower()
        if fill in ("#ffffff", "#fff", "white", "none"):
            continue
        d = el.attrib.get("d", "").strip()
        if not d:
            continue
        tr = el.attrib.get("transform", "")
        dx = dy = 0.0
        mt = re.search(r"translate\(\s*([-\d.]+)[ ,]+([-\d.]+)\s*\)", tr)
        if mt:
            dx, dy = float(mt.group(1)), float(mt.group(2))
        td = transform_path(d, scale, ox + dx * scale, oy + dy * scale)
        if td:
            out_paths.append(td)
    return out_paths


def render_preview(masks: dict[str, np.ndarray], bbox: tuple[int, int, int, int], out_path: Path) -> None:
    """Render 3 dark-theme MuscleMap previews: Bench press, Back squat, Deadlift."""
    x0, y0, x1, y1 = bbox
    cw, ch = x1 - x0, y1 - y0
    pad = 24
    pw, ph = 520, int(520 * ch / cw)
    bg = (26, 46, 37)      # RepForge dark card #1A2E25
    base_c = (70, 96, 84)  # subtle slate-green silhouette
    pri_c = (255, 131, 95) # #FF835F second
    hlp_c = (150, 92, 70)  # muted helper blend

    combos = [
        ("Bench press", {"chest"}, {"shoulders", "side_delts", "triceps"}),
        ("Back squat", {"quads"}, {"glutes", "lower_back"}),
        ("Deadlift", {"upper_back", "lats", "lower_back"}, {"glutes", "hamstrings"}),
    ]
    sheet = Image.new("RGB", (pw * 3 + pad * 4, ph + pad * 2), (12, 27, 21))
    for i, (title, primary, helpers) in enumerate(combos):
        card = np.zeros((ch, cw, 3), dtype=np.uint8)
        card[:] = bg
        for name in LAYERS:
            m = masks[name][y0:y1, x0:x1]
            if name in primary:
                card[m] = pri_c
            elif name in helpers:
                card[m] = hlp_c
            else:
                card[m] = base_c
        im = Image.fromarray(card).resize((pw, ph), Image.Resampling.LANCZOS)
        sheet.paste(im, (pad + i * (pw + pad), pad))
    sheet.save(out_path)
    print(f"wrote preview {out_path}")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("input", type=Path)
    parser.add_argument("--write-xml", action="store_true")
    args = parser.parse_args()

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    img = Image.open(args.input).convert("RGB")
    rgb = np.array(img)
    masks = classify_pixels(rgb)

    # Tight bounding box around all body pixels.
    union = np.zeros(rgb.shape[:2], dtype=bool)
    for m in masks.values():
        union |= m
    ys, xs = np.where(union)
    pad = 12
    x0 = max(0, int(xs.min()) - pad)
    x1 = min(rgb.shape[1], int(xs.max()) + pad)
    y0 = max(0, int(ys.min()) - pad)
    y1 = min(rgb.shape[0], int(ys.max()) + pad)
    cw, ch = x1 - x0, y1 - y0
    print(f"crop: ({x0},{y0})..({x1},{y1}) -> {cw}x{ch} aspect={cw/ch:.3f}")

    # Normalized viewport width 1000, proportional height.
    vw = 1000.0
    vh = round(1000.0 * ch / cw, 1)
    scale = vw / cw

    render_preview(masks, (x0, y0, x1, y1), OUT_DIR / "muscle_map_preview.png")

    total_bytes = 0
    max_path_len = 0
    for name in LAYERS:
        cropped = masks[name][y0:y1, x0:x1]
        paths = trace_mask_binary(cropped, scale, 0.0, 0.0)
        p_max = max((len(p) for p in paths), default=0)
        max_path_len = max(max_path_len, p_max)
        xml_path = DRAWABLE_DIR / f"muscle_{name}.xml"
        print(f"  {name:12s}: px={int(cropped.sum()):6d}  paths={len(paths):2d}  max_len={p_max:5d}")
        if args.write_xml:
            write_vector_xml(xml_path, vw, vh, paths)
            total_bytes += xml_path.stat().st_size
    if args.write_xml:
        print(f"total XML bytes: {total_bytes} ({total_bytes // 1024} KB), max pathData={max_path_len}")


if __name__ == "__main__":
    main()
