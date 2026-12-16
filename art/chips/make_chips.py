#!/usr/bin/env python3
"""Generates the dragon-themed sobriety chips.

Writes each chip twice from one definition: an SVG in art/chips/ (to view, share or print) and an
Android vector drawable in app/src/main/res/drawable/ (what the app shows). Edit the designs here
and rerun: python3 art/chips/make_chips.py
"""
import math
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SVG_DIR = ROOT / "art" / "chips"
VD_DIR = ROOT / "app" / "src" / "main" / "res" / "drawable"
SIZE = 120


# Shapes ---------------------------------------------------------------------------------------

def circle(cx, cy, r, **style):
    d = f"M{cx - r:g},{cy:g} a{r:g},{r:g} 0 1,0 {2 * r:g},0 a{r:g},{r:g} 0 1,0 {-2 * r:g},0 Z"
    return (d, style)


def ellipse(cx, cy, rx, ry, **style):
    d = f"M{cx - rx:g},{cy:g} a{rx:g},{ry:g} 0 1,0 {2 * rx:g},0 a{rx:g},{ry:g} 0 1,0 {-2 * rx:g},0 Z"
    return (d, style)


def path(d, **style):
    return (" ".join(d.split()), style)


def mirror(d):
    """Mirrors absolute path data (M/L/Q/C/Z only) across the vertical center line."""
    out, tokens = [], re.findall(r"[A-Za-z]|-?[\d.]+", d)
    i, axis_x = 0, True
    while i < len(tokens):
        t = tokens[i]
        if t.isalpha():
            out.append(t)
            axis_x = True
        else:
            v = float(t)
            out.append(f"{SIZE - v:g}" if axis_x else f"{v:g}")
            axis_x = not axis_x
        i += 1
    return " ".join(out)


def coin(rim, rim_dark, face):
    """The chip itself: a rim with a beaded ring and a flat face."""
    beads = [circle(60 + 53 * math.cos(a), 60 + 53 * math.sin(a), 1.6, fill=rim_dark)
             for a in (2 * math.pi * k / 36 for k in range(36))]
    return [
        circle(60, 60, 58, fill=rim_dark),
        circle(60, 60, 56.5, fill=rim),
        *beads,
        circle(60, 60, 49, fill=rim_dark),
        circle(60, 60, 47.5, fill=face),
    ]


def sparkle(x, y, s, fill):
    return path(f"M{x},{y - s} Q{x},{y} {x + s},{y} Q{x},{y} {x},{y + s} Q{x},{y} {x - s},{y} Q{x},{y} {x},{y - s} Z", fill=fill)


EGG = "M60,30 C75,30 84,55 84,68 C84,82 73,92 60,92 C47,92 36,82 36,68 C36,55 45,30 60,30 Z"
SHELL, SHELL_LINE, SPECKLE = "#F6E7C8", "#8A6A3A", "#C9A26B"
INK = "#1E2A22"

def speckled_egg():
    return [
        path(EGG, fill=SHELL, stroke=SHELL_LINE, sw=2),
        circle(50, 52, 3, fill=SPECKLE), circle(68, 60, 4, fill=SPECKLE),
        circle(55, 76, 3.2, fill=SPECKLE), circle(71, 79, 2.4, fill=SPECKLE), circle(46, 67, 2.2, fill=SPECKLE),
    ]


# Designs --------------------------------------------------------------------------------------

def day_one():  # 24 hours: a dragon egg
    return coin("#6DB38A", "#3E7A57", "#DDF0E2") + speckled_egg() + [
        sparkle(84, 36, 5, "#FFFFFF"), sparkle(34, 44, 3.5, "#FFFFFF"),
    ]


def week_1():  # the egg starts to crack
    return coin("#4FA6A0", "#2D6E69", "#D6F0EE") + speckled_egg() + [
        path("M40,62 L49,57 L54,65 L61,55 L67,64 L73,57 L80,61", stroke=SHELL_LINE, sw=2.5, cap="round", join="round"),
        path("M61,55 L63,49", stroke=SHELL_LINE, sw=2, cap="round"),
    ]


