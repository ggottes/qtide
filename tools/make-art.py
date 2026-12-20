#!/usr/bin/env python3
"""Draws Qtide's brand art, so the pictures are reproducible and reviewable.

    python tools/make-art.py

Writes:
  docs/assets/qtide-icon.png            512x512 app icon: the white mark on an ink tile
  docs/assets/qtide-logo.png            monochrome lockup: mark + QTIDE in Anton (for dark backgrounds)
  docs/assets/qtide-logo-light.png      monochrome lockup: mark + QTIDE in Anton (for light backgrounds)
  docs/assets/mochy/icon-<service>.png  512x512 Mochy web-module icons (deezer, qobuz, tidal, apple, amazon, pool)
  docs/assets/mochy/banner.png          1200x600 Mochy web-module banner

Qtide has one logo: the white Q mark (ring, play triangle, wave tail) on the ink tile. The
launcher icon layers (ic_launcher_background/foreground/monochrome.xml), the website favicon,
the wordmark PNGs and the README all use the same mark at the proportions defined here.

The adaptive icon foreground and monochrome layers are scaled from the same numbers: the
visible 72 dp launcher tile maps the 108 dp viewport, so the mark uses outer radius
0.288 * 72 = 20.736 dp with its bounding box centred on (54, 54); the ring centre sits at
(51.16, 51.16) because the tail extends to the lower right.

The docs/assets/mochy files are the copies published under assets/brand in the public
ggottes/qtide-old repository, which is where Mochy's manifest points (jsDelivr).

Mochy takes a square icon (512 is plenty) and a wide banner whose bottom third stays calm
(the icon and the module's name sit over it) and takes the page tint from the banner.
The mark is the Qtide "Q": a ring with a play triangle in its counter and a wave tail.

Needs `skia-python` and the Segoe UI fonts shipped with Windows (falls back to Skia's
default typeface elsewhere).
"""

from __future__ import annotations

import math
import re
import sys
from pathlib import Path

import skia

HERE = Path(__file__).resolve().parent
APP = HERE.parent
OUT = APP / "docs" / "assets"
MOCHY_OUT = OUT / "mochy"
SERVICE_SVGS = OUT / "services"

INK = "0B0F14"
TEAL = "2BD4C4"
VIOLET = "7658F5"
WHITE = "FFFFFF"

SERVICE_ACCENTS = {
    "deezer": "A238FF",
    "qobuz": "1E6BFF",
    "tidal": "39D5C8",
    "apple": "FC3C44",
    "amazon": "46C3FF",
}

FONT_CANDIDATES = (
    r"C:\Windows\Fonts\segoeuisl.ttf",
    r"C:\Windows\Fonts\segoeuil.ttf",
    r"C:\Windows\Fonts\segoeui.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-ExtraLight.ttf",
)


def color(hex_rgb: str, alpha: int = 255) -> int:
    value = hex_rgb.lstrip("#")
    r, g, b = (int(value[i : i + 2], 16) for i in (0, 2, 4))
    return skia.ColorSetARGB(alpha, r, g, b)


def load_typeface() -> skia.Typeface:
    for path in FONT_CANDIDATES:
        if Path(path).exists():
            face = skia.Typeface.MakeFromFile(path)
            if face is not None:
                return face
    return skia.Typeface("Segoe UI", skia.FontStyle(300, 5, skia.FontStyle.kUpright_Slant))


TYPEFACE = load_typeface()

# The site's display face (Anton, SIL OFL) lives next to this script so the wordmark
# renders the same lettering the website uses.
ANTON_TTF = HERE / "fonts" / "Anton-Regular.ttf"
ANTON = skia.Typeface.MakeFromFile(str(ANTON_TTF)) if ANTON_TTF.exists() else TYPEFACE

SITE_INK = "0A0A0A"
SITE_PAPER = "F4F4F0"

