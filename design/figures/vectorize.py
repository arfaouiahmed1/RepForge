"""Convert a flat-color exercise illustration PNG into a clean, palette-exact SVG and Android VectorDrawable.

Usage:
    uv run --no-project --with vtracer --with pillow --with numpy --with scipy python design/figures/vectorize.py <name> <input.png> [--write-xml]
"""

from __future__ import annotations

import argparse
import re
import xml.etree.ElementTree as ET
from pathlib import Path

import numpy as np
from PIL import Image
from scipy import ndimage
import vtracer

WIDTH = 340
HEIGHT = 286

# Exact RepForge palette. Green/steel/shorts hexes are dynamically recolored by FigureColors.kt.
PALETTE = {
    "body": "#F6DFD0",
    "shade": "#DDBBA6",
    "far": "#C39D88",
    "hair": "#2B1A14",
    "prime": "#F0512A",
    "primehi": "#FFD5C6",
    "second": "#FF9B7D",
    "shorts": "#D3F75C",
    "shortslow": "#AECF3E",
    "shoe": "#FFFFFF",
    "steel": "#5E9482",
    "pad": "#062E21",
    "plate": "#04231A",
    "shadow": "#44000000",  # ARGB for Android; drawn as rgba(0,0,0,0.27) in SVG
}

# Solid reference colors used for nearest-neighbor quantization (excluding alpha shadow).
QUANT_COLORS = [
    ("body", "#F6DFD0"),
    ("shade", "#DDBBA6"),
    ("far", "#C39D88"),
    ("hair", "#2B1A14"),
    ("prime", "#F0512A"),
    ("primehi", "#FFD5C6"),
    ("second", "#FF9B7D"),
    ("shorts", "#D3F75C"),
    ("shortslow", "#AECF3E"),
    ("shoe", "#FFFFFF"),
    ("steel", "#5E9482"),
    ("pad", "#062E21"),
    ("plate", "#04231A"),
]


def hex_to_rgb(h: str) -> np.ndarray:
    h = h.lstrip("#")
    return np.array([int(h[i : i + 2], 16) for i in (0, 2, 4)], dtype=np.float32)


def rgb_to_srgb_lab_approx(rgb: np.ndarray) -> np.ndarray:
    """Fast perceptual-ish weighted RGB -> linear + redmean-style scaling for clean color matching."""
    c = rgb / 255.0
    # sRGB to linear
    lin = np.where(c <= 0.04045, c / 12.92, ((c + 0.055) / 1.055) ** 2.4)
    # Linear RGB to CIE XYZ (D65)
    x = lin[..., 0] * 0.4124564 + lin[..., 1] * 0.3575761 + lin[..., 2] * 0.1804375
    y = lin[..., 0] * 0.2126729 + lin[..., 1] * 0.7151522 + lin[..., 2] * 0.0721750
    z = lin[..., 0] * 0.0193339 + lin[..., 1] * 0.1191920 + lin[..., 2] * 0.9503041
    # XYZ to Lab
    xyz = np.stack([x / 0.95047, y, z / 1.08883], axis=-1)
    eps = 216.0 / 24389.0
    kappa = 24389.0 / 27.0
    f = np.where(xyz > eps, np.cbrt(np.maximum(xyz, 0.0)), (kappa * xyz + 16.0) / 116.0)
    L = 116.0 * f[..., 1] - 16.0
    a = 500.0 * (f[..., 0] - f[..., 1])
    b = 200.0 * (f[..., 1] - f[..., 2])
    return np.stack([L, a, b], axis=-1)