def week_2():  # a hatchling peeks out
    green, belly = "#7CC38E", "#B9E3C2"
    return coin("#5C9BD1", "#336B9E", "#DCEBF8") + [
        path("M47,44 L44,32 L54,41 Z", fill=SHELL, stroke=SHELL_LINE, sw=1.5, join="round"),
        path("M73,44 L76,32 L66,41 Z", fill=SHELL, stroke=SHELL_LINE, sw=1.5, join="round"),
        circle(60, 56, 17, fill=green, stroke="#3F7D50", sw=2),
        ellipse(60, 63, 8, 5, fill=belly),
        circle(53, 53, 3.4, fill=INK), circle(67, 53, 3.4, fill=INK),
        circle(54.2, 51.8, 1.1, fill="#FFFFFF"), circle(68.2, 51.8, 1.1, fill="#FFFFFF"),
        ellipse(47, 59, 3, 1.8, fill="#F2A7B5"), ellipse(73, 59, 3, 1.8, fill="#F2A7B5"),
        path("M56,61 Q60,64 64,61", stroke=INK, sw=1.6, cap="round"),
        path("M36,68 L44,61 L50,68 L57,60 L63,68 L70,61 L77,67 L84,64 C84,82 73,92 60,92 C47,92 36,82 36,68 Z",
             fill=SHELL, stroke=SHELL_LINE, sw=2, join="round"),
        circle(50, 80, 2.6, fill=SPECKLE), circle(69, 83, 3, fill=SPECKLE),
    ]


def week_3():  # first footprint
    print_ = "#3F6B4E"
    return coin("#C9A66B", "#8C6F3D", "#F5EAD3") + [
        path("M60,62 C72,62 76,74 74,80 C72,87 66,88 60,88 C54,88 48,87 46,80 C44,74 48,62 60,62 Z", fill=print_),
        ellipse(44, 55, 6, 8, fill=print_), ellipse(60, 48, 6.5, 9, fill=print_), ellipse(76, 55, 6, 8, fill=print_),
        path("M41,48 L43,36 L47,47 Z", fill=print_, join="round"),
        path("M57,40 L60,27 L63,40 Z", fill=print_, join="round"),
        path("M73,47 L77,36 L79,48 Z", fill=print_, join="round"),
    ]


def month_1():  # claw marks
    slash = "#B5473A"
    return coin("#CD7F4A", "#8F512A", "#FBEBDD") + [
        path("M42,36 Q52,60 44,86", stroke=slash, sw=7, cap="round"),
        path("M59,32 Q69,58 61,88", stroke=slash, sw=7, cap="round"),
        path("M76,36 Q86,60 78,86", stroke=slash, sw=7, cap="round"),
        path("M44,40 Q51,56 48,70", stroke="#E58A7C", sw=2, cap="round"),
        path("M61,36 Q68,54 65,70", stroke="#E58A7C", sw=2, cap="round"),
        path("M78,40 Q85,56 82,70", stroke="#E58A7C", sw=2, cap="round"),
    ]


def scale(x, y, fill, line):
    return [
        path(f"M{x - 9},{y - 7} L{x + 9},{y - 7} L{x + 9},{y} A9,9 0 0,1 {x - 9},{y} Z", fill=fill, stroke=line, sw=1.5, join="round"),
        path(f"M{x - 5},{y - 2} Q{x},{y + 5} {x + 5},{y - 2}", stroke="#A8DDB9", sw=1.4, cap="round"),
    ]


def month_2():  # a patch of scales
    rows = [(40, [60]), (51, [52, 68]), (62, [44, 60, 76]), (73, [52, 68]), (84, [60])]
    shapes = coin("#4E9A6B", "#2C6443", "#E1F2E6")
    for y, xs in rows:
        for x in xs:
            shapes += scale(x, y, "#4F8F6A", "#2F5E43")
    return shapes