# Bounding box of the mark relative to its outer radius: the ring reaches one radius to
# the upper-left, the round tail cap reaches 1.27381 radii to the lower-right
# (tail end 23/21 + cap 3.75/21).
MARK_BBOX = 47.75 / 21.0


def fill_paint(shader: skia.Shader | None = None, alpha: int = 255, hex_rgb: str = WHITE) -> skia.Paint:
    paint = skia.Paint(AntiAlias=True, Color=color(hex_rgb, alpha))
    if shader is not None:
        paint.setShader(shader)
    return paint


def stroke_paint(hex_rgb: str, width: float, alpha: int = 255, cap: skia.Paint.Cap = skia.Paint.kRound_Cap) -> skia.Paint:
    paint = skia.Paint(AntiAlias=True, Color=color(hex_rgb, alpha))
    paint.setStyle(skia.Paint.kStroke_Style)
    paint.setStrokeWidth(width)
    paint.setStrokeCap(cap)
    paint.setStrokeJoin(skia.Paint.kRound_Join)
    return paint


def rect(x: float, y: float, w: float, h: float) -> skia.Rect:
    return skia.Rect.MakeXYWH(x, y, w, h)


def draw_glow(canvas: skia.Canvas, cx: float, cy: float, radius: float, hex_rgb: str, alpha: int) -> None:
    """A soft radial light: the shader already fades to zero, so no blur pass is needed."""
    shader = skia.GradientShader.MakeRadial(
        skia.Point(cx, cy),
        radius,
        [color(hex_rgb, alpha), color(hex_rgb, 0)],
        [0.0, 1.0],
    )
    canvas.drawRect(rect(cx - radius, cy - radius, radius * 2, radius * 2), fill_paint(shader=shader))


def draw_mark(canvas: skia.Canvas, cx: float, cy: float, outer_radius: float, tail_hex: str = WHITE, ink_hex: str = WHITE) -> None:
    """The Qtide mark: a ring, a play triangle inside it and a wave tail running out at 45°."""
    scale = outer_radius / 21.0
    thickness = 7.5 * scale
    canvas.drawCircle(cx, cy, outer_radius - thickness / 2.0, stroke_paint(ink_hex, thickness))

    play = skia.Path()
    play.moveTo(cx - 4.0 * scale, cy - 7.5 * scale)
    play.lineTo(cx - 4.0 * scale, cy + 7.5 * scale)
    play.lineTo(cx + 8.5 * scale, cy)
    play.close()
    canvas.drawPath(play, fill_paint(hex_rgb=ink_hex))
    canvas.drawPath(play, stroke_paint(ink_hex, 2.2 * scale))

    tail_start = outer_radius * 0.7071
    tail_end = 23.0 * scale
    tail = stroke_paint(tail_hex, thickness)
    canvas.drawLine(cx + tail_start, cy + tail_start, cx + tail_end, cy + tail_end, tail)


def draw_centered_mark(canvas: skia.Canvas, left: float, top: float, outer_radius: float, ink_hex: str, tail_hex: str | None = None) -> None:
    """Draws the mark so its visible bounding box starts at [left], [top]."""
    draw_mark(canvas, left + outer_radius, top + outer_radius, outer_radius, tail_hex=tail_hex or ink_hex, ink_hex=ink_hex)


def text_width(font: skia.Font, text: str, tracking: float) -> float:
    return sum(font.measureText(ch) for ch in text) + tracking * max(0, len(text) - 1)


def draw_wordmark(
    canvas: skia.Canvas,
    cx: float,
    center_y: float,
    text: str,
    size: float,
    hex_rgb: str,
    tracking: float,
    alpha: int = 255,
    left: float | None = None,
    typeface: skia.Typeface | None = None,
) -> float:
    """Draws the wordmark centred on [cx] (or starting at [left]); returns its width."""
    font = skia.Font(typeface or TYPEFACE, size)
    font.setSubpixel(True)
    font.setEdging(skia.Font.Edging.kAntiAlias)
    width = text_width(font, text, tracking)
    x = left if left is not None else cx - width / 2.0
    metrics = font.getMetrics()
    baseline = center_y + metrics.fCapHeight / 2.0
    paint = fill_paint(hex_rgb=hex_rgb, alpha=alpha)
    for ch in text:
        canvas.drawString(ch, x, baseline, font, paint)
        x += font.measureText(ch) + tracking
    return width