def detect_background_rgb(arr: np.ndarray) -> np.ndarray:
    """Median of the four outer 24x24 corners to lock onto the exact flat background color."""
    h, w, _ = arr.shape
    m = max(8, min(24, h // 20, w // 20))
    samples = np.concatenate(
        [
            arr[:m, :m].reshape(-1, 3),
            arr[:m, -m:].reshape(-1, 3),
            arr[-m:, :m].reshape(-1, 3),
            arr[-m:, -m:].reshape(-1, 3),
        ],
        axis=0,
    )
    return np.median(samples, axis=0).astype(np.float32)


def quantize_and_key(img: Image.Image, bg_threshold: float = 16.0) -> tuple[np.ndarray, np.ndarray]:
    """Return (label_map [H, W] with -1=transparent, -2=ground shadow, 0..N-1=palette idx; color_names)."""
    raw = np.array(img.convert("RGB"), dtype=np.uint8)
    # Edge-preserving 5x5 median filter removes JPEG grain & mottling while keeping flat vector edges razor-sharp.
    rgb = np.stack([ndimage.median_filter(raw[..., c], size=5) for c in range(3)], axis=-1).astype(np.float32)
    h, w, _ = rgb.shape
    lab = rgb_to_srgb_lab_approx(rgb)

    bg_rgb = detect_background_rgb(rgb)
    bg_lab = rgb_to_srgb_lab_approx(bg_rgb.reshape(1, 1, 3))[0, 0]
    shadow_lab = rgb_to_srgb_lab_approx(hex_to_rgb("#063526").reshape(1, 1, 3))[0, 0]

    # Distance to background in CIE Lab
    d_bg = np.linalg.norm(lab - bg_lab, axis=-1)
    is_bg = d_bg < bg_threshold

    # Detect distinct dark-green floor shadow ONLY when clearly greener than neutral dark plates
    d_shadow = np.linalg.norm(lab - shadow_lab, axis=-1)
    y_grid = np.arange(h)[:, None]

    # Keep dark-pixel facial details (eyes, eyebrows, mouth line) from the un-filtered image so median smoothing never erases faces.
    raw_f = raw.astype(np.float32)
    raw_lab = rgb_to_srgb_lab_approx(raw_f)
    hair_idx = next(i for i, (n, _) in enumerate(QUANT_COLORS) if n == "hair")
    hair_lab = rgb_to_srgb_lab_approx(hex_to_rgb("#2B1A14").reshape(1, 1, 3))[0, 0]
    raw_is_hair_detail = (np.linalg.norm(raw_lab - hair_lab, axis=-1) < 22.0) & (raw_f[..., 0] > raw_f[..., 1] - 4)

    # Calibrate the lit/shade skin tones only if the image's bright skin peak differs noticeably from #F6DFD0
    quant_rgbs = [hex_to_rgb(hx) for _, hx in QUANT_COLORS]
    body_idx = next(i for i, (n, _) in enumerate(QUANT_COLORS) if n == "body")
    shade_idx = next(i for i, (n, _) in enumerate(QUANT_COLORS) if n == "shade")
    r_ch, g_ch, b_ch = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    skin_cand = rgb[
        (~is_bg)
        & (r_ch > 210)
        & (g_ch > 175)
        & (b_ch > 150)
        & ((r_ch - b_ch) > 18)
        & ((r_ch - b_ch) < 75)
    ]
    if skin_cand.shape[0] > 1000:
        q80 = np.percentile(skin_cand, 80, axis=0).astype(np.float32)
        shift = q80 - quant_rgbs[body_idx]
        if float(np.linalg.norm(shift)) > 14.0 and float(np.linalg.norm(shift)) < 45.0:
            quant_rgbs[body_idx] = np.clip(quant_rgbs[body_idx] + shift, 0, 255)
            quant_rgbs[shade_idx] = np.clip(quant_rgbs[shade_idx] + shift * 0.65, 0, 255)

    pal_labs = np.stack([rgb_to_srgb_lab_approx(c.reshape(1, 1, 3))[0, 0] for c in quant_rgbs])
    dists = np.linalg.norm(lab[..., None, :] - pal_labs[None, None, :, :], axis=-1)
    nearest = np.argmin(dists, axis=-1).astype(np.int32)

    # Restore crisp eyebrow/eye/mouth pixels only inside skin/head regions (never onto background or dark plates)
    far_idx = next(i for i, (n, _) in enumerate(QUANT_COLORS) if n == "far")
    skin_or_hair = np.isin(nearest, [body_idx, shade_idx, far_idx, hair_idx])
    nearest[raw_is_hair_detail & skin_or_hair] = hair_idx

    # Anti-aliased halo suppression right at the background boundary
    fg_mask = ~is_bg
    eroded = ndimage.binary_erosion(fg_mask, iterations=1)
    edge = fg_mask & (~eroded)
    green_pal_idx = {i for i, (n, _) in enumerate(QUANT_COLORS) if n in ("steel", "pad", "plate", "shorts", "shortslow")}
    min_dist_nearest = np.take_along_axis(dists, nearest[..., None], axis=-1)[..., 0]
    is_edge_fringe = edge & (d_bg < 28.0) & (min_dist_nearest > 14.0) & np.isin(nearest, list(green_pal_idx))
    is_bg = is_bg | is_edge_fringe

    labels = nearest
    labels[is_bg] = -1

    # Clean up incline-bench textured floor shadow: only replace pixels in the floor strip
    # if they are genuinely greener/darker than neutral bench upholstery; drop stray ground-shadow fringe.
    shadow_zone = (y_grid > int(h * 0.80)) & (~is_bg) & (d_shadow < 22.0) & (g_ch > r_ch + 12)
    shadow_zone = ndimage.binary_opening(shadow_zone, iterations=3)
    shadow_zone = ndimage.binary_closing(shadow_zone, iterations=5)
    labels[shadow_zone] = -2

    # Drop tiny isolated foreground specks (< 120 px)
    fg = labels != -1
    labeled_fg, num = ndimage.label(fg)
    if num > 0:
        sizes = ndimage.sum(fg, labeled_fg, range(1, num + 1))
        keep = np.zeros(num + 1, dtype=bool)
        for i, s in enumerate(sizes, start=1):
            if s >= 120:
                keep[i] = True
        labels[~keep[labeled_fg]] = -1

    # Drop small scattered dark pad/plate/shadow fragments in the floor strip (< 2500 px for shadow ovals, < 600 px for dark noise)
    pad_idx = next(i for i, (n, _) in enumerate(QUANT_COLORS) if n == "pad")
    plate_idx = next(i for i, (n, _) in enumerate(QUANT_COLORS) if n == "plate")
    floor_dark = (y_grid > int(h * 0.82)) & np.isin(labels, [pad_idx, plate_idx])
    fd_lbl, fd_num = ndimage.label(floor_dark)
    if fd_num > 0:
        fd_sizes = ndimage.sum(floor_dark, fd_lbl, range(1, fd_num + 1))
        for i, s in enumerate(fd_sizes, start=1):
            if s < 600:
                labels[fd_lbl == i] = -1

    # Also drop fragmented shadow blobs (< 2500 px) and keep the smooth main floor oval
    sh_lbl, sh_num = ndimage.label(labels == -2)
    if sh_num > 0:
        sh_sizes = ndimage.sum(labels == -2, sh_lbl, range(1, sh_num + 1))
        for i, s in enumerate(sh_sizes, start=1):
            if s < 2500:
                labels[sh_lbl == i] = -1

    # Restore exact small eyebrow/eye/mouth details directly after speckle dropping so faces stay alive!
    # (Skip far below the head: only preserve hair-color pixels enclosed within body/shade regions.)
    face_box = y_grid < int(h * 0.65)
    labels[face_box & raw_is_hair_detail & np.isin(labels, [body_idx, shade_idx])] = hair_idx

    return labels, [n for n, _ in QUANT_COLORS]


def transform_path(d: str, sx: float, sy: float, ox: float, oy: float) -> str:
    """Parse any SVG path (absolute or relative M/L/H/V/C/S/Q/Z), apply scale+translate, emit pure uppercase M/L/C/Q/Z."""
    tokens = re.findall(r"[MLHVCSQTmlhvcsqtZz]|-?\d*\.?\d+(?:e[-+]?\d+)?", d)
    out: list[str] = []
    i = 0
    cmd = ""
    cx = cy = 0.0
    sub_x = sub_y = 0.0
    prev_c2x = prev_c2y = 0.0
    prev_cmd = ""

    def fmt(x: float, y: float) -> str:
        return f"{x * sx + ox:.1f} {y * sy + oy:.1f}"

    while i < len(tokens):
        t = tokens[i]
        if t.isalpha():
            cmd = t
            i += 1
            if cmd in ("Z", "z"):
                out.append("Z")
                cx, cy = sub_x, sub_y
                prev_cmd = cmd
            continue

        rel = cmd.islower()
        u = cmd.upper()
        if u == "M":
            x, y = float(tokens[i]), float(tokens[i + 1])
            i += 2
            if rel and prev_cmd != "":
                x, y = cx + x, cy + y
            cx, cy = x, y
            sub_x, sub_y = x, y
            out.append(f"M{fmt(x, y)}")
            prev_cmd = u
            # Subsequent pairs after M/m are treated as implicit L/l
            cmd = "l" if rel else "L"
        elif u == "L":
            x, y = float(tokens[i]), float(tokens[i + 1])
            i += 2
            if rel:
                x, y = cx + x, cy + y
            cx, cy = x, y
            out.append(f"L{fmt(x, y)}")
            prev_cmd = u
        elif u == "H":
            x = float(tokens[i])
            i += 1
            if rel:
                x = cx + x
            cx = x
            out.append(f"L{fmt(cx, cy)}")
            prev_cmd = "L"
        elif u == "V":
            y = float(tokens[i])
            i += 1
            if rel:
                y = cy + y
            cy = y
            out.append(f"L{fmt(cx, cy)}")
            prev_cmd = "L"
        elif u == "C":
            x1, y1 = float(tokens[i]), float(tokens[i + 1])
            x2, y2 = float(tokens[i + 2]), float(tokens[i + 3])
            x, y = float(tokens[i + 4]), float(tokens[i + 5])
            i += 6
            if rel:
                x1, y1 = cx + x1, cy + y1
                x2, y2 = cx + x2, cy + y2
                x, y = cx + x, cy + y
            prev_c2x, prev_c2y = x2, y2
            cx, cy = x, y
            out.append(f"C{fmt(x1, y1)} {fmt(x2, y2)} {fmt(x, y)}")
            prev_cmd = u
        elif u == "S":
            x2, y2 = float(tokens[i]), float(tokens[i + 1])
            x, y = float(tokens[i + 2]), float(tokens[i + 3])
            i += 4
            if prev_cmd in ("C", "S"):
                x1, y1 = 2 * cx - prev_c2x, 2 * cy - prev_c2y
            else:
                x1, y1 = cx, cy
            if rel:
                x2, y2 = cx + x2, cy + y2
                x, y = cx + x, cy + y
            prev_c2x, prev_c2y = x2, y2
            cx, cy = x, y
            out.append(f"C{fmt(x1, y1)} {fmt(x2, y2)} {fmt(x, y)}")
            prev_cmd = u
        elif u == "Q":
            x1, y1 = float(tokens[i]), float(tokens[i + 1])
            x, y = float(tokens[i + 2]), float(tokens[i + 3])
            i += 4
            if rel:
                x1, y1 = cx + x1, cy + y1
                x, y = cx + x, cy + y
            cx, cy = x, y
            out.append(f"Q{fmt(x1, y1)} {fmt(x, y)}")
            prev_cmd = u
        else:
            raise ValueError(f"Unsupported SVG path command: {cmd}")
    return "".join(out)


def bake_translate(d: str, dx: float, dy: float) -> str:
    return transform_path(d, 1.0, 1.0, dx, dy)


def scale_translate_path(d: str, sx: float, sy: float, ox: float, oy: float) -> str:
    return transform_path(d, sx, sy, ox, oy)


def trace_layer_mask(mask: np.ndarray, filter_speckle: int = 8) -> list[str]:
    """Trace a boolean mask into smooth cubic Bezier path strings using vtracer binary mode."""
    if not mask.any():
        return []
    h, w = mask.shape
    # White background, black foreground for vtracer binary mode
    gray = np.where(mask, 0, 255).astype(np.uint8)
    rgba = np.stack([gray, gray, gray, np.full((h, w), 255, dtype=np.uint8)], axis=-1)
    cfg = vtracer.Config(
        clustering="binary",
        hierarchical="stacked",
        mode="spline",
        filter_speckle=filter_speckle,
        corner_threshold=55,
        length_threshold=4.0,
        max_iterations=10,
        splice_threshold=45,
        path_precision=1,
        optimize=1,
    )
    svg_text = cfg.convert_pixels(rgba.tobytes(), w, h)
    root = ET.fromstring(svg_text)
    paths: list[str] = []
    for elem in root.iter():
        if elem.tag.endswith("path"):
            d = elem.attrib.get("d", "")
            tr = elem.attrib.get("transform", "")
            dx = dy = 0.0
            m = re.search(r"translate\(\s*([-\d.]+)[ ,]+([-\d.]+)\s*\)", tr)
            if m:
                dx, dy = float(m.group(1)), float(m.group(2))
            d = bake_translate(d, dx, dy)
            if d.strip():
                paths.append(d)
    return paths


def vectorize_image(input_path: Path, bg_threshold: float = 16.0) -> list[tuple[str, str]]:
    """Return ordered list of (hex_color, path_data) scaled cleanly into 340x286."""
    img = Image.open(input_path)
    labels, names = quantize_and_key(img, bg_threshold=bg_threshold)
    h, w = labels.shape

    # Tight foreground bounding box for clean centering & generous uniform margin
    ys, xs = np.where(labels != -1)
    if len(xs) == 0:
        raise RuntimeError(f"No foreground pixels detected in {input_path}")
    x0, x1 = int(xs.min()), int(xs.max()) + 1
    y0, y1 = int(ys.min()), int(ys.max()) + 1
    pad = int(max(x1 - x0, y1 - y0) * 0.04)
    x0 = max(0, x0 - pad)
    y0 = max(0, y0 - pad)
    x1 = min(w, x1 + pad)
    y1 = min(h, y1 + pad)

    labels = labels[y0:y1, x0:x1]
    ch, cw = labels.shape

    # Compute uniform scale to fit nicely inside 340x286 (leaving ~10dp margin)
    target_w = WIDTH - 24
    target_h = HEIGHT - 20
    scale = min(target_w / cw, target_h / ch)
    ox = (WIDTH - cw * scale) / 2.0
    oy = (HEIGHT - ch * scale) / 2.0 + 2.0  # slight bottom anchor

    # Order layers cleanly:
    # 1. Ground shadow underneath
    # 2. All opaque foreground shapes traced as cutout/non-overlapping exact masks (or stacked back-to-front)
    # Using exact per-color binary masks with slight 1-pixel dilation for lower-area? Actually exact masks can leave hairline
    # anti-alias seams at curved boundaries; using hierarchical='cutout' in a single vtracer call prevents seams?
    # Better yet: draw a solid dark/base silhouette UNDERNEATH or run exact color-mode vtracer on the quantized RGBA PNG!
    # Let's test color-mode stacked vtracer on the quantized RGBA PNG directly — zero seams, minimal path count!
    rgba = np.zeros((ch, cw, 4), dtype=np.uint8)
    shadow_mask = labels == -2
    for idx, name in enumerate(names):
        m = labels == idx
        if not m.any():
            continue
        rgb = hex_to_rgb(PALETTE[name]).astype(np.uint8)
        rgba[m, :3] = rgb
        rgba[m, 3] = 255

    result: list[tuple[str, str]] = []
    # Shadow first (under everything)
    for d in trace_layer_mask(shadow_mask, filter_speckle=16):
        result.append((PALETTE["shadow"], scale_translate_path(d, scale, scale, ox, oy)))

    # Clean editorial smoothing: drop micro-speckles while preserving facial details via a dedicated small overlay pass.
    cfg = vtracer.Config(
        clustering="color-cluster",
        hierarchical="stacked",
        mode="spline",
        filter_speckle=16,
        color_precision=8,
        layer_difference=1,
        corner_threshold=55,
        length_threshold=4.5,
        max_iterations=10,
        splice_threshold=45,
        path_precision=1,
        optimize=1,
    )
    svg_text = cfg.convert_pixels(rgba.tobytes(), cw, ch)
    root = ET.fromstring(svg_text)
    pal_rgbs = {n: hex_to_rgb(PALETTE[n]) for n in names}
    for elem in root.iter():
        if not elem.tag.endswith("path"):
            continue
        d = elem.attrib.get("d", "")
        fill = elem.attrib.get("fill", "").strip()
        if not d or not fill.startswith("#"):
            continue
        # Snap vtracer's averaged color strictly back to the exact RepForge palette hex!
        frgb = hex_to_rgb(fill)
        best_name = min(pal_rgbs, key=lambda n: float(np.linalg.norm(frgb - pal_rgbs[n])))
        tr = elem.attrib.get("transform", "")
        dx = dy = 0.0
        m = re.search(r"translate\(\s*([-\d.]+)[ ,]+([-\d.]+)\s*\)", tr)
        if m:
            dx, dy = float(m.group(1)), float(m.group(2))
        baked = bake_translate(d, dx, dy)
        scaled = scale_translate_path(baked, scale, scale, ox, oy)
        result.append((PALETTE[best_name], scaled))

    # Overlay crisp fine dark hair/eyebrow/eye features (3–40 px islands dropped by filter_speckle=16 above)
    hair_idx = names.index("hair")
    hair_mask = labels == hair_idx
    h_lbl, h_num = ndimage.label(hair_mask)
    small_hair = np.zeros_like(hair_mask)
    if h_num > 0:
        h_sizes = ndimage.sum(hair_mask, h_lbl, range(1, h_num + 1))
        for i, s in enumerate(h_sizes, start=1):
            if 10 <= s <= 1600:
                small_hair[h_lbl == i] = True
    for d in trace_layer_mask(small_hair, filter_speckle=2):
        result.append((PALETTE["hair"], scale_translate_path(d, scale, scale, ox, oy)))

    return result


def write_svg(paths: list[tuple[str, str]], out_path: Path, bg: str = "#0B4A36") -> None:
    lines = [
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {WIDTH} {HEIGHT}" style="background:{bg}">'
    ]
    for color, d in paths:
        if len(color) == 9:
            alpha = int(color[1:3], 16) / 255.0
            web = f"#{color[3:]}"
            lines.append(f'  <path d="{d}" fill="{web}" fill-opacity="{alpha:.2f}"/>')
        else:
            lines.append(f'  <path d="{d}" fill="{color}"/>')
    lines.append("</svg>\n")
    out_path.write_text("\n".join(lines), encoding="utf-8")


def write_vector_xml(paths: list[tuple[str, str]], out_path: Path) -> None:
    lines = [
        '<?xml version="1.0" encoding="utf-8"?>',
        "<!-- Generated editorial vector illustration; palette matches FigureColors.kt. -->",
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        f'    android:width="{WIDTH}dp"',
        f'    android:height="{HEIGHT}dp"',
        f'    android:viewportWidth="{WIDTH}"',
        f'    android:viewportHeight="{HEIGHT}">',
    ]
    for color, d in paths:
        lines.append("    <path")
        lines.append(f'        android:fillColor="{color}"')
        lines.append(f'        android:pathData="{d}" />')
    lines.append("</vector>\n")
    out_path.write_text("\n".join(lines), encoding="utf-8")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("name", help="Exercise name, e.g. back_squat")
    parser.add_argument("input_png", type=Path)
    parser.add_argument("--bg-threshold", type=float, default=16.0)
    parser.add_argument("--write-xml", action="store_true")
    args = parser.parse_args()

    out_dir = Path("design/figures/out")
    out_dir.mkdir(parents=True, exist_ok=True)

    paths = vectorize_image(args.input_png, bg_threshold=args.bg_threshold)
    svg_path = out_dir / f"vec_{args.name}.svg"
    write_svg(paths, svg_path)
    print(f"Wrote {svg_path} ({len(paths)} paths, {svg_path.stat().st_size} bytes)")

    if args.write_xml:
        xml_path = Path("core/equipment/src/main/res/drawable") / f"figure_{args.name}.xml"
        write_vector_xml(paths, xml_path)
        print(f"Wrote {xml_path} ({xml_path.stat().st_size} bytes)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
