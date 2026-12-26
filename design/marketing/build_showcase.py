#!/usr/bin/env python3
"""Build RepForge README screenshots, hero banner, showcase MP4 and README GIF.

Uses genuine emulator screenshots from Preview CI (`screenshots-light/` and
`screenshots-dark/`), the repo's Google Sans Flex variable font and exact palette
tokens from RepForgeColors.kt. No synthetic UI or fabricated metrics.

Usage:
    uv run --no-project --with pillow --with numpy python design/marketing/build_showcase.py \
        --shots-dir <dir containing screenshots-light and screenshots-dark> \
        --out-dir docs/media \
        --version 0.6.0
"""

from __future__ import annotations

import argparse
import math
import shutil
import subprocess
import tempfile
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

REPO_ROOT = Path(__file__).resolve().parents[2]
FONT_PATH = REPO_ROOT / "core/designsystem/src/main/res/font/google_sans_flex.ttf"

# Exact tokens from core/designsystem/.../RepForgeColors.kt and web/style.css.
FOREST_DARK = (12, 27, 21)       # #0C1B15
FOREST_DEEP = (6, 40, 29)        # #06281D
FOREST_LIGHT = (223, 237, 228)   # #DFEDE4
LIME = (211, 247, 92)            # #D3F75C
INK_DARK = (226, 242, 232)       # #E2F2E8
MUTED_DARK = (170, 198, 182)
MUTED_LIGHT = (11, 74, 54)       # #0B4A36
LIFT_ORANGE = (255, 90, 31)      # #FF5A1F
LIFT_INK = (30, 7, 0)            # #1E0700
LIFT_SOFT = (255, 220, 206)
REST_BLUE = (88, 171, 255)       # #58ABFF
REST_INK = (0, 27, 58)           # #001B3A
REST_SOFT = (207, 230, 255)      # #CFE6FF
CORAL_CUT = (255, 131, 95)       # #FF835F


def load_font(size: int, weight: int = 700, width: int = 100) -> ImageFont.FreeTypeFont:
    font = ImageFont.truetype(str(FONT_PATH), size=size)
    try:
        axes = font.get_variation_axes()
        # Apply Google Sans Flex axes (opsz, wght, wdth, slnt, GRAD, ROND) when supported.
        values = []
        for ax in axes:
            name = ax["name"].decode("ascii", errors="ignore").lower()
            default = ax["default"]
            lo, hi = ax["minimum"], ax["maximum"]
            if "wght" in name or "weight" in name:
                values.append(max(lo, min(hi, weight)))
            elif "wdth" in name or "width" in name:
                values.append(max(lo, min(hi, width)))
            elif "opsz" in name or "optical" in name:
                values.append(max(lo, min(hi, size)))
            else:
                values.append(default)
        font.set_variation_by_axes(values)
    except Exception:
        pass
    return font


def ease_out_cubic(t: float) -> float:
    t = max(0.0, min(1.0, t))
    return 1.0 - (1.0 - t) ** 3


def ease_in_out_cubic(t: float) -> float:
    t = max(0.0, min(1.0, t))
    return 4 * t * t * t if t < 0.5 else 1 - ((-2 * t + 2) ** 3) / 2


def lerp_color(c1: tuple[int, int, int], c2: tuple[int, int, int], t: float) -> tuple[int, int, int]:
    t = max(0.0, min(1.0, t))
    return (
        int(c1[0] + (c2[0] - c1[0]) * t),
        int(c1[1] + (c2[1] - c1[1]) * t),
        int(c1[2] + (c2[2] - c1[2]) * t),
    )