def draw_wave(
    canvas: skia.Canvas,
    x0: float,
    x1: float,
    y: float,
    amplitude: float,
    cycles: float,
    hex_rgb: str,
    stroke_width: float,
    alpha: int = 255,
) -> None:
    path = skia.Path()
    steps = 160
    for i in range(steps + 1):
        t = i / steps
        x = x0 + (x1 - x0) * t
        phase = t * cycles * 6.283185307
        # fade the ends to zero so the line dissolves instead of stopping
        fade = min(1.0, min(t, 1.0 - t) * 8.0)
        py = y + amplitude * fade * (0.55 * math.sin(phase) + 0.45 * math.sin(phase * 0.53 + 0.8))
        if i == 0:
            path.moveTo(x, py)
        else:
            path.lineTo(x, py)
    canvas.drawPath(path, stroke_paint(hex_rgb, stroke_width, alpha))


def glyph_image(service: str, size: int) -> skia.Image:
    """The service glyph as white art on a transparent square (the SVG's background tile removed)."""
    svg = (SERVICE_SVGS / f"{service}.svg").read_text(encoding="utf-8")
    svg = re.sub(r"<rect\b[^>]*/>", "", svg, count=1)
    # SVGDOM lays the viewBox out inside the svg's width/height attributes, so scale by the
    # declared width (the three docs SVGs declare 64 even when the viewBox is 180).
    width = re.search(r'\bwidth="([0-9.]+)"', svg)
    if width is None or "viewBox" not in svg:
        raise SystemExit(f"{service}.svg needs a width and a viewBox")
    source_w = float(width.group(1))
    surface = skia.Surface(size, size)
    canvas = surface.getCanvas()
    canvas.clear(skia.ColorTRANSPARENT)
    scale = size / source_w
    canvas.scale(scale, scale)
    stream = skia.MemoryStream(skia.Data.MakeWithCopy(svg.encode("utf-8")))
    dom = skia.SVGDOM.MakeFromStream(stream)
    dom.render(canvas)
    return surface.makeImageSnapshot()


def draw_service_tile(canvas: skia.Canvas, service: str, x: float, y: float, size: float, accent: str) -> None:
    radius = size * 0.24
    tile_colors = {
        "deezer": ("A238FF", "7A1FE0"),
        "qobuz": ("2E7CFF", "1450D6"),
        "tidal": ("182131", "0B0F18"),
        "apple": ("FC3C44", "C4182E"),
        "amazon": ("46C3FF", "0F7FB3"),
    }[service]
    shader = skia.GradientShader.MakeLinear(
        [skia.Point(x, y), skia.Point(x + size, y + size)],
        [color(tile_colors[0]), color(tile_colors[1])],
    )
    canvas.drawRRect(skia.RRect.MakeRectXY(rect(x, y, size, size), radius, radius), fill_paint(shader=shader))
    if service == "tidal":
        border = stroke_paint(WHITE, 2.0, 64)
        canvas.drawRRect(skia.RRect.MakeRectXY(rect(x, y, size, size), radius, radius), border)
    glyph = glyph_image(service, int(round(size)))
    canvas.drawImageRect(
        glyph,
        rect(0, 0, glyph.width(), glyph.height()),
        rect(x, y, size, size),
        skia.SamplingOptions(skia.FilterMode.kLinear),
        fill_paint(),
    )