def month_3():  # a scaly wing
    wing, bone = "#9B7BCB", "#5B3F86"
    return coin("#8A6BBF", "#5B4288", "#EEE6F8") + [
        path("M34,82 L58,34 L90,44 Q80,54 84,66 Q72,63 70,76 Q60,71 56,84 Q46,78 34,82 Z", fill=wing, stroke=bone, sw=2, join="round"),
        path("M58,34 L84,66", stroke=bone, sw=2.5, cap="round"),
        path("M58,34 L70,76", stroke=bone, sw=2.5, cap="round"),
        path("M58,34 L56,84", stroke=bone, sw=2.5, cap="round"),
        path("M58,34 L53,25 L62,31 Z", fill="#F6E7C8", stroke=bone, sw=1.2, join="round"),
        circle(70, 50, 2.2, fill="#C7B3E6"), circle(64, 60, 2.2, fill="#C7B3E6"), circle(75, 61, 1.8, fill="#C7B3E6"),
    ]


def gold_coin(x, y, r):
    return [circle(x, y, r, fill="#F2C94C", stroke="#B8862B", sw=1.5), circle(x, y, r * 0.55, stroke="#D9A73A", sw=1.2)]


def month_6():  # the hoard
    shapes = coin("#E0B040", "#9E7620", "#2F3D6B") + [
        path("M28,88 Q60,46 92,88 Z", fill="#E9B949", stroke="#B8862B", sw=2, join="round"),
    ]
    for x, y, r in [(46, 79, 7), (60, 71, 7), (75, 80, 7), (57, 85, 6), (68, 63, 5.5), (40, 86, 5), (82, 87, 5)]:
        shapes += gold_coin(x, y, r)
    return shapes + [
        path("M60,40 L68,50 L60,62 L52,50 Z", fill="#D9475C", stroke="#8E2235", sw=1.5, join="round"),
        path("M52,50 L68,50", stroke="#8E2235", sw=1.2),
        path("M57,44 L55,49", stroke="#FFB3BF", sw=1.5, cap="round"),
        sparkle(36, 54, 4, "#FFF3C4"), sparkle(85, 58, 3.5, "#FFF3C4"), sparkle(76, 40, 3, "#FFF3C4"),
    ]


def month_9():  # a dragon's eye opens
    return coin("#B8433F", "#7A2724", "#3A1E1E") + [
        path("M26,60 Q60,30 94,60 Q60,90 26,60 Z", fill="#F2C94C", stroke="#E0812F", sw=2.5, join="round"),
        circle(60, 60, 15, fill="#F59E3A"),
        path("M60,44 Q67,60 60,76 Q53,60 60,44 Z", fill="#151515"),
        circle(66, 53, 2.6, fill="#FFFFFF"),
        path("M30,48 L36,40 L40,47 L46,37 L50,44 L57,34 L60,42 L64,34 L70,44 L74,37 L80,47 L84,40 L90,48",
             stroke="#E0812F", sw=2, cap="round", join="round"),
    ]


LEFT_WING = "M56,62 L30,36 Q28,50 20,56 Q30,61 27,70 Q36,70 38,79 Q47,74 56,72 Z"


def year_1():  # wings spread around a heart gem
    wing, bone = "#4C7FCF", "#24467F"
    shapes = coin("#E0B040", "#9E7620", "#1F2A4A")
    for d in (LEFT_WING, mirror(LEFT_WING)):
        shapes.append(path(d, fill=wing, stroke=bone, sw=2, join="round"))
    for d in ("M56,62 L20,56", "M56,62 L27,70", "M56,62 L38,79"):
        shapes += [path(d, stroke=bone, sw=2, cap="round"), path(mirror(d), stroke=bone, sw=2, cap="round")]
    return shapes + [
        path("M60,80 C46,70 46,58 53,56 C57,55 60,59 60,61 C60,59 63,55 67,56 C74,58 74,70 60,80 Z",
             fill="#E2485F", stroke="#8E2235", sw=1.8, join="round"),
        path("M53,61 Q54,58 57,58", stroke="#FFB3BF", sw=1.6, cap="round"),
        sparkle(60, 38, 5, "#FFE08A"), sparkle(44, 44, 2.5, "#FFE08A"), sparkle(76, 44, 2.5, "#FFE08A"),
    ]


