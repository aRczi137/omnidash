"""Builds README banners (hero.png, tour.png, features.png, onboarding.png) from screenshots/*.png.

Logo mark geometry matches main.blood LOGO_* constants (Wordmark.h):
ring and arc with round caps, one green centre dot, Space Grotesk Bold wordmark.
Run from repo root: python scripts/build_readme_graphics.py
"""
import math
import os
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
SHOTS = ROOT / "screenshots"
FONT_DIR = ROOT / "android" / "assets" / "fonts"

BG = (22, 22, 22)
GREEN = (155, 216, 143)
WHITE = (244, 244, 242)
MUTED = (184, 190, 180)

# main.blood LOGO_* constants (fractions of a turn from top, clockwise on screen)
LOGO_RING_R = 48.80
LOGO_RING_STROKE = 12.21
LOGO_RING_START = 0.0055
LOGO_RING_SWEEP = 0.7389
LOGO_ARC_R = 48.87
LOGO_ARC_STROKE = 12.21
LOGO_ARC_START = 0.8111
LOGO_ARC_SWEEP = 0.1277
LOGO_DOT_R = 9.67


def font(name, size):
    return ImageFont.truetype(str(FONT_DIR / name), size)


def radial_glow(w, h, cx, cy, rx, ry, color, strength):
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    g = np.exp(-(((xx - cx) / rx) ** 2 + ((yy - cy) / ry) ** 2))
    layer = np.zeros((h, w, 4), dtype=np.uint8)
    layer[..., 0], layer[..., 1], layer[..., 2] = color[0], color[1], color[2]
    layer[..., 3] = (g * strength * 255).astype(np.uint8)
    return Image.fromarray(layer)