def draw_pool_tile(canvas: skia.Canvas, x: float, y: float, size: float) -> None:
    """The retired Qtide Pool module's tile: three tide lines on a teal gradient."""
    radius = size * 0.24
    shader = skia.GradientShader.MakeLinear(
        [skia.Point(x, y), skia.Point(x + size, y + size)],
        [color("18C7BA"), color("0A7C90")],
    )
    canvas.drawRRect(skia.RRect.MakeRectXY(rect(x, y, size, size), radius, radius), fill_paint(shader=shader))
    for i, offset in enumerate((-0.22, 0.0, 0.22)):
        draw_wave(
            canvas,
            x + size * 0.17,
            x + size * 0.83,
            y + size * (0.5 + offset),
            size * 0.055,
            1.5,
            WHITE,
            size * 0.055,
            245,
        )


def pool_icon(path: Path) -> None:
    size = 512
    surface = skia.Surface(size, size)
    canvas = surface.getCanvas()
    shader = skia.GradientShader.MakeLinear(
        [skia.Point(0, 0), skia.Point(size, size)],
        [color("151E32"), color("070A11")],
    )
    canvas.drawRect(rect(0, 0, size, size), fill_paint(shader=shader))
    draw_glow(canvas, 120, 80, 340, VIOLET, 118)
    draw_glow(canvas, 420, 430, 320, TEAL, 104)
    canvas.drawRRect(
        skia.RRect.MakeRectXY(rect(14, 14, size - 28, size - 28), 74, 74),
        stroke_paint(WHITE, 2.0, 26),
    )
    draw_mark(canvas, 256, 180, 62, tail_hex=TEAL)
    draw_wordmark(canvas, 256, 288, "QTIDE", 64, WHITE, tracking=11)
    draw_wave(canvas, 168, 344, 326, 5.0, 2.2, TEAL, 4.0, 220)
    draw_pool_tile(canvas, 256 - 58, 410 - 58, 116)
    save(surface, path)