def month_18():  # dragonfire
    return coin("#E8743B", "#A84A1C", "#2B2B33") + [
        path("M60,26 C70,42 86,52 81,72 C78,86 69,92 60,92 C51,92 42,86 39,72 C37,60 45,54 49,44 "
             "C51,54 55,56 57,58 C55,48 55,37 60,26 Z", fill="#F2873A", stroke="#B94E1B", sw=1.8, join="round"),
        path("M60,54 C67,63 73,69 71,78 C69,86 65,89 60,89 C55,89 51,86 49,78 C48,71 54,65 60,54 Z", fill="#FFD166"),
        path("M60,70 C63,74 65,78 64,82 C63,85 61,86 60,86 C59,86 57,85 56,82 C55,78 57,74 60,70 Z", fill="#FFF4D6"),
        sparkle(36, 40, 3, "#FFD166"), sparkle(86, 46, 3.5, "#FFD166"),
    ]


def years():  # medallion ringed with scales; the app writes the year count in the middle
    shapes = coin("#D9B44A", "#8E7020", "#1E3B34")
    for k in range(14):
        a = 2 * math.pi * k / 14 - math.pi / 2
        x, y = 60 + 38 * math.cos(a), 60 + 38 * math.sin(a)
        shapes.append(circle(round(x, 2), round(y, 2), 5.5, fill="#3F8F6E", stroke="#9FE0C1", sw=1.2))
    return shapes + [
        circle(60, 60, 28, fill="#173029", stroke="#D9B44A", sw=2),
    ]


CHIPS = {
    "chip_day_one": day_one, "chip_week_1": week_1, "chip_week_2": week_2, "chip_week_3": week_3,
    "chip_month_1": month_1, "chip_month_2": month_2, "chip_month_3": month_3, "chip_month_6": month_6,
    "chip_month_9": month_9, "chip_year_1": year_1, "chip_month_18": month_18, "chip_years": years,
}


# Writers --------------------------------------------------------------------------------------

def to_svg(shapes):
    lines = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{SIZE}" height="{SIZE}" viewBox="0 0 {SIZE} {SIZE}">']
    for d, s in shapes:
        attrs = [f'd="{d}"', f'fill="{s.get("fill", "none")}"']
        if "stroke" in s:
            attrs += [f'stroke="{s["stroke"]}"', f'stroke-width="{s.get("sw", 1):g}"']
            if "cap" in s:
                attrs.append(f'stroke-linecap="{s["cap"]}"')
            if "join" in s:
                attrs.append(f'stroke-linejoin="{s["join"]}"')
        lines.append(f'  <path {" ".join(attrs)}/>')
    lines.append("</svg>")
    return "\n".join(lines) + "\n"


def to_vector_drawable(name, shapes):
    lines = [
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>",
        f"<!-- Generated by art/chips/make_chips.py from {name}.svg. Do not edit by hand. -->",
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        f'    android:width="{SIZE}dp"', f'    android:height="{SIZE}dp"',
        f'    android:viewportWidth="{SIZE}"', f'    android:viewportHeight="{SIZE}">',
    ]
    for d, s in shapes:
        attrs = [f'android:pathData="{d}"']
        if "fill" in s:
            attrs.append(f'android:fillColor="{s["fill"]}"')
        if "stroke" in s:
            attrs += [f'android:strokeColor="{s["stroke"]}"', f'android:strokeWidth="{s.get("sw", 1):g}"']
            if "cap" in s:
                attrs.append(f'android:strokeLineCap="{s["cap"]}"')
            if "join" in s:
                attrs.append(f'android:strokeLineJoin="{s["join"]}"')
        lines.append("    <path " + "\n        ".join(attrs) + " />")
    lines.append("</vector>")
    return "\n".join(lines) + "\n"


if __name__ == "__main__":
    for name, design in CHIPS.items():
        shapes = design()
        (SVG_DIR / f"{name}.svg").write_text(to_svg(shapes))
        (VD_DIR / f"{name}.xml").write_text(to_vector_drawable(name, shapes))
    print(f"Wrote {len(CHIPS)} chips")