def render_mark(radius_px):
    """Draws the official mark at 4x supersampling with flush round caps and one centre dot."""
    ss = 4
    pad = 6
    n = int(round((radius_px + pad) * 2 * ss))
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    cx = cy = n / 2.0
    # radius_px is distance from centre to the middle of the ring stroke
    scale = (radius_px * ss) / LOGO_RING_R

    def round_arc(r_mid, frac_start, sweep, color):
        r_c = r_mid * scale
        stroke = LOGO_RING_STROKE * scale
        # PIL draws arc inside bbox: outer bbox radius = r_c + stroke/2 keeps centreline at r_c.
        rb = r_c + stroke / 2.0
        box = [cx - rb, cy - rb, cx + rb, cy + rb]
        a0 = -90.0 + frac_start * 360.0
        a1 = a0 + sweep * 360.0
        d.arc(box, start=a0, end=a1, fill=color, width=int(round(stroke)))
        # Round caps sit on the centreline endpoints, flush with the arc (never free-floating).
        cr = stroke / 2.0
        for ang in (a0, a1):
            ar = math.radians(ang)
            px, py = cx + r_c * math.cos(ar), cy + r_c * math.sin(ar)
            d.ellipse([px - cr, py - cr, px + cr, py + cr], fill=color)

    round_arc(LOGO_RING_R, LOGO_RING_START, LOGO_RING_SWEEP, WHITE + (255,))
    round_arc(LOGO_ARC_R, LOGO_ARC_START, LOGO_ARC_SWEEP, GREEN + (255,))
    dr = LOGO_DOT_R * scale
    d.ellipse([cx - dr, cy - dr, cx + dr, cy + dr], fill=GREEN + (255,))

    # Keep transparent square bounds centred on (cx, cy) so placement math is exact.
    side = int(round(2 * (radius_px + pad) * ss))
    left = int(round(cx - side / 2))
    im = im.crop((left, left, left + side, left + side))
    return im.resize(((side // ss), (side // ss)), Image.Resampling.LANCZOS)


def draw_brand_row(canvas, x, y, mark_r, word_font):
    mark = render_mark(mark_r)
    pad = mark.width / 2.0 - (mark_r + LOGO_RING_STROKE * (mark_r / LOGO_RING_R) * 0.5)
    mx, my = int(round(x)), int(round(y - mark.height / 2))
    canvas.alpha_composite(mark, (mx, my))
    mark_right_outer = x + mark.width - pad
    gap = mark_r * 0.62
    tx = mark_right_outer + gap
    # Never overlap wordmark and mark (regression guard against the broken "mniDash" banner).
    assert tx > mark_right_outer and mark_right_outer > mx
    d = ImageDraw.Draw(canvas)
    d.text((tx, y), "OmniDash", font=word_font, fill=WHITE, anchor="lm")
    return tx


def make_phone(img, width, bezel=10):
    h = round(img.height * width / img.width)
    img = img.resize((width, h), Image.LANCZOS).convert("RGB")
    r = int(width * 0.105)
    mask = Image.new("L", (width, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, width - 1, h - 1], radius=r, fill=255)
    w, hh = width + 2 * bezel, h + 2 * bezel
    card = Image.new("RGBA", (w, hh), (0, 0, 0, 0))
    d = ImageDraw.Draw(card)
    d.rounded_rectangle([0, 0, w - 1, hh - 1], radius=r + bezel, fill=(40, 42, 40, 255))
    d = ImageDraw.Draw(card)
    d.rounded_rectangle([0, 0, w - 1, hh - 1], radius=r + bezel, outline=(84, 90, 82, 255), width=2)
    d.rounded_rectangle([bezel - 3, bezel - 3, w - 1 - bezel + 3, hh - 1 - bezel + 3], radius=r + 3, fill=(8, 8, 8, 255))
    card.paste(img, (bezel, bezel), mask)
    return card


def paste_card(canvas, card, center, angle=0.0, shadow=0.55):
    rot = card.rotate(angle, expand=True, resample=Image.BICUBIC) if angle else card
    x = int(center[0] - rot.width / 2)
    y = int(center[1] - rot.height / 2)
    alpha = rot.split()[3]
    sh = Image.new("RGBA", rot.size, (0, 0, 0, 0))
    sh.putalpha(alpha.point(lambda a: int(a * shadow)))
    sh = sh.filter(ImageFilter.GaussianBlur(22))
    canvas.alpha_composite(sh, (x, y + 22))
    canvas.alpha_composite(rot, (x, y))


def wrap(draw, text, fnt, max_width):
    words = text.split()
    lines, cur = [], ""
    for w in words:
        t = (cur + " " + w).strip()
        if draw.textlength(t, font=fnt) <= max_width:
            cur = t
        else:
            if cur:
                lines.append(cur)
            cur = w
    if cur:
        lines.append(cur)
    return lines


def load_shot(name):
    return Image.open(SHOTS / name)


def hero():
    W, H = 1600, 800
    canvas = Image.new("RGBA", (W, H), BG + (255,))
    canvas.alpha_composite(radial_glow(W, H, 1230, 380, 430, 400, GREEN, 0.17))
    canvas.alpha_composite(radial_glow(W, H, 80, 800, 420, 320, GREEN, 0.05))

    games = make_phone(load_shot("04_games.png"), 286)
    queue = make_phone(load_shot("03_queue.png"), 286)
    home = make_phone(load_shot("01_start.png"), 312)
    paste_card(canvas, games, (1046, 420), angle=-8)
    paste_card(canvas, queue, (1478, 420), angle=8)
    paste_card(canvas, home, (1262, 430), angle=0, shadow=0.7)

    draw_brand_row(canvas, 96, 166, 34, font("SpaceGrotesk-Bold.ttf", 56))
    d = ImageDraw.Draw(canvas)
    f_head = font("SpaceGrotesk-Bold.ttf", 88)
    d.text((96, 268), "Your Xbox 360,", font=f_head, fill=WHITE)
    d.text((96, 366), "in your pocket.", font=f_head, fill=WHITE)
    f_body = font("IBMPlexSans-Regular.ttf", 27)
    body = ("OmniDash is the Android companion for Omni360. Live status and console controls, "
            "library tools, downloads and files, with the helper on your PC.")
    words = body.split()
    lines, cur = [], ""
    for w in words:
        t = (cur + " " + w).strip()
        if d.textlength(t, font=f_body) <= 640:
            cur = t
        else:
            if cur:
                lines.append(cur)
            cur = w
    if cur:
        lines.append(cur)
    for i, line in enumerate(lines):
        d.text((100, 492 + i * 39), line, font=f_body, fill=MUTED)

    f_chip = font("IBMPlexMono-SemiBold.ttf", 19)
    x = 100
    for label in ("ANDROID APP", "WINDOWS HELPER", "11 LANGUAGES"):
        tw = d.textlength(label, font=f_chip)
        d.rounded_rectangle([x, 668, x + tw + 34, 712], radius=22, outline=(76, 98, 74, 255), width=2)
        d.text((x + 17, 690), label, font=f_chip, fill=GREEN, anchor="lm")
        x += tw + 34 + 14

    canvas.convert("RGB").save(SHOTS / "hero.png", optimize=True)
    print("wrote screenshots/hero.png")


def gallery(items, phone_w, name):
    bezel = 10
    gap = 44
    margin = 56
    n = len(items)
    phone_h = round(2400 * phone_w / 1080) + 2 * bezel
    top = 46
    cap_h = 78
    W = margin * 2 + n * (phone_w + 2 * bezel) + (n - 1) * gap
    H = top + phone_h + cap_h
    canvas = Image.new("RGBA", (W, H), BG + (255,))
    canvas.alpha_composite(radial_glow(W, H, W / 2, H + 160, W * 0.55, 280, GREEN, 0.08))
    d = ImageDraw.Draw(canvas)
    f_cap = font("IBMPlexSans-Medium.ttf", 30 if phone_w < 440 else 32)
    card_w = phone_w + 2 * bezel
    x0 = margin
    for i, (file, caption) in enumerate(items):
        card = make_phone(load_shot(file), phone_w, bezel=bezel)
        cx = x0 + i * (card_w + gap) + card_w // 2
        paste_card(canvas, card, (cx, top + phone_h // 2), shadow=0.5)
        d.text((cx, top + phone_h + 44), caption, font=f_cap, fill=MUTED, anchor="mm")
    canvas.convert("RGB").save(SHOTS / name, optimize=True)
    print(f"wrote screenshots/{name}")


if __name__ == "__main__":
    hero()
    gallery([
        ("01_start.png", "Start"),
        ("02_store.png", "Store"),
        ("03_queue.png", "Queue"),
        ("04_games.png", "Games"),
        ("05_files.png", "Files"),
    ], 392, "tour.png")
    gallery([
        ("06_game_options.png", "Game options and marks"),
        ("07_library_diagnostics.png", "Library diagnostics"),
        ("08_queue_reason.png", "Queue error details"),
    ], 460, "features.png")
    gallery([
        ("06_onboarding_welcome.png", "Welcome"),
        ("07_onboarding_language.png", "Pick a language"),
        ("08_onboarding_qr.png", "Pair with a QR code"),
    ], 392, "onboarding.png")