def save(surface: skia.Surface, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    image = surface.makeImageSnapshot()
    data = image.encodeToData(skia.kPNG, 100)
    if data is None:
        raise SystemExit(f"could not encode {path}")
    path.write_bytes(bytes(data))
    print("wrote", path.relative_to(APP))


def app_icon(path: Path) -> None:
    """The app icon: the white mark on the ink tile (mirrors the adaptive icon layers)."""
    size = 512
    surface = skia.Surface(size, size)
    canvas = surface.getCanvas()
    canvas.clear(skia.ColorTRANSPARENT)
    corner = size * 0.22
    canvas.drawRRect(skia.RRect.MakeRectXY(rect(0, 0, size, size), corner, corner), fill_paint(hex_rgb=SITE_INK))
    outer = size * 0.288
    margin = (size - MARK_BBOX * outer) / 2.0
    draw_centered_mark(canvas, margin, margin, outer, WHITE)
    save(surface, path)


def service_icon(service: str, accent: str, path: Path) -> None:
    size = 512
    surface = skia.Surface(size, size)
    canvas = surface.getCanvas()
    shader = skia.GradientShader.MakeLinear(
        [skia.Point(0, 0), skia.Point(size, size)],
        [color("151E32"), color("070A11")],
    )
    canvas.drawRect(rect(0, 0, size, size), fill_paint(shader=shader))
    draw_glow(canvas, 120, 80, 340, VIOLET, 118)
    draw_glow(canvas, 420, 430, 320, accent, 104)
    # a faint outer ring of the service accent so the square reads as a badge
    canvas.drawRRect(
        skia.RRect.MakeRectXY(rect(14, 14, size - 28, size - 28), 74, 74),
        stroke_paint(WHITE, 2.0, 26),
    )

    draw_mark(canvas, 256, 180, 62, tail_hex=accent)
    draw_wordmark(canvas, 256, 288, "QTIDE", 64, WHITE, tracking=11)
    draw_wave(canvas, 168, 344, 326, 5.0, 2.2, accent, 4.0, 220)
    draw_service_tile(canvas, service, 256 - 58, 410 - 58, 116, accent)
    save(surface, path)


def banner(path: Path) -> None:
    w, h = 1200, 600
    surface = skia.Surface(w, h)
    canvas = surface.getCanvas()
    shader = skia.GradientShader.MakeLinear(
        [skia.Point(0, 0), skia.Point(w, h)],
        [color("121C30"), color("070A12")],
    )
    canvas.drawRect(rect(0, 0, w, h), fill_paint(shader=shader))
    draw_glow(canvas, 260, 150, 520, VIOLET, 132)
    draw_glow(canvas, 980, 120, 420, TEAL, 62)
    draw_glow(canvas, 690, 330, 380, VIOLET, 46)

    # low-contrast tide lines in the top half, fading toward the calm bottom third
    for i in range(6):
        y = 74 + i * 44
        draw_wave(canvas, 40, w - 40, y, 7.0, 2.4 + i * 0.2, TEAL, 2.0, 16 + i * 3)

    # the mark and wordmark sit above the calm band, centred as one unit
    mark_r = 66.0
    text_size = 126.0
    tracking = 18.0
    font = skia.Font(TYPEFACE, text_size)
    word_w = text_width(font, "QTIDE", tracking)
    gap = 38.0
    total = mark_r * 2.0 + gap + word_w
    start_x = (w - total) / 2.0
    center_y = 214.0
    draw_mark(canvas, start_x + mark_r, center_y, mark_r, tail_hex=TEAL)
    draw_wordmark(canvas, 0, center_y, "QTIDE", text_size, WHITE, tracking, left=start_x + mark_r * 2.0 + gap)

    draw_wordmark(canvas, w / 2.0, 336, "DEEZER  ·  QOBUZ  ·  TIDAL", 28, "9AA7C7", 6.0)
    draw_wave(canvas, 476, 724, 380, 5.0, 2.0, TEAL, 3.0, 190)

    # keep the bottom third quiet: the module icon and name sit there
    calm = skia.GradientShader.MakeLinear(
        [skia.Point(0, 380), skia.Point(0, h)],
        [color(INK, 0), color(INK, 190)],
    )
    canvas.drawRect(rect(0, 380, w, h - 380), fill_paint(shader=calm))
    save(surface, path)


def logo(path: Path, ink_hex: str) -> None:
    """Monochrome horizontal lockup: the mark followed by QTIDE set in Anton."""
    h = 160
    outer = 58.0
    mark_h = MARK_BBOX * outer
    margin = (h - mark_h) / 2.0
    gap = 24.0
    text_size = 135.0
    tracking = 10.0
    font = skia.Font(ANTON, text_size)
    word_w = text_width(font, "QTIDE", tracking)
    w = int(round(mark_h + gap + word_w + margin * 2.0))
    surface = skia.Surface(w, h)
    canvas = surface.getCanvas()
    canvas.clear(skia.ColorTRANSPARENT)
    draw_centered_mark(canvas, margin, margin, outer, ink_hex)
    draw_wordmark(canvas, 0, h / 2.0, "QTIDE", text_size, ink_hex, tracking, left=margin + mark_h + gap, typeface=ANTON)
    save(surface, path)


def main() -> int:
    app_icon(OUT / "qtide-icon.png")
    logo(OUT / "qtide-logo.png", SITE_PAPER)
    logo(OUT / "qtide-logo-light.png", SITE_INK)
    for service, accent in SERVICE_ACCENTS.items():
        service_icon(service, accent, MOCHY_OUT / f"icon-{service}.png")
    # the retired Pool module's icon, kept with the old module's refreshed assets
    pool_icon(MOCHY_OUT / "icon-pool.png")
    banner(MOCHY_OUT / "banner.png")
    return 0


if __name__ == "__main__":
    sys.exit(main())
