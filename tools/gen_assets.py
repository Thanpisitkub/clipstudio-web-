#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Generates every picture of the mod (no downloads, no copyrighted material):
  textures/skill/<id>.png        27 skill icons, 32x32
  textures/class/<id>.png        6 class emblems, 32x32
  textures/mob_effect/*.png      status effect icons, 18x18
  textures/particle/*.png        particle sprites
  particles/*.json               particle definitions
  lang/en_us.json, th_th.json    Minecraft language files (key names, effect names)
Needs Pillow. Run:  python3 tools/gen_assets.py [--sheet /path/preview.png]
"""
import json
import math
import os
import sys

from PIL import Image, ImageChops, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "src", "main", "resources", "assets", "fantasyclasses")
S = 128  # working size of a 32 px icon (4x)

CLASS_COLORS = {
    "novice": 0xD9C27C, "mage": 0x7C6CF0, "rogue": 0x5FB77A,
    "warrior": 0xD9604C, "acolyte": 0xF2D56B, "samurai": 0xE0577D,
}

SKILLS = [  # id, class, passive?
    ("quick_learner", "novice", True), ("basic_slash", "novice", False), ("first_aid", "novice", False), ("inspect", "novice", False),
    ("mana_sense", "mage", True), ("firebolt", "mage", False), ("mana_shield", "mage", False), ("luminescence", "mage", False),
    ("silent_step", "rogue", True), ("backstab", "rogue", False), ("lockpicking", "rogue", False), ("smoke_bomb", "rogue", False),
    ("fighting_spirit", "warrior", True), ("shield_bash", "warrior", False), ("war_cry", "warrior", False), ("heavy_cleave", "warrior", False),
    ("divine_grace", "acolyte", True), ("minor_heal", "acolyte", False), ("purify", "acolyte", False), ("blessing", "acolyte", False),
    ("meikyo_shisui", "samurai", True), ("way_of_the_blade", "samurai", True), ("bushido_spirit", "samurai", True),
    ("iaijutsu", "samurai", False), ("parry", "samurai", False), ("crescent_moon", "samurai", False), ("falling_blossoms", "samurai", False),
]

WHITE = (255, 255, 255, 255)
CREAM = (255, 244, 214, 255)
GOLD = (255, 212, 84, 255)
ORANGE = (255, 150, 50, 255)
RED = (232, 72, 72, 255)
PINK = (255, 170, 196, 255)
BLUE = (110, 190, 255, 255)
CYAN = (120, 232, 240, 255)
GREEN = (110, 220, 130, 255)
GRAY = (200, 206, 218, 255)
STEEL = (226, 232, 244, 255)
DARK = (40, 44, 60, 255)
BROWN = (140, 96, 60, 255)
PURPLE = (190, 150, 255, 255)


def rgb(c):
    return ((c >> 16) & 255, (c >> 8) & 255, c & 255)


def mixc(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


# ------------------------------------------------------------------ drawing helpers (coordinates 0..1)
def X(v):
    return v * S


class Cv:
    def __init__(self):
        self.img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.img)

    def circle(self, cx, cy, r, fill=None, outline=None, width=0.0):
        self.d.ellipse([X(cx - r), X(cy - r), X(cx + r), X(cy + r)], fill=fill, outline=outline, width=max(1, int(X(width))) if outline else 0)

    def ellipse(self, cx, cy, rx, ry, fill=None, outline=None, width=0.0):
        self.d.ellipse([X(cx - rx), X(cy - ry), X(cx + rx), X(cy + ry)], fill=fill, outline=outline, width=max(1, int(X(width))) if outline else 0)

    def poly(self, pts, fill):
        self.d.polygon([(X(x), X(y)) for x, y in pts], fill=fill)

    def line(self, pts, w, fill):
        p = [(X(x), X(y)) for x, y in pts]
        self.d.line(p, fill=fill, width=max(1, int(X(w))), joint="curve")
        r = X(w) / 2
        for x, y in (p[0], p[-1]):
            self.d.ellipse([x - r, y - r, x + r, y + r], fill=fill)

    def arc(self, cx, cy, r, a0, a1, w, fill):
        self.d.arc([X(cx - r), X(cy - r), X(cx + r), X(cy + r)], a0, a1, fill=fill, width=max(1, int(X(w))))

    def star(self, cx, cy, ro, ri, n, rot, fill):
        pts = []
        for i in range(n * 2):
            a = rot + i * math.pi / n
            r = ro if i % 2 == 0 else ri
            pts.append((cx + math.cos(a) * r, cy + math.sin(a) * r))
        self.poly(pts, fill)

    def heart(self, cx, cy, size, fill):
        pts = []
        for i in range(0, 361, 6):
            t = math.radians(i)
            x = 16 * math.sin(t) ** 3
            y = -(13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t))
            pts.append((cx + x / 34.0 * size, cy + y / 34.0 * size))
        self.poly(pts, fill)

    def drop(self, cx, cy, r, fill):
        self.poly([(cx, cy - r * 1.9), (cx - r * 0.93, cy - r * 0.3), (cx + r * 0.93, cy - r * 0.3)], fill)
        self.circle(cx, cy, r, fill=fill)

    def flame(self, cx, cy, s, fill):
        pts = [(0.5, 0.04), (0.60, 0.22), (0.74, 0.38), (0.80, 0.58), (0.72, 0.80), (0.5, 0.94), (0.28, 0.80), (0.20, 0.58),
               (0.27, 0.40), (0.38, 0.30), (0.42, 0.16)]
        self.poly([(cx + (x - 0.5) * s, cy + (y - 0.5) * s) for x, y in pts], fill)

    def blade(self, base, tip, w, fill, curve=0.0, taper=True):
        """sword blade as a polygon from base to tip; curve bends the middle sideways"""
        bx, by = base
        tx, ty = tip
        dx, dy = tx - bx, ty - by
        ln = math.hypot(dx, dy) or 1.0
        nx, ny = -dy / ln, dx / ln
        n = 14
        left, right = [], []
        for i in range(n + 1):
            t = i / n
            off = math.sin(t * math.pi) * curve
            cx = bx + dx * t + nx * off
            cy = by + dy * t + ny * off
            ww = w * (1 - 0.92 * t ** 2) / 2 if taper else w / 2
            left.append((cx + nx * ww, cy + ny * ww))
            right.append((cx - nx * ww, cy - ny * ww))
        self.poly(left + right[::-1], fill)

    def guard(self, p, direction, length, w, fill):
        dx, dy = direction
        ln = math.hypot(dx, dy) or 1.0
        nx, ny = -dy / ln, dx / ln
        self.line([(p[0] - nx * length / 2, p[1] - ny * length / 2), (p[0] + nx * length / 2, p[1] + ny * length / 2)], w, fill)


def rot_ellipse(c, cx, cy, rx, ry, rot, fill):
    pts = []
    ca, sa = math.cos(rot), math.sin(rot)
    for i in range(28):
        t = i * 2 * math.pi / 28
        x, y = math.cos(t) * rx, math.sin(t) * ry
        pts.append((cx + x * ca - y * sa, cy + x * sa + y * ca))
    c.poly(pts, fill)


def feather(c, base, ang_deg, length, width, fill):
    """leaf-shaped feather from base outwards"""
    a = math.radians(ang_deg)
    dx, dy = math.cos(a), math.sin(a)
    nx, ny = -dy, dx
    left, right = [], []
    for i in range(0, 13):
        t = i / 12.0
        w = width / 2 * (math.sin(math.pi * min(1.0, t * 0.92 + 0.04)) ** 0.7) * (1 - 0.25 * t)
        px, py = base[0] + dx * length * t, base[1] + dy * length * t
        left.append((px + nx * w, py + ny * w))
        right.append((px - nx * w, py - ny * w))
    c.poly(left + right[::-1], fill)


def crescent(cv, cx, cy, r, cut, shift, angle, fill):
    """crescent whose bulge points to the angle (radians)"""
    layer = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(layer)
    d.ellipse([X(cx - r), X(cy - r), X(cx + r), X(cy + r)], fill=255)
    ox, oy = math.cos(angle) * -shift, math.sin(angle) * -shift
    cut_l = Image.new("L", (S, S), 0)
    d2 = ImageDraw.Draw(cut_l)
    d2.ellipse([X(cx + ox - cut), X(cy + oy - cut), X(cx + ox + cut), X(cy + oy + cut)], fill=255)
    layer = ImageChops.subtract(layer, cut_l)
    solid = Image.new("RGBA", (S, S), fill)
    cv.img.paste(solid, (0, 0), layer)


def background(color, passive):
    base = rgb(color)
    top = mixc(base, (255, 255, 255), 0.18)
    bot = mixc(base, (10, 12, 24), 0.62)
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    px = img.load()
    for y in range(S):
        t = y / (S - 1)
        c = mixc(top, bot, t)
        for x in range(S):
            px[x, y] = (c[0], c[1], c[2], 255)
    mask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(mask).rounded_rectangle([2, 2, S - 3, S - 3], radius=int(S * 0.2), fill=255)
    out = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    out.paste(img, (0, 0), mask)
    d = ImageDraw.Draw(out)
    edge = (255, 255, 255, 235) if not passive else (140, 200, 255, 235)
    d.rounded_rectangle([2, 2, S - 3, S - 3], radius=int(S * 0.2), outline=(14, 16, 28, 255), width=5)
    d.rounded_rectangle([7, 7, S - 8, S - 8], radius=int(S * 0.17), outline=edge if passive else (255, 255, 255, 70), width=3)
    return out


def finish(bg, glyph, size=32, shadow=True):
    """glyph on top of the background with a dark outline so it reads at 16 px"""
    out = bg.copy()
    if shadow:
        alpha = glyph.split()[3]
        edge = alpha.filter(ImageFilter.MaxFilter(11))
        dark = Image.new("RGBA", (S, S), (12, 14, 26, 210))
        out.paste(dark, (0, 0), edge)
    out.alpha_composite(glyph)
    return out.resize((size, size), Image.LANCZOS)


# ------------------------------------------------------------------ glyphs
def g_quick_learner(c):
    c.poly([(0.14, 0.30), (0.48, 0.38), (0.48, 0.84), (0.14, 0.76)], CREAM)
    c.poly([(0.86, 0.30), (0.52, 0.38), (0.52, 0.84), (0.86, 0.76)], WHITE)
    c.line([(0.20, 0.46), (0.42, 0.52)], 0.03, (150, 160, 190, 255))
    c.line([(0.20, 0.58), (0.42, 0.64)], 0.03, (150, 160, 190, 255))
    c.line([(0.80, 0.46), (0.58, 0.52)], 0.03, (150, 160, 190, 255))
    c.star(0.5, 0.20, 0.13, 0.055, 4, -math.pi / 2, GOLD)


def g_basic_slash(c):
    c.blade((0.26, 0.76), (0.86, 0.16), 0.17, STEEL)
    c.guard((0.30, 0.72), (1, -1), 0.30, 0.07, GOLD)
    c.line([(0.20, 0.82), (0.30, 0.72)], 0.08, BROWN)
    c.arc(0.46, 0.60, 0.34, 190, 290, 0.045, (255, 255, 255, 210))


def g_first_aid(c):
    c.circle(0.5, 0.5, 0.36, fill=WHITE)
    c.poly([(0.42, 0.22), (0.58, 0.22), (0.58, 0.42), (0.78, 0.42), (0.78, 0.58), (0.58, 0.58), (0.58, 0.78), (0.42, 0.78),
            (0.42, 0.58), (0.22, 0.58), (0.22, 0.42), (0.42, 0.42)], RED)


def g_inspect(c):
    c.circle(0.42, 0.42, 0.27, fill=(190, 235, 255, 90), outline=WHITE, width=0.075)
    c.line([(0.62, 0.62), (0.84, 0.84)], 0.12, BROWN)
    c.line([(0.34, 0.30), (0.42, 0.26)], 0.04, WHITE)
    c.star(0.42, 0.44, 0.09, 0.035, 4, -math.pi / 2, GOLD)


def g_mana_sense(c):
    c.poly([(0.08, 0.5), (0.25, 0.32), (0.5, 0.24), (0.75, 0.32), (0.92, 0.5), (0.75, 0.68), (0.5, 0.76), (0.25, 0.68)], WHITE)
    c.circle(0.5, 0.5, 0.17, fill=(140, 110, 255, 255))
    c.circle(0.5, 0.5, 0.075, fill=(20, 20, 50, 255))
    c.circle(0.455, 0.455, 0.035, fill=WHITE)
    c.star(0.82, 0.22, 0.09, 0.035, 4, -math.pi / 2, CYAN)
    c.star(0.18, 0.80, 0.07, 0.03, 4, -math.pi / 2, CYAN)


def g_firebolt(c):
    c.poly([(0.10, 0.12), (0.46, 0.34), (0.34, 0.46)], ORANGE)
    c.poly([(0.06, 0.30), (0.42, 0.40), (0.30, 0.52)], (255, 110, 40, 255))
    c.circle(0.60, 0.60, 0.27, fill=ORANGE)
    c.circle(0.62, 0.62, 0.18, fill=GOLD)
    c.circle(0.64, 0.64, 0.09, fill=(255, 250, 220, 255))


def g_mana_shield(c):
    c.poly([(0.5, 0.10), (0.84, 0.22), (0.82, 0.55), (0.5, 0.90), (0.18, 0.55), (0.16, 0.22)], (120, 150, 255, 255))
    c.poly([(0.5, 0.18), (0.76, 0.27), (0.74, 0.53), (0.5, 0.80), (0.26, 0.53), (0.24, 0.27)], (180, 205, 255, 255))
    c.star(0.5, 0.48, 0.17, 0.06, 4, -math.pi / 2, WHITE)
    c.arc(0.5, 0.5, 0.44, 200, 340, 0.03, CYAN)


def g_luminescence(c):
    for i in range(12):
        a = i * math.pi / 6
        c.line([(0.5 + math.cos(a) * 0.30, 0.5 + math.sin(a) * 0.30), (0.5 + math.cos(a) * 0.45, 0.5 + math.sin(a) * 0.45)], 0.05, GOLD)
    c.circle(0.5, 0.5, 0.24, fill=(255, 238, 150, 255))
    c.circle(0.5, 0.5, 0.14, fill=WHITE)


def g_silent_step(c):
    def foot(cx, cy, rot, fill):
        ca, sa = math.cos(rot), math.sin(rot)

        def tf(x, y):
            return (cx + x * ca - y * sa, cy + x * sa + y * ca)
        bx, by = tf(0.0, -0.05)
        rot_ellipse(c, bx, by, 0.095, 0.125, rot, fill)           # ball of the foot
        hx, hy = tf(0.0, 0.17)
        rot_ellipse(c, hx, hy, 0.062, 0.07, rot, fill)            # heel, separated by a gap
        for tx, ty, r in ((-0.075, -0.205, 0.034), (-0.03, -0.245, 0.036), (0.018, -0.252, 0.034), (0.062, -0.232, 0.03), (0.092, -0.196, 0.026)):
            x, y = tf(tx, ty)
            c.circle(x, y, r, fill=fill)
    foot(0.36, 0.64, -0.25, WHITE)
    foot(0.66, 0.36, 0.2, (214, 226, 246, 255))


def g_backstab(c):
    c.blade((0.70, 0.30), (0.16, 0.84), 0.15, STEEL)
    c.guard((0.66, 0.34), (1, 1), 0.26, 0.065, GOLD)
    c.line([(0.74, 0.26), (0.86, 0.14)], 0.085, BROWN)
    c.drop(0.80, 0.78, 0.075, RED)
    c.drop(0.62, 0.86, 0.05, RED)


def g_lockpicking(c):
    c.arc(0.5, 0.36, 0.20, 180, 360, 0.075, GRAY)
    c.line([(0.30, 0.36), (0.30, 0.46)], 0.075, GRAY)
    c.line([(0.70, 0.36), (0.70, 0.46)], 0.075, GRAY)
    c.d.rounded_rectangle([X(0.22), X(0.46), X(0.78), X(0.88)], radius=int(X(0.07)), fill=GOLD)
    c.circle(0.5, 0.62, 0.065, fill=DARK)
    c.poly([(0.47, 0.64), (0.53, 0.64), (0.55, 0.78), (0.45, 0.78)], DARK)
    c.line([(0.60, 0.70), (0.90, 0.40)], 0.035, STEEL)


def g_smoke_bomb(c):
    c.circle(0.30, 0.62, 0.20, fill=(200, 206, 218, 235))
    c.circle(0.52, 0.70, 0.22, fill=(224, 228, 238, 240))
    c.circle(0.72, 0.60, 0.19, fill=(200, 206, 218, 235))
    c.circle(0.50, 0.50, 0.20, fill=(238, 240, 247, 245))
    c.circle(0.50, 0.28, 0.16, fill=(70, 74, 92, 255))
    c.line([(0.58, 0.16), (0.68, 0.08)], 0.04, BROWN)
    c.star(0.72, 0.07, 0.06, 0.025, 4, -math.pi / 2, GOLD)


def g_fighting_spirit(c):
    c.flame(0.5, 0.52, 0.92, (255, 96, 56, 255))
    c.flame(0.5, 0.58, 0.64, ORANGE)
    c.flame(0.5, 0.64, 0.38, (255, 238, 150, 255))


def g_shield_bash(c):
    c.poly([(0.38, 0.18), (0.80, 0.18), (0.80, 0.55), (0.59, 0.88), (0.38, 0.55)], (190, 196, 214, 255))
    c.poly([(0.43, 0.24), (0.74, 0.24), (0.74, 0.53), (0.585, 0.78), (0.43, 0.53)], (120, 140, 190, 255))
    c.line([(0.585, 0.26), (0.585, 0.74)], 0.04, GOLD)
    c.star(0.24, 0.62, 0.20, 0.08, 7, 0.2, GOLD)
    c.star(0.24, 0.62, 0.11, 0.045, 7, 0.2, WHITE)


def g_war_cry(c):
    c.poly([(0.14, 0.40), (0.36, 0.40), (0.62, 0.22), (0.62, 0.78), (0.36, 0.60), (0.14, 0.60)], GOLD)
    c.line([(0.20, 0.60), (0.28, 0.82)], 0.08, BROWN)
    for i, r in enumerate((0.16, 0.26, 0.36)):
        c.arc(0.62, 0.5, r, -50, 50, 0.045, WHITE)


def g_heavy_cleave(c):
    c.line([(0.16, 0.92), (0.60, 0.22)], 0.09, BROWN)
    head = [(0.55, 0.10), (0.70, 0.05), (0.88, 0.11), (0.97, 0.29), (0.94, 0.50), (0.84, 0.63), (0.70, 0.55), (0.66, 0.42), (0.60, 0.32), (0.54, 0.22)]
    c.poly(head, (176, 186, 210, 255))
    c.poly([(0.60, 0.15), (0.70, 0.12), (0.82, 0.18), (0.84, 0.32), (0.80, 0.44), (0.70, 0.40), (0.64, 0.28)], (130, 142, 176, 255))
    c.line([(0.88, 0.11), (0.97, 0.29), (0.94, 0.50), (0.84, 0.63)], 0.035, WHITE)
    c.circle(0.58, 0.30, 0.04, fill=GOLD)


def g_divine_grace(c):
    base_l, base_r = (0.45, 0.60), (0.55, 0.60)
    for ang, ln, w, col in ((238, 0.30, 0.13, (214, 224, 244, 255)), (214, 0.40, 0.14, (226, 234, 250, 255)), (190, 0.42, 0.14, (238, 243, 253, 255)),
                            (166, 0.36, 0.13, WHITE), (144, 0.26, 0.11, WHITE)):
        feather(c, base_l, ang, ln, w, col)
        feather(c, base_r, 180 - ang, ln, w, col)
    c.ellipse(0.5, 0.17, 0.17, 0.06, outline=GOLD, width=0.055)
    c.circle(0.5, 0.58, 0.085, fill=CREAM)
    c.circle(0.5, 0.58, 0.04, fill=GOLD)


def g_minor_heal(c):
    c.heart(0.5, 0.52, 0.86, (255, 110, 140, 255))
    c.heart(0.5, 0.50, 0.60, (255, 160, 184, 255))
    c.poly([(0.46, 0.34), (0.54, 0.34), (0.54, 0.46), (0.66, 0.46), (0.66, 0.54), (0.54, 0.54), (0.54, 0.66), (0.46, 0.66),
            (0.46, 0.54), (0.34, 0.54), (0.34, 0.46), (0.46, 0.46)], WHITE)


def g_purify(c):
    c.drop(0.50, 0.58, 0.22, BLUE)
    c.drop(0.50, 0.60, 0.13, (200, 236, 255, 255))
    c.star(0.80, 0.24, 0.11, 0.04, 4, -math.pi / 2, WHITE)
    c.star(0.20, 0.34, 0.08, 0.03, 4, -math.pi / 2, WHITE)
    c.star(0.78, 0.78, 0.06, 0.025, 4, -math.pi / 2, CYAN)


def g_blessing(c):
    for i in range(8):
        a = i * math.pi / 4 + math.pi / 8
        c.line([(0.5 + math.cos(a) * 0.30, 0.5 + math.sin(a) * 0.30), (0.5 + math.cos(a) * 0.44, 0.5 + math.sin(a) * 0.44)], 0.04, (255, 236, 150, 255))
    c.poly([(0.44, 0.14), (0.56, 0.14), (0.56, 0.40), (0.80, 0.40), (0.80, 0.52), (0.56, 0.52), (0.56, 0.88), (0.44, 0.88),
            (0.44, 0.52), (0.20, 0.52), (0.20, 0.40), (0.44, 0.40)], GOLD)
    c.circle(0.5, 0.46, 0.06, fill=WHITE)


def g_meikyo_shisui(c):
    c.circle(0.5, 0.24, 0.12, fill=(238, 244, 255, 255))
    c.ellipse(0.5, 0.66, 0.40, 0.14, outline=(190, 230, 255, 255), width=0.04)
    c.ellipse(0.5, 0.66, 0.26, 0.09, outline=(210, 240, 255, 255), width=0.04)
    c.ellipse(0.5, 0.66, 0.12, 0.04, fill=(235, 248, 255, 255))


def g_way_of_the_blade(c):
    c.blade((0.18, 0.86), (0.90, 0.10), 0.13, STEEL, curve=-0.05)
    c.line([(0.22, 0.78), (0.32, 0.68)], 0.035, (150, 160, 190, 255))
    c.guard((0.27, 0.72), (1, -1), 0.20, 0.06, GOLD)
    c.line([(0.12, 0.92), (0.24, 0.80)], 0.085, (60, 60, 90, 255))
    c.line([(0.14, 0.90), (0.22, 0.82)], 0.03, RED)


def g_bushido_spirit(c):
    # kabuto helmet: iron dome, red laced neck guard, two golden horns and a gold boss
    c.poly([(0.24, 0.62), (0.76, 0.62), (0.90, 0.86), (0.10, 0.86)], (178, 52, 60, 255))
    for y, k in ((0.70, 0.35), (0.78, 0.7)):
        c.line([(0.20 - 0.08 * k + 0.08, y), (0.80 + 0.08 * k - 0.08, y)], 0.022, (255, 214, 120, 255))
    dome = []
    for i in range(0, 37):
        t = math.radians(180 + i * 5)
        dome.append((0.5 + math.cos(t) * 0.27, 0.64 + math.sin(t) * 0.30))
    c.poly(dome, (104, 116, 150, 255))
    c.poly([(0.32, 0.52), (0.40, 0.42), (0.50, 0.37), (0.46, 0.56), (0.36, 0.60)], (170, 182, 210, 255))
    c.d.rounded_rectangle([X(0.20), X(0.58), X(0.80), X(0.68)], radius=int(X(0.03)), fill=(54, 54, 72, 255))
    c.line([(0.40, 0.38), (0.30, 0.22), (0.16, 0.10)], 0.06, GOLD)
    c.line([(0.60, 0.38), (0.70, 0.22), (0.84, 0.10)], 0.06, GOLD)
    c.circle(0.5, 0.36, 0.05, fill=GOLD)


def g_iaijutsu(c):
    c.poly([(0.08, 0.66), (0.50, 0.50), (0.56, 0.62), (0.14, 0.78)], (70, 60, 90, 255))
    c.line([(0.40, 0.58), (0.92, 0.28)], 0.075, (255, 255, 255, 255))
    c.line([(0.46, 0.56), (0.86, 0.34)], 0.03, CYAN)
    for k, (x1, y1, x2, y2) in enumerate([(0.30, 0.22, 0.62, 0.22), (0.18, 0.36, 0.54, 0.36), (0.50, 0.84, 0.82, 0.84)]):
        c.line([(x1, y1), (x2, y2)], 0.03, (220, 235, 255, 230))
    c.star(0.88, 0.26, 0.09, 0.035, 4, -math.pi / 2, WHITE)


def g_parry(c):
    c.blade((0.14, 0.86), (0.82, 0.18), 0.13, STEEL)
    c.blade((0.86, 0.86), (0.18, 0.18), 0.13, (200, 214, 240, 255))
    c.guard((0.22, 0.78), (1, -1), 0.20, 0.06, GOLD)
    c.guard((0.78, 0.78), (-1, -1), 0.20, 0.06, GOLD)
    c.star(0.5, 0.5, 0.17, 0.06, 8, 0.2, GOLD)
    c.star(0.5, 0.5, 0.09, 0.035, 8, 0.2, WHITE)


def g_crescent_moon(c):
    crescent(c, 0.52, 0.5, 0.40, 0.34, 0.15, 0.0, (232, 242, 255, 255))
    crescent(c, 0.56, 0.5, 0.31, 0.26, 0.12, 0.0, (150, 200, 255, 255))
    c.star(0.80, 0.22, 0.08, 0.03, 4, -math.pi / 2, WHITE)
    c.star(0.20, 0.80, 0.06, 0.025, 4, -math.pi / 2, CYAN)


def petal_flower(c, cx, cy, r, fill, rot=0.0, core=(255, 214, 120, 255)):
    for i in range(5):
        a = rot + i * 2 * math.pi / 5 - math.pi / 2
        px, py = cx + math.cos(a) * r * 0.55, cy + math.sin(a) * r * 0.55
        c.circle(px, py, r * 0.42, fill=fill)
    c.circle(cx, cy, r * 0.22, fill=core)


def g_falling_blossoms(c):
    petal_flower(c, 0.46, 0.42, 0.34, (255, 170, 200, 255))
    petal_flower(c, 0.46, 0.42, 0.20, (255, 205, 224, 255), rot=0.6)
    c.circle(0.46, 0.42, 0.05, fill=(255, 214, 120, 255))
    petal_flower(c, 0.80, 0.70, 0.12, (255, 190, 212, 255))
    petal_flower(c, 0.20, 0.82, 0.09, (255, 190, 212, 255))
    petal_flower(c, 0.84, 0.18, 0.08, (255, 190, 212, 255))


GLYPHS = {
    "quick_learner": g_quick_learner, "basic_slash": g_basic_slash, "first_aid": g_first_aid, "inspect": g_inspect,
    "mana_sense": g_mana_sense, "firebolt": g_firebolt, "mana_shield": g_mana_shield, "luminescence": g_luminescence,
    "silent_step": g_silent_step, "backstab": g_backstab, "lockpicking": g_lockpicking, "smoke_bomb": g_smoke_bomb,
    "fighting_spirit": g_fighting_spirit, "shield_bash": g_shield_bash, "war_cry": g_war_cry, "heavy_cleave": g_heavy_cleave,
    "divine_grace": g_divine_grace, "minor_heal": g_minor_heal, "purify": g_purify, "blessing": g_blessing,
    "meikyo_shisui": g_meikyo_shisui, "way_of_the_blade": g_way_of_the_blade, "bushido_spirit": g_bushido_spirit,
    "iaijutsu": g_iaijutsu, "parry": g_parry, "crescent_moon": g_crescent_moon, "falling_blossoms": g_falling_blossoms,
}


# ------------------------------------------------------------------ class emblems
def e_novice(c):
    c.blade((0.30, 0.74), (0.80, 0.22), 0.17, STEEL)
    c.guard((0.34, 0.70), (1, -1), 0.30, 0.07, GOLD)
    c.line([(0.24, 0.80), (0.34, 0.70)], 0.08, BROWN)
    c.star(0.24, 0.24, 0.12, 0.05, 4, -math.pi / 2, WHITE)


def e_mage(c):
    c.poly([(0.50, 0.06), (0.70, 0.62), (0.30, 0.62)], (110, 90, 220, 255))
    c.ellipse(0.5, 0.66, 0.38, 0.10, fill=(90, 70, 200, 255))
    c.line([(0.34, 0.54), (0.66, 0.54)], 0.045, GOLD)
    c.star(0.54, 0.30, 0.07, 0.03, 4, -math.pi / 2, GOLD)
    c.star(0.22, 0.28, 0.07, 0.03, 4, -math.pi / 2, CYAN)
    c.star(0.80, 0.80, 0.06, 0.025, 4, -math.pi / 2, CYAN)


def e_rogue(c):
    c.blade((0.22, 0.78), (0.80, 0.20), 0.13, STEEL)
    c.blade((0.78, 0.78), (0.20, 0.20), 0.13, (210, 220, 236, 255))
    c.guard((0.28, 0.72), (1, -1), 0.20, 0.06, GOLD)
    c.guard((0.72, 0.72), (-1, -1), 0.20, 0.06, GOLD)
    c.drop(0.5, 0.52, 0.07, RED)


def e_warrior(c):
    c.poly([(0.22, 0.16), (0.78, 0.16), (0.78, 0.56), (0.50, 0.90), (0.22, 0.56)], (196, 202, 220, 255))
    c.poly([(0.28, 0.23), (0.72, 0.23), (0.72, 0.54), (0.50, 0.80), (0.28, 0.54)], (200, 70, 60, 255))
    c.line([(0.50, 0.25), (0.50, 0.76)], 0.05, GOLD)
    c.line([(0.30, 0.44), (0.70, 0.44)], 0.05, GOLD)


def e_acolyte(c):
    for i in range(8):
        a = i * math.pi / 4 + math.pi / 8
        c.line([(0.5 + math.cos(a) * 0.34, 0.42 + math.sin(a) * 0.34), (0.5 + math.cos(a) * 0.46, 0.42 + math.sin(a) * 0.46)], 0.035, (255, 244, 190, 255))
    c.poly([(0.44, 0.14), (0.56, 0.14), (0.56, 0.32), (0.72, 0.32), (0.72, 0.44), (0.56, 0.44), (0.56, 0.90), (0.44, 0.90),
            (0.44, 0.44), (0.28, 0.44), (0.28, 0.32), (0.44, 0.32)], WHITE)


def e_samurai(c):
    c.blade((0.18, 0.86), (0.88, 0.14), 0.14, STEEL, curve=-0.05)
    c.guard((0.26, 0.76), (1, -1), 0.22, 0.06, GOLD)
    c.line([(0.12, 0.92), (0.24, 0.80)], 0.09, (60, 50, 70, 255))
    c.circle(0.74, 0.70, 0.17, fill=(255, 170, 190, 255))
    c.circle(0.74, 0.70, 0.07, fill=(255, 214, 120, 255))


EMBLEMS = {"novice": e_novice, "mage": e_mage, "rogue": e_rogue, "warrior": e_warrior, "acolyte": e_acolyte, "samurai": e_samurai}


# ------------------------------------------------------------------ effects and particles
def effect_icon(kind):
    cv = Cv()
    bg = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    if kind == "bleed":
        cv.drop(0.5, 0.60, 0.24, (214, 40, 52, 255))
        cv.drop(0.5, 0.62, 0.12, (255, 120, 130, 255))
    else:
        cv.star(0.5, 0.5, 0.40, 0.14, 4, -math.pi / 2, GOLD)
        cv.circle(0.5, 0.5, 0.12, fill=WHITE)
    return finish(bg, cv.img, 18)


def particle_slash():
    n = 256
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    mask = Image.new("L", (n, n), 0)
    d = ImageDraw.Draw(mask)
    d.ellipse([n * 0.04, n * 0.06, n * 0.96, n * 0.94], fill=255)  # outer disc, bulge to the right
    cut = Image.new("L", (n, n), 0)
    ImageDraw.Draw(cut).ellipse([-n * 0.30, n * 0.00, n * 0.84, n * 1.00], fill=255)
    mask = ImageChops.subtract(mask, cut)
    soft = mask.filter(ImageFilter.GaussianBlur(5))
    glow = mask.filter(ImageFilter.GaussianBlur(14)).point(lambda v: int(v * 0.55))
    solid = Image.new("RGBA", (n, n), (255, 255, 255, 255))
    glowc = Image.new("RGBA", (n, n), (150, 215, 255, 255))
    img.paste(glowc, (0, 0), glow)
    img.paste(solid, (0, 0), soft)
    return img.resize((64, 64), Image.LANCZOS)


def particle_rune():
    n = 512
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = n / 2
    col = (255, 255, 255, 255)
    d.ellipse([c - 240, c - 240, c + 240, c + 240], outline=col, width=12)
    d.ellipse([c - 205, c - 205, c + 205, c + 205], outline=(255, 255, 255, 150), width=5)
    d.ellipse([c - 150, c - 150, c + 150, c + 150], outline=col, width=8)
    for i in range(12):
        a = i * math.pi / 6
        d.line([(c + math.cos(a) * 160, c + math.sin(a) * 160), (c + math.cos(a) * 232, c + math.sin(a) * 232)], fill=(255, 255, 255, 170), width=5)
    # hexagram
    for off in (0, math.pi / 3):
        pts = [(c + math.cos(off + i * 2 * math.pi / 3 - math.pi / 2) * 150, c + math.sin(off + i * 2 * math.pi / 3 - math.pi / 2) * 150) for i in range(3)]
        d.polygon(pts, outline=col, width=8)
    for i in range(6):
        a = i * math.pi / 3
        x, y = c + math.cos(a) * 190, c + math.sin(a) * 190
        d.ellipse([x - 12, y - 12, x + 12, y + 12], fill=col)
    d.ellipse([c - 22, c - 22, c + 22, c + 22], fill=col)
    glow = img.filter(ImageFilter.GaussianBlur(6))
    out = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    out.alpha_composite(glow)
    out.alpha_composite(img)
    return out.resize((128, 128), Image.LANCZOS)


def particle_spark():
    n = 16
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    px = img.load()
    for y in range(n):
        for x in range(n):
            r = math.hypot(x - 7.5, y - 7.5) / 7.5
            a = max(0.0, 1.0 - r) ** 1.6
            px[x, y] = (255, 255, 255, int(255 * a))
    return img


# ------------------------------------------------------------------ main
def save(img, *parts):
    path = os.path.join(RES, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, optimize=True)


def write_json(obj, *parts):
    path = os.path.join(RES, *parts)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2, sort_keys=False)
        f.write("\n")


MCLANG_EN = {
    "key.categories.fantasyclasses": "Fantasy Classes",
    "key.fantasyclasses.class_info": "Class window",
    "key.fantasyclasses.party": "Party window",
    "effect.fantasyclasses.bleed": "Bleeding",
    "effect.fantasyclasses.blessing": "Blessing",
}
MCLANG_TH = {
    "key.categories.fantasyclasses": "Fantasy Classes (อาชีพ)",
    "key.fantasyclasses.class_info": "หน้าต่างอาชีพ",
    "key.fantasyclasses.party": "หน้าต่างปาร์ตี้",
    "effect.fantasyclasses.bleed": "เลือดไหล",
    "effect.fantasyclasses.blessing": "พรศักดิ์สิทธิ์",
}
for _i in range(1, 7):
    MCLANG_EN["key.fantasyclasses.skill_%d" % _i] = "Skill slot %d" % _i
    MCLANG_TH["key.fantasyclasses.skill_%d" % _i] = "ช่องสกิล %d" % _i


def main():
    sheet = None
    if "--sheet" in sys.argv:
        sheet = sys.argv[sys.argv.index("--sheet") + 1]
    tiles = []
    for sid, cls, passive in SKILLS:
        cv = Cv()
        GLYPHS[sid](cv)
        img = finish(background(CLASS_COLORS[cls], passive), cv.img)
        save(img, "textures", "skill", sid + ".png")
        write_json({"texture": {"blur": True}}, "textures", "skill", sid + ".png.mcmeta")
        tiles.append(img)
    for cls, fn in EMBLEMS.items():
        cv = Cv()
        fn(cv)
        base = rgb(CLASS_COLORS[cls])
        bg = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        d = ImageDraw.Draw(bg)
        d.ellipse([3, 3, S - 4, S - 4], fill=mixc(base, (10, 12, 24), 0.55) + (255,), outline=(14, 16, 28, 255), width=5)
        d.ellipse([9, 9, S - 10, S - 10], outline=base + (255,), width=4)
        img = finish(bg, cv.img)
        save(img, "textures", "class", cls + ".png")
        write_json({"texture": {"blur": True}}, "textures", "class", cls + ".png.mcmeta")
        tiles.append(img)
    for kind in ("bleed", "blessing"):
        save(effect_icon(kind), "textures", "mob_effect", kind + ".png")
    save(particle_slash(), "textures", "particle", "slash_wave.png")
    save(particle_rune(), "textures", "particle", "rune_circle.png")
    save(particle_spark(), "textures", "particle", "spark.png")
    for name in ("slash_wave", "rune_circle", "spark"):
        write_json({"textures": ["fantasyclasses:" + name]}, "particles", name + ".json")
    write_json(MCLANG_EN, "lang", "en_us.json")
    write_json(MCLANG_TH, "lang", "th_th.json")
    print("wrote %d skill icons, %d class emblems, 2 effect icons, 3 particles" % (len(SKILLS), len(EMBLEMS)))
    if sheet:
        cols = 11
        rows = (len(tiles) + cols - 1) // cols
        sh = Image.new("RGBA", (cols * 136, rows * 136), (52, 56, 72, 255))
        for i, t in enumerate(tiles):
            sh.alpha_composite(t.resize((128, 128), Image.NEAREST), ((i % cols) * 136 + 4, (i // cols) * 136 + 4))
        sh.save(sheet)
        # also the actual in-game size (16 px, nearest) for a legibility check
        small = Image.new("RGBA", (cols * 20, rows * 20), (52, 56, 72, 255))
        for i, t in enumerate(tiles):
            small.alpha_composite(t.resize((16, 16), Image.LANCZOS), ((i % cols) * 20 + 2, (i // cols) * 20 + 2))
        small.resize((small.width * 6, small.height * 6), Image.NEAREST).save(sheet.replace(".png", "_16px.png"))


if __name__ == "__main__":
    main()