def dot_canvas(
    size: tuple[int, int],
    bg: tuple[int, int, int],
    dot_color: tuple[int, int, int, int],
    spacing: int = 34,
    radius: int = 2,
) -> Image.Image:
    base = Image.new("RGBA", size, bg + (255,))
    overlay = Image.new("RGBA", size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(overlay)
    w, h = size
    for y in range(spacing // 2, h, spacing):
        for x in range(spacing // 2, w, spacing):
            draw.ellipse((x - radius, y - radius, x + radius, y + radius), fill=dot_color)
    return Image.alpha_composite(base, overlay)


def draw_brand_mark(
    canvas: Image.Image,
    x: int,
    y: int,
    size: int,
    mark_color: tuple[int, int, int] = LIME,
    cut_color: tuple[int, int, int] = CORAL_CUT,
) -> None:
    """Draw the exact RepForge R mark from web/mark.svg."""
    scale = size / 108.0

    def pt(px: float, py: float) -> tuple[float, float]:
        return (x + px * scale, y + py * scale)

    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    draw = ImageDraw.Draw(layer)
    outer = [
        pt(20, 22), pt(76, 22), pt(88, 34), pt(80, 42), pt(48, 42), pt(48, 49),
        pt(67, 49), pt(75, 51), pt(80, 57), pt(82, 65), pt(80, 73), pt(74, 79),
        pt(85, 88), pt(64, 88), pt(52, 74), pt(48, 74), pt(48, 88), pt(28, 88),
        pt(28, 42), pt(20, 42),
    ]
    draw.polygon(outer, fill=mark_color + (255,))
    hole = [
        pt(48, 58), pt(66, 58), pt(70, 60), pt(72, 64), pt(70, 68), pt(65, 70), pt(48, 70),
    ]
    draw.polygon(hole, fill=(0, 0, 0, 0))
    cut = [pt(68, 22), pt(76, 22), pt(88, 34), pt(80, 42), pt(72, 42), pt(81, 34)]
    draw.polygon(cut, fill=cut_color + (255,))
    canvas.alpha_composite(layer)


def trim_nav_bar(img: Image.Image) -> Image.Image:
    """Keep the full phone screen content; optionally leave status bar clean."""
    # Android 3-button nav bar on 1080x2400 is the bottom ~126px. Trim it for clean showcase bezels.
    w, h = img.size
    if (w, h) == (1080, 2400):
        return img.crop((0, 0, w, h - 126))
    return img


def make_phone_frame(
    screenshot_path: Path,
    height: int,
    bezel_color: tuple[int, int, int] = (14, 18, 17),
    ring_color: tuple[int, int, int, int] = (255, 255, 255, 34),
) -> Image.Image:
    """Render a real screenshot inside a minimal flat phone bezel with soft contact shadow."""
    raw = Image.open(screenshot_path).convert("RGBA")
    shot = trim_nav_bar(raw)
    bezel = max(6, int(height * 0.015))
    inner_h = height - 2 * bezel
    inner_w = int(inner_h * shot.width / shot.height)
    shot = shot.resize((inner_w, inner_h), Image.Resampling.LANCZOS)

    outer_w = inner_w + 2 * bezel
    outer_h = inner_h + 2 * bezel
    inner_r = max(12, int(inner_w * 0.095))
    outer_r = inner_r + bezel

    # Rounded mask for screenshot content.
    mask = Image.new("L", (inner_w, inner_h), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, inner_w - 1, inner_h - 1), radius=inner_r, fill=255)

    pad = max(24, int(height * 0.08))
    card = Image.new("RGBA", (outer_w + 2 * pad, outer_h + 2 * pad), (0, 0, 0, 0))

    # Shadow layer.
    shadow = Image.new("RGBA", card.size, (0, 0, 0, 0))
    s_draw = ImageDraw.Draw(shadow)
    sy = int(pad * 0.32)
    s_draw.rounded_rectangle(
        (pad, pad + sy, pad + outer_w - 1, pad + outer_h + sy - 1),
        radius=outer_r,
        fill=(0, 0, 0, 96),
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(radius=max(10, int(height * 0.032))))
    card.alpha_composite(shadow)

    # Outer bezel body.
    b_draw = ImageDraw.Draw(card)
    b_draw.rounded_rectangle(
        (pad, pad, pad + outer_w - 1, pad + outer_h - 1),
        radius=outer_r,
        fill=bezel_color + (255,),
        outline=ring_color,
        width=2,
    )
    card.paste(shot, (pad + bezel, pad + bezel), mask)
    return card


def paste_centered(
    canvas: Image.Image,
    sprite: Image.Image,
    cx: float,
    cy: float,
    angle: float = 0.0,
    opacity: float = 1.0,
) -> None:
    if opacity <= 0.001:
        return
    im = sprite
    if abs(angle) > 0.05:
        im = im.rotate(angle, resample=Image.Resampling.BICUBIC, expand=True)
    if opacity < 0.999:
        r, g, b, a = im.split()
        a = a.point(lambda px: int(px * opacity))
        im = Image.merge("RGBA", (r, g, b, a))
    canvas.alpha_composite(im, (int(cx - im.width / 2), int(cy - im.height / 2)))


def shot_path(shots_dir: Path, theme: str, name: str) -> Path:
    candidates = [
        shots_dir / f"screenshots-{theme}" / f"{theme}-{name}.png",
        shots_dir / f"{theme}-{name}.png",
    ]
    for path in candidates:
        if path.exists():
            return path
    raise FileNotFoundError(f"Missing screenshot {theme}-{name}.png in {shots_dir}")


def build_hero(shots_dir: Path, out_dir: Path, version: str) -> None:
    w, h = 1440, 760
    canvas = dot_canvas((w, h), FOREST_DARK, (211, 247, 92, 22), spacing=36, radius=2)
    draw = ImageDraw.Draw(canvas)

    # Subtle diagonal ambient glow behind phones (forest -> lime hint, restrained).
    glow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    g_draw = ImageDraw.Draw(glow)
    g_draw.ellipse((680, 90, 1480, 860), fill=(18, 72, 52, 120))
    glow = glow.filter(ImageFilter.GaussianBlur(95))
    canvas.alpha_composite(glow)

    # Left column typography.
    draw_brand_mark(canvas, 54, 122, 84, mark_color=LIME, cut_color=CORAL_CUT)
    f_title = load_font(104, weight=850, width=92)
    f_sub = load_font(31, weight=520, width=100)
    f_meta = load_font(20, weight=620, width=100)

    draw.text((60, 226), "RepForge", font=f_title, fill=INK_DARK)
    draw.text((62, 352), "Load plates straight onto the bar.", font=f_sub, fill=LIME)
    draw.text((62, 396), "Lift in orange. Rest in blue.", font=f_sub, fill=INK_DARK)
    draw.text((62, 440), "Every record stays on your phone.", font=f_sub, fill=MUTED_DARK)

    # Quiet factual tags (composited cleanly on an RGBA overlay so alpha is preserved).
    pills = [f"v{version}", "Android 9+", "Wear OS 3+", "Apache-2.0"]
    pill_layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    p_draw = ImageDraw.Draw(pill_layer)
    px = 62
    py = 524
    for text in pills:
        bb = p_draw.textbbox((0, 0), text, font=f_meta)
        tw = bb[2] - bb[0]
        pw, ph = tw + 28, 42
        is_ver = text.startswith("v")
        fill = LIME + (255,) if is_ver else (24, 50, 39, 255)
        outline = LIME + (255,) if is_ver else (66, 108, 88, 255)
        fg = FOREST_DEEP if is_ver else INK_DARK
        p_draw.rounded_rectangle((px, py, px + pw, py + ph), radius=ph // 2, fill=fill, outline=outline, width=1)
        p_draw.text((px + pw / 2, py + ph / 2), text, font=f_meta, fill=fg, anchor="mm")
        px += pw + 10
    canvas.alpha_composite(pill_layer)

    # Right column: 4 fanned real phone screenshots (Today, Load, Lift, Rest) with readable faces.
    phones = [
        (shot_path(shots_dir, "light", "03-today"), 410, 710, 448, -4.5),
        (shot_path(shots_dir, "light", "06-load"), 440, 898, 382, -1.5),
        (shot_path(shots_dir, "light", "07-lift"), 440, 1094, 396, 1.5),
        (shot_path(shots_dir, "light", "08-rest"), 420, 1294, 444, 4.5),
    ]
    for path, ph_h, cx, cy, angle in phones:
        frame = make_phone_frame(path, ph_h, bezel_color=(10, 16, 14), ring_color=(211, 247, 92, 48))
        paste_centered(canvas, frame, cx, cy, angle=angle)

    out = out_dir / "hero.png"
    canvas.convert("RGB").save(out, format="PNG", optimize=True)
    print(f"wrote {out} ({out.stat().st_size // 1024} KB)")


def build_strip(
    shots: list[tuple[Path, str, str]],
    bg: tuple[int, int, int],
    dot_color: tuple[int, int, int, int],
    heading: str,
    subheading: str,
    heading_color: tuple[int, int, int],
    sub_color: tuple[int, int, int],
    label_color: tuple[int, int, int],
    out_path: Path,
    bezel_color: tuple[int, int, int],
    ring_color: tuple[int, int, int, int],
) -> None:
    w, h = 1600, 940
    canvas = dot_canvas((w, h), bg, dot_color, spacing=36, radius=2)
    draw = ImageDraw.Draw(canvas)

    f_h = load_font(54, weight=820, width=96)
    f_sub = load_font(24, weight=500, width=100)
    f_lbl = load_font(24, weight=700, width=100)
    f_cap = load_font(19, weight=500, width=100)

    draw.text((70, 52), heading, font=f_h, fill=heading_color)
    draw.text((72, 122), subheading, font=f_sub, fill=sub_color)

    n = len(shots)
    slot_w = (w - 100) / n
    phone_h = 620
    cy = 505

    for idx, (path, label, caption) in enumerate(shots):
        cx = 50 + slot_w * (idx + 0.5)
        frame = make_phone_frame(path, phone_h, bezel_color=bezel_color, ring_color=ring_color)
        paste_centered(canvas, frame, cx, cy)
        bb1 = draw.textbbox((0, 0), label, font=f_lbl)
        draw.text((cx - (bb1[2] - bb1[0]) / 2, 838), label, font=f_lbl, fill=label_color)
        bb2 = draw.textbbox((0, 0), caption, font=f_cap)
        draw.text((cx - (bb2[2] - bb2[0]) / 2, 872), caption, font=f_cap, fill=sub_color)

    canvas.convert("RGB").save(out_path, format="PNG", optimize=True)
    print(f"wrote {out_path} ({out_path.stat().st_size // 1024} KB)")


def build_video_and_gif(shots_dir: Path, out_dir: Path, version: str) -> None:
    w, h = 1280, 720
    fps = 24
    # Pre-build crisp assets once so rendering ~408 frames is fast.
    p_today = make_phone_frame(shot_path(shots_dir, "light", "03-today"), 580, (12, 18, 16), (211, 247, 92, 55))
    p_load = make_phone_frame(shot_path(shots_dir, "light", "06-load"), 580, (12, 18, 16), (6, 40, 29, 60))
    p_lift = make_phone_frame(shot_path(shots_dir, "light", "07-lift"), 580, (24, 10, 4), (30, 7, 0, 65))
    p_rest = make_phone_frame(shot_path(shots_dir, "light", "08-rest"), 580, (6, 22, 42), (0, 27, 58, 65))
    p_ex = make_phone_frame(shot_path(shots_dir, "light", "16-exercise"), 500, (10, 14, 13), (211, 247, 92, 42))
    p_food = make_phone_frame(shot_path(shots_dir, "dark", "20-food"), 500, (10, 14, 13), (211, 247, 92, 42))
    p_you = make_phone_frame(shot_path(shots_dir, "dark", "27-you"), 540, (10, 14, 13), (211, 247, 92, 60))

    # Pre-render dot backgrounds for speed.
    bg_dark = dot_canvas((w, h), FOREST_DARK, (211, 247, 92, 20), spacing=34, radius=2)
    bg_light = dot_canvas((w, h), FOREST_LIGHT, (6, 40, 29, 20), spacing=34, radius=2)
    bg_orange = dot_canvas((w, h), LIFT_ORANGE, (30, 7, 0, 22), spacing=34, radius=2)
    bg_blue = dot_canvas((w, h), REST_BLUE, (0, 27, 58, 22), spacing=34, radius=2)

    f_big = load_font(86, weight=850, width=92)
    f_scene = load_font(62, weight=830, width=94)
    f_sub = load_font(28, weight=540, width=100)
    f_kicker = load_font(20, weight=740, width=108)

    # Timeline (seconds): 17.0s total.
    # 0.0-2.6   Intro + Today
    # 2.6-5.4   Load plates
    # 5.4-8.2   Orange lift room
    # 8.2-11.0  Blue rest room
    # 11.0-14.4 Dark trio: Muscle map, USDA food, Training grid
    # 14.4-17.0 Closing card
    duration = 17.0
    total_frames = int(duration * fps)

    with tempfile.TemporaryDirectory() as tmp:
        tmp_path = Path(tmp)
        for i in range(total_frames):
            t = i / fps

            if t < 2.6:
                u = ease_out_cubic(t / 0.7)
                frame = bg_dark.copy()
                draw = ImageDraw.Draw(frame)
                draw_brand_mark(frame, 88, 175 - int(22 * (1 - u)), 74, LIME, CORAL_CUT)
                draw.text((92, 270), "RepForge", font=f_big, fill=INK_DARK)
                draw.text((94, 376), "Strength and food log.", font=f_sub, fill=LIME)
                draw.text((94, 418), "No account. Local only.", font=f_sub, fill=MUTED_DARK)
                y_off = int(120 * (1 - u))
                paste_centered(frame, p_today, 930, 368 + y_off, angle=-2.0 + 2.0 * u, opacity=min(1.0, t / 0.35))

            elif t < 5.4:
                lt = t - 2.6
                u = ease_out_cubic(lt / 0.55)
                frame = bg_light.copy()
                draw = ImageDraw.Draw(frame)
                draw.text((92, 198), "PLAN & LOAD", font=f_kicker, fill=MUTED_LIGHT)
                draw.text((88, 236), "Plates right\non the bar.", font=f_scene, fill=FOREST_DEEP)
                draw.text((92, 410), "Warm-up, working, drop\nand failure sets.", font=f_sub, fill=MUTED_LIGHT)
                y_off = int(90 * (1 - u))
                paste_centered(frame, p_load, 920, 365 + y_off, angle=2.0 * (1 - u), opacity=1.0)
                if lt < 0.35:
                    frame = Image.blend(bg_dark, frame, ease_in_out_cubic(lt / 0.35))

            elif t < 8.2:
                lt = t - 5.4
                u = ease_out_cubic(lt / 0.5)
                frame = bg_orange.copy()
                draw = ImageDraw.Draw(frame)
                draw.text((92, 206), "SET IN PROGRESS", font=f_kicker, fill=LIFT_INK)
                draw.text((88, 244), "Orange room:\nlift.", font=f_scene, fill=LIFT_INK)
                draw.text((92, 418), "Big numbers. One-tap Done.\nNotification actions built in.", font=f_sub, fill=(66, 18, 2))
                scale_shift = int(20 * math.sin(min(1.0, lt / 2.8) * math.pi))
                paste_centered(frame, p_lift, 920, 375 - scale_shift + int(70 * (1 - u)))
                if lt < 0.30:
                    frame = Image.blend(bg_light, frame, ease_in_out_cubic(lt / 0.30))

            elif t < 11.0:
                lt = t - 8.2
                u = ease_out_cubic(lt / 0.5)
                frame = bg_blue.copy()
                draw = ImageDraw.Draw(frame)
                draw.text((92, 206), "RECOVERY", font=f_kicker, fill=REST_INK)
                draw.text((88, 244), "Blue room:\nrest.", font=f_scene, fill=REST_INK)
                draw.text((92, 418), "Exact-alarm countdown.\nRings even after Android\ncloses the app.", font=f_sub, fill=(10, 46, 86))
                paste_centered(frame, p_rest, 920, 365 + int(70 * (1 - u)))
                if lt < 0.30:
                    frame = Image.blend(bg_orange, frame, ease_in_out_cubic(lt / 0.30))

            elif t < 14.4:
                lt = t - 11.0
                u1 = ease_out_cubic(lt / 0.55)
                u2 = ease_out_cubic(max(0.0, lt - 0.12) / 0.55)
                u3 = ease_out_cubic(max(0.0, lt - 0.24) / 0.55)
                frame = bg_dark.copy()
                draw = ImageDraw.Draw(frame)
                draw.text((640, 56), "EVERYTHING IN ONE LOCAL LOG", font=f_kicker, fill=LIME, anchor="mm")
                draw.text(
                    (640, 96),
                    "Muscle map · USDA food diary · 20-week grid",
                    font=f_sub,
                    fill=INK_DARK,
                    anchor="mm",
                )
                paste_centered(frame, p_ex, 315, 420 + int(85 * (1 - u1)), angle=-4.0, opacity=u1)
                paste_centered(frame, p_food, 965, 420 + int(85 * (1 - u3)), angle=4.0, opacity=u3)
                paste_centered(frame, p_you, 640, 412 + int(65 * (1 - u2)), angle=0.0, opacity=u2)
                if lt < 0.32:
                    frame = Image.blend(bg_blue, frame, ease_in_out_cubic(lt / 0.32))

            else:
                lt = t - 14.4
                u = ease_out_cubic(lt / 0.55)
                frame = bg_dark.copy()
                draw = ImageDraw.Draw(frame)
                draw_brand_mark(frame, 640 - 46, 178 - int(18 * (1 - u)), 92, LIME, CORAL_CUT)
                draw.text((640, 342), f"RepForge {version}", font=f_big, fill=INK_DARK, anchor="mm")
                draw.text((640, 428), "Free. Apache-2.0. No account.", font=f_sub, fill=LIME, anchor="mm")
                draw.text(
                    (640, 480),
                    "Android 9+  ·  Wear OS 3+  ·  github.com/arfaouiahmed1/RepForge",
                    font=load_font(22, weight=540, width=100),
                    fill=MUTED_DARK,
                    anchor="mm",
                )
                if lt < 0.32:
                    frame = Image.blend(bg_dark, frame, 1.0)

            frame.convert("RGB").save(tmp_path / f"f_{i:04d}.png", format="PNG")

        mp4_out = out_dir / "repforge-demo.mp4"
        gif_out = out_dir / "repforge-demo.gif"
        palette = tmp_path / "palette.png"

        subprocess.run(
            [
                "ffmpeg", "-y", "-loglevel", "error",
                "-framerate", str(fps),
                "-i", str(tmp_path / "f_%04d.png"),
                "-c:v", "libx264", "-pix_fmt", "yuv420p",
                "-preset", "medium", "-crf", "22",
                "-movflags", "+faststart",
                str(mp4_out),
            ],
            check=True,
        )
        # Compact README GIF: 640px wide, 10 fps, diff palette.
        subprocess.run(
            [
                "ffmpeg", "-y", "-loglevel", "error",
                "-i", str(mp4_out),
                "-vf", "fps=10,scale=640:-1:flags=lanczos,palettegen=max_colors=128:stats_mode=diff",
                str(palette),
            ],
            check=True,
        )
        subprocess.run(
            [
                "ffmpeg", "-y", "-loglevel", "error",
                "-i", str(mp4_out),
                "-i", str(palette),
                "-lavfi", "fps=10,scale=640:-1:flags=lanczos [x]; [x][1:v] paletteuse=dither=bayer:bayer_scale=4",
                str(gif_out),
            ],
            check=True,
        )
        print(f"wrote {mp4_out} ({mp4_out.stat().st_size // 1024} KB)")
        print(f"wrote {gif_out} ({gif_out.stat().st_size // 1024} KB)")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--shots-dir", type=Path, required=True)
    parser.add_argument("--out-dir", type=Path, default=REPO_ROOT / "docs/media")
    parser.add_argument("--version", default="0.6.0")
    args = parser.parse_args()

    if not shutil.which("ffmpeg"):
        raise SystemExit("ffmpeg not found on PATH")

    args.out_dir.mkdir(parents=True, exist_ok=True)
    build_hero(args.shots_dir, args.out_dir, args.version)
    build_strip(
        shots=[
            (shot_path(args.shots_dir, "light", "03-today"), "Today", "Next lift and week strip"),
            (shot_path(args.shots_dir, "light", "06-load"), "Load", "Plates, set type and goal"),
            (shot_path(args.shots_dir, "light", "07-lift"), "Lift", "Orange room, giant readout"),
            (shot_path(args.shots_dir, "light", "08-rest"), "Rest", "Blue room, exact countdown"),
        ],
        bg=FOREST_LIGHT,
        dot_color=(6, 40, 29, 22),
        heading="One workout, start to finish",
        subheading="Light theme with the default Forge palette and Dots canvas.",
        heading_color=FOREST_DEEP,
        sub_color=MUTED_LIGHT,
        label_color=FOREST_DEEP,
        out_path=args.out_dir / "workout-flow.png",
        bezel_color=(12, 18, 16),
        ring_color=(6, 40, 29, 55),
    )
    build_strip(
        shots=[
            (shot_path(args.shots_dir, "light", "16-exercise"), "Exercise", "Editorial art and muscle map"),
            (shot_path(args.shots_dir, "dark", "20-food"), "Food", "Offline USDA diary and target"),
            (shot_path(args.shots_dir, "dark", "24-strength"), "Stats", "e1RM, range forecast and volume"),
            (shot_path(args.shots_dir, "dark", "27-you"), "You", "20-week grid and body weight"),
        ],
        bg=FOREST_DARK,
        dot_color=(211, 247, 92, 20),
        heading="Dark theme, all local",
        subheading="Six colour palettes, five backgrounds and variable font width.",
        heading_color=INK_DARK,
        sub_color=MUTED_DARK,
        label_color=LIME,
        out_path=args.out_dir / "features-dark.png",
        bezel_color=(10, 14, 13),
        ring_color=(211, 247, 92, 42),
    )
    build_video_and_gif(args.shots_dir, args.out_dir, args.version)


if __name__ == "__main__":
    main()
