"""Copies Omni360 fonts and builds text-free splash logo bitmaps (just the mark).

Geometry from src/Wordmark.h. On Android 12+ the framework draws the splash icon
at ~0.702 px per pixel of a 1080x1080 drawable, centred on screen; a 1080x1080
canvas with mark outer diameter 510 px lands at ~358 px on a 1080px display.
"""
import math
import os
import shutil

from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
REPO = os.path.abspath(os.path.join(ROOT, "..", "..", "tmp-issue157", "repo"))

FONTS = [
    "Phosphor.ttf",
    "Phosphor-LICENSE.txt",
    "SpaceGrotesk-Bold.ttf",
    "SpaceGrotesk-Regular.ttf",
    "OFL.txt",
]


def draw_mark(canvas_px, mark_outer_px):
    ss = 4
    n = canvas_px * ss
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    cx = cy = n / 2.0
    s = (mark_outer_px * ss) / (2.0 * 54.905)  # LOGO_RING_R + LOGO_RING_STROKE/2 = 54.905
    r_ring = 48.80 * s
    stroke = 12.21 * s
    r_arc = 48.87 * s
    dot_r = 9.67 * s

    # PIL arc angles: 0 deg = east, positive clockwise -> subtract 90 for top-origin turns.
    ring_start = 0.0055 * 360.0 - 90.0
    ring_end = (0.0055 + 0.7389) * 360.0 - 90.0
    arc_start = 0.8111 * 360.0 - 90.0
    arc_end = (0.8111 + 0.1277) * 360.0 - 90.0

    def box(r):
        return [cx - r, cy - r, cx + r, cy + r]

    d.arc(box(r_ring), start=ring_start, end=ring_end, fill=(244, 244, 242, 255), width=int(round(stroke)))
    d.arc(box(r_arc), start=arc_start, end=arc_end, fill=(155, 216, 143, 255), width=int(round(stroke)))
    d.ellipse([cx - dot_r, cy - dot_r, cx + dot_r, cy + dot_r], fill=(155, 216, 143, 255))
    return im.resize((canvas_px, canvas_px), Image.Resampling.LANCZOS)


def main():
    assets_fonts = os.path.join(ROOT, "android", "assets", "fonts")
    os.makedirs(assets_fonts, exist_ok=True)
    for name in FONTS:
        src = os.path.join(REPO, "Media", "Fonts", name)
        if os.path.exists(src):
            dst = "MediaFonts-OFL.txt" if name == "OFL.txt" else name
            shutil.copy2(src, os.path.join(assets_fonts, dst))

    drawable = os.path.join(ROOT, "android", "res", "drawable")
    nodpi = os.path.join(ROOT, "android", "res", "drawable-nodpi")
    os.makedirs(drawable, exist_ok=True)
    os.makedirs(nodpi, exist_ok=True)
    # Android 12+ splash icon: text-free, transparent, larger mark.
    draw_mark(1080, 660).save(os.path.join(nodpi, "splash_icon.png"))
    # Pre-12 layer-list bitmap at native pixels (~340 px mark on screen).
    draw_mark(720, 340).save(os.path.join(nodpi, "splash_mark_png.png"))
    # Drop old vector now unused.
    old_vec = os.path.join(drawable, "splash_mark.xml")
    if os.path.exists(old_vec):
        os.remove(old_vec)
    print("brand assets written")


if __name__ == "__main__":
    main()
