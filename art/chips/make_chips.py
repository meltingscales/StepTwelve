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
# A shape is (path data, style). Style keys: fill (a color or a gradient), stroke, sw (stroke
# width), cap, join, op (fill opacity), sop (stroke opacity), rule ("evenodd").

def circle_d(cx, cy, r):
    return f"M{cx - r:g},{cy:g} a{r:g},{r:g} 0 1,0 {2 * r:g},0 a{r:g},{r:g} 0 1,0 {-2 * r:g},0 Z"


def circle(cx, cy, r, **style):
    return (circle_d(round(cx, 2), round(cy, 2), round(r, 2)), style)


def ellipse(cx, cy, rx, ry, **style):
    cx, cy, rx, ry = (round(v, 2) for v in (cx, cy, rx, ry))
    d = f"M{cx - rx:g},{cy:g} a{rx:g},{ry:g} 0 1,0 {2 * rx:g},0 a{rx:g},{ry:g} 0 1,0 {-2 * rx:g},0 Z"
    return (d, style)


def path(d, **style):
    return (" ".join(d.split()), style)


def clipped(clip_d, shapes):
    """Shows [shapes] only inside the outline [clip_d]."""
    return [("clip", clip_d)] + shapes + [("endclip", None)]


def lin(x1, y1, x2, y2, *stops):
    """Linear gradient; stops are (offset, color)."""
    return ("lin", (x1, y1, x2, y2), stops)


def rad(cx, cy, r, *stops):
    """Radial gradient; stops are (offset, color)."""
    return ("rad", (cx, cy, r), stops)


def tf(d, k=1.0, ox=0.0, oy=0.0, flip=False):
    """Scales absolute path data (M/L/Q/C/Z only) by k, optionally mirrors x, then moves it to (ox, oy)."""
    out, is_x = [], True
    for t in re.findall(r"[A-Za-z]|-?\d*\.?\d+", d):
        if t.isalpha():
            out.append(t)
            is_x = True
        else:
            v = float(t)
            v = ox + k * (-v if flip else v) if is_x else oy + k * v
            out.append(f"{round(v, 2):g}")
            is_x = not is_x
    return " ".join(out)


def mirror(d):
    """Mirrors absolute path data across the chip's vertical center line."""
    return tf(d, ox=SIZE, flip=True)


def both(d, **style):
    """A shape and its mirror image."""
    return [path(d, **style), path(mirror(d), **style)]


def polar(r, deg, cx=60, cy=60):
    a = math.radians(deg)
    return round(cx + r * math.cos(a), 2), round(cy + r * math.sin(a), 2)


def sparkle(x, y, s, fill="#FFFFFF", op=1.0):
    return path(f"M{x},{y - s} Q{x},{y} {x + s},{y} Q{x},{y} {x},{y + s} Q{x},{y} {x - s},{y} Q{x},{y} {x},{y - s} Z",
                fill=fill, op=op)


# The coin ---------------------------------------------------------------------------------------

def face(light, dark):
    """The chip's flat middle, lit from above. Motifs go on top of it and under the rim."""
    return [
        circle(60, 60, 49, fill=rad(60, 44, 64, (0, light), (1, dark))),
        path("M15,54 A45,45 0 0,1 105,54 A62,44 0 0,0 15,54 Z", fill="#FFFFFF", op=0.13),
    ]


def rim(light, mid, dark):
    """A poker-chip rim with eight inlays. Drawn last, so it trims anything that runs off the face."""
    shapes = [
        path(circle_d(60, 60, 58.5) + " " + circle_d(60, 60, 47), fill=dark, rule="evenodd"),
        path(circle_d(60, 60, 57) + " " + circle_d(60, 60, 48.5), rule="evenodd",
             fill=lin(22, 12, 98, 108, (0, light), (0.45, mid), (1, dark))),
    ]
    for k in range(8):
        (x1, y1), (x2, y2) = polar(52.75, k * 45 - 9), polar(52.75, k * 45 + 9)
        shapes.append(path(f"M{x1},{y1} A52.75,52.75 0 0,1 {x2},{y2}", stroke=light, sw=5.2, sop=0.85))
    shapes.append(path("M22.5,36 A44.5,44.5 0 0,1 60,15.5", stroke="#FFFFFF", sw=1.6, cap="round", sop=0.45))
    return shapes


def shadow(cx, cy, rx, ry=4, op=0.22):
    return ellipse(cx, cy, rx, ry, fill="#000000", op=op)


# Dragon parts -----------------------------------------------------------------------------------

EGG = "M60,26 C76,26 86,53 86,67 C86,82 74,92 60,92 C46,92 34,82 34,67 C34,53 44,26 60,26 Z"
EGG_FILL = rad(50, 46, 54, (0, "#EFE4FF"), (0.5, "#AE90EA"), (1, "#6747B3"))
EGG_LINE = "#47308C"
GREEN = ("#C6F5A2", "#62C870", "#2E8F50")  # light, mid, dark
GREEN_LINE = "#1F6A3A"
CORAL, CREAM, INK = "#FF8A6B", "#FFF3CF", "#1B2420"


def egg():
    shapes = [path(EGG, fill=EGG_FILL, stroke=EGG_LINE, sw=2)]
    for y, xs in [(45, [60]), (54, [53.5, 66.5]), (63, [47, 60, 73]), (72, [53.5, 66.5]), (81, [60])]:
        for x in xs:
            shapes.append(path(f"M{x - 5.5},{y} Q{x},{y + 7} {x + 5.5},{y}", stroke="#F3EBFF", sw=1.6, cap="round", sop=0.75))
    shapes.append(ellipse(49, 43, 4, 8, fill="#FFFFFF", op=0.4))
    return shapes


def dragon_head(ox, oy, k, horns=True):
    """A round, front-facing dragon face about 48k wide and 38k tall, centered on (ox, oy)."""
    light, mid, dark = GREEN

    def p(d, flip=False, **s):
        if "sw" in s:
            s["sw"] = round(s["sw"] * k, 2)
        return path(tf(d, k, ox, oy, flip), **s)

    def pair(d, **s):
        return [p(d, **dict(s)), p(d, flip=True, **dict(s))]

    def c(x, y, r, **s):
        return circle(ox + k * x, oy + k * y, k * r, **s)

    def e(x, y, rx, ry, **s):
        return ellipse(ox + k * x, oy + k * y, k * rx, k * ry, **s)

    shapes = pair("M-21,-3 L-34,-10 L-29,0 L-35,6 L-22,9 Z", fill=CORAL, stroke="#C2543A", sw=1.2, join="round")
    if horns:
        shapes += pair("M-15,-14 L-19,-28 L-6,-18 Z", fill=CREAM, stroke="#B9975A", sw=1.2, join="round")
        shapes.append(p("M-4,-17 L0,-25 L4,-17 Z", fill=CORAL, stroke="#C2543A", sw=1.2, join="round"))
    shapes += [
        p("M0,-19 C16,-19 24,-9 24,2 C24,13 14,19 0,19 C-14,19 -24,13 -24,2 C-24,-9 -16,-19 0,-19 Z",
          fill=rad(ox - 7 * k, oy - 9 * k, 34 * k, (0, light), (0.55, mid), (1, dark)), stroke=GREEN_LINE, sw=1.6),
        e(0, 9.5, 12.5, 7.5, fill="#D9FBC0", op=0.9),
        c(-4, 7.5, 1.1, fill=GREEN_LINE), c(4, 7.5, 1.1, fill=GREEN_LINE),
        p("M-6,12 Q0,16.5 6,12", stroke=GREEN_LINE, sw=1.5, cap="round"),
        e(-17, 7, 3.6, 2.2, fill="#FF9FB0", op=0.75), e(17, 7, 3.6, 2.2, fill="#FF9FB0", op=0.75),
    ]
    for side in (-1, 1):
        shapes += [
            c(side * 11, -2.5, 6.6, fill="#FFFFFF", stroke=GREEN_LINE, sw=round(1.1 * k, 2)),
            c(side * 10.2, -1.6, 4.1, fill=INK),
            c(side * 10.2 - 1.6, -3.4, 1.6, fill="#FFFFFF"),
            c(side * 10.2 + 1.3, -0.2, 0.8, fill="#FFFFFF", op=0.8),
        ]
    return shapes


# Designs ----------------------------------------------------------------------------------------

def day_one():  # 24 hours: a dragon egg in its nest
    return face("#FFFBE6", "#F6D67E") + [
        sparkle(87, 36, 6), sparkle(31, 42, 4), sparkle(92, 60, 3, op=0.8),
        ellipse(60, 93, 33, 9, fill="#8A5A2B"),
        path("M28,90 L52,97", stroke="#C2924E", sw=2.2, cap="round"), path("M92,90 L68,97", stroke="#C2924E", sw=2.2, cap="round"),
        path("M36,86 L60,98", stroke="#A87535", sw=2.2, cap="round"), path("M85,86 L62,98", stroke="#A87535", sw=2.2, cap="round"),
    ] + egg() + [
        path("M30,91 Q60,103 90,91", stroke="#6E451F", sw=5, cap="round"),
        path("M34,88 L46,95", stroke="#C2924E", sw=2, cap="round"), path("M88,89 L74,95", stroke="#C2924E", sw=2, cap="round"),
        path("M50,97 L66,93", stroke="#D9AE6A", sw=2, cap="round"),
    ] + rim("#B6F0CE", "#55B585", "#2A7450")


def week_1():  # the egg cracks and someone looks out
    return face("#F0FFFB", "#93DCCD") + [shadow(60, 93, 24)] + egg() + [
        path("M46,60 L51,50 L57,55 L62,46 L68,54 L74,50 L76,61 L69,68 L62,63 L55,69 L48,65 Z",
             fill="#1A1630", stroke=EGG_LINE, sw=1.6, join="round"),
        circle(61, 58, 6.2, fill=rad(60, 56, 7, (0, "#FFF2A0"), (1, "#F2A531"))),
        ellipse(61, 58, 1.6, 5, fill="#17130F"),
        circle(63.4, 55.6, 1.5, fill="#FFFFFF"),
        path("M46,60 L39,62 L36,57", stroke=EGG_LINE, sw=1.8, cap="round", join="round"),
        path("M76,61 L82,65 L81,71", stroke=EGG_LINE, sw=1.8, cap="round", join="round"),
        path("M62,46 L60,39 L64,34", stroke=EGG_LINE, sw=1.8, cap="round", join="round"),
        path("M86,34 L93,32 L90,40 Z", fill="#AE90EA", stroke=EGG_LINE, sw=1.2, join="round"),
        path("M27,44 L33,40 L33,47 Z", fill="#AE90EA", stroke=EGG_LINE, sw=1.2, join="round"),
        sparkle(88, 50, 3.5), sparkle(30, 62, 3),
    ] + rim("#B5EEEA", "#45A7A0", "#216B66")


def week_2():  # the hatchling climbs out, still wearing a bit of shell
    shell = dict(fill=EGG_FILL, stroke=EGG_LINE, sw=2, join="round")
    paws = []
    for x in (44, 76):
        paws += [ellipse(x, 69, 6, 4.2, fill=GREEN[1], stroke=GREEN_LINE, sw=1.4)]
        paws += [circle(x + dx, 71.2, 1, fill=CREAM) for dx in (-3, 0, 3)]
    return face("#F3FAFF", "#A5D1F4") + [shadow(60, 94, 25)] + dragon_head(60, 51, 0.86, horns=False) + [
        path("M43,42 L47,35 L53,40 L60,33 L67,40 L73,35 L77,42 C76,31 69,24 60,24 C51,24 44,31 43,42 Z", **shell),
        ellipse(54, 30, 3, 2, fill="#FFFFFF", op=0.4),
        path("M33,71 L40,63 L47,70 L54,62 L60,70 L66,62 L73,70 L80,63 L87,71 C87,85 75,94 60,94 C45,94 33,85 33,71 Z", **shell),
        path("M47,78 Q52.5,85 58,78", stroke="#F3EBFF", sw=1.6, cap="round", sop=0.75),
        path("M62,78 Q67.5,85 73,78", stroke="#F3EBFF", sw=1.6, cap="round", sop=0.75),
        path("M54.5,86 Q60,92 65.5,86", stroke="#F3EBFF", sw=1.6, cap="round", sop=0.75),
    ] + paws + [sparkle(90, 40, 4), sparkle(29, 50, 3)] + rim("#BCDDFA", "#5A9BD6", "#2D6399")


def week_3():  # first footprints
    def paw(k, ox, oy, op):
        s = dict(fill="#5A3B1E", op=op)
        d = ["M0,2 C10,2 18,10 17,19 C16,27 8,30 0,30 C-8,30 -16,27 -17,19 C-18,10 -10,2 0,2 Z",
             "M0,-5 C-5,-5 -7,-14 -5,-20 C-3,-25 3,-25 5,-20 C7,-14 5,-5 0,-5 Z", "M-3,-22 L0,-34 L3,-22 Z"]
        side = ["M-16,0 C-21,-2 -24,-10 -21,-15 C-18,-20 -12,-18 -11,-12 C-10,-6 -12,1 -16,0 Z", "M-22,-17 L-25,-27 L-17,-20 Z"]
        return ([path(tf(x, k, ox, oy), **s) for x in d + side] + [path(tf(x, k, ox, oy, flip=True), **s) for x in side])

    return face("#FFF6DD", "#EBCB8D") + [
        ellipse(34, 88, 5, 2.5, fill="#C9A566"), ellipse(88, 82, 4, 2, fill="#C9A566"), ellipse(80, 30, 3, 1.6, fill="#D9BA80"),
    ] + paw(1.0, 54, 62, 0.9) + paw(0.36, 84, 46, 0.6) + paw(0.36, 36, 38, 0.45) + rim("#F2DDB0", "#C39A58", "#84612B")


def month_1():  # claw marks
    def gouge(x, top, bottom):
        mid = (top + bottom) / 2
        d = (f"M{x},{top} C{x + 10},{top + 16} {x + 11},{mid + 12} {x + 3},{bottom} "
             f"C{x + 2},{mid + 10} {x - 1},{top + 20} {x},{top} Z")
        return [
            path(d, fill=lin(x, top, x + 6, bottom, (0, "#5E1414"), (0.5, "#B23A2E"), (1, "#6E1A16")), stroke="#F7C3A8", sw=1.3, join="round"),
            path(f"M{x + 3.5},{top + 14} C{x + 8},{top + 26} {x + 8.5},{mid + 6} {x + 5.5},{bottom - 14}",
                 stroke="#2B0808", sw=1.6, cap="round", sop=0.55),
        ]

    crumbs = [path(f"M{x},{y} L{x + 3},{y + 1} L{x + 1},{y + 4} Z", fill="#D9A27F") for x, y in [(34, 80), (52, 97), (88, 74), (70, 22)]]
    return face("#FFF6EA", "#F2CBA6") + gouge(40, 30, 88) + gouge(56, 24, 94) + gouge(72, 30, 88) + crumbs \
        + rim("#F6C7A0", "#C97843", "#84441F")


def month_2():  # a hide of scales, a few of them turned to gold
    rows = list(range(100, 8, -10))  # lowest row first, so each row overlaps the one below it
    gold = {(60, 4), (76, 6), (44, 6)}
    shapes = []
    for n, y in enumerate(rows):
        t = (y - 10) / 90
        fill = "#%02X%02X%02X" % (round(70 - 36 * t), round(190 - 60 * t), round(130 + 10 * t))
        offset = 8 if n % 2 else 0
        for x in range(4 + offset, 124, 16):
            golden = (x, n) in gold
            shapes += [
                path(f"M{x - 8},{y - 9} L{x + 8},{y - 9} L{x + 8},{y} A8,8 0 0,1 {x - 8},{y} Z",
                     fill="#F4C74E" if golden else fill, stroke="#7A5A12" if golden else "#14503B", sw=1.4, join="round"),
                path(f"M{x - 4.5},{y + 1} Q{x},{y + 6} {x + 4.5},{y + 1}",
                     stroke="#FFF1B8" if golden else "#C9F7DC", sw=1.3, cap="round", sop=0.9 if golden else 0.55),
            ]
    return [circle(60, 60, 49, fill="#1B5E47")] + clipped(circle_d(60, 60, 49), shapes) + [
        path("M15,54 A45,45 0 0,1 105,54 A62,44 0 0,0 15,54 Z", fill="#FFFFFF", op=0.1),
        sparkle(67, 51, 5, "#FFFFFF"), sparkle(41, 73, 3.5, "#FFFFFF"),
    ] + rim("#B4EBCB", "#3F9A68", "#1F6040")


def month_3():  # a wing unfolds
    bone, line = "#5A3C99", "#40297A"
    return face("#FAF5FF", "#C9B1F0") + [
        sparkle(30, 34, 4), sparkle(92, 84, 3.5), sparkle(24, 62, 2.5),
        path("M34,88 L52,32 L96,38 Q84,48 91,62 Q77,60 78,78 Q64,72 56,92 Q46,84 34,88 Z",
             fill=lin(40, 34, 84, 90, (0, "#DCC6FF"), (0.6, "#A07FE0"), (1, "#7551BF")), stroke=line, sw=2, join="round"),
        path("M52,32 L91,62 Q84,48 96,38 Z", fill="#FFFFFF", op=0.16),
        path("M52,32 L56,92 Q64,72 78,78 Z", fill="#2A1660", op=0.13),
        path("M52,32 L91,62", stroke=bone, sw=2.6, cap="round"),
        path("M52,32 L78,78", stroke=bone, sw=2.6, cap="round"),
        path("M52,32 L56,92", stroke=bone, sw=2.6, cap="round"),
        path("M34,88 L52,32", stroke=bone, sw=6.5, cap="round"),
        path("M52,32 L96,38", stroke=bone, sw=4, cap="round"),
        path("M36,82 L50,38", stroke="#8E6FD1", sw=2.2, cap="round"),
        path("M51,33 L43,22 L56,28 Z", fill=CREAM, stroke="#B9975A", sw=1.2, join="round"),
        circle(40.5, 68, 1.3, fill="#C9B1F0"), circle(44.5, 55, 1.3, fill="#C9B1F0"), circle(48.5, 43, 1.3, fill="#C9B1F0"),
    ] + rim("#DCCBFA", "#8C6AC8", "#553A8E")


def gold_coin(x, y, r):
    return [
        circle(x, y, r, fill=rad(x - r * 0.3, y - r * 0.4, r * 1.3, (0, "#FFE99A"), (1, "#E0A52C")), stroke="#9A6A14", sw=1.3),
        circle(x, y, r * 0.55, stroke="#B8821F", sw=1.1, sop=0.8),
    ]


def month_6():  # the hoard, with a tail curled round it
    shapes = face("#3C4E8C", "#161D3F") + [
        sparkle(30, 44, 4, "#FFF3C4"), sparkle(90, 40, 5, "#FFF3C4"), sparkle(84, 62, 2.5, "#FFF3C4"), sparkle(40, 28, 2.5, "#FFF3C4"),
        path("M22,92 Q60,34 98,92 Z", fill=lin(60, 50, 60, 96, (0, "#FFD86A"), (1, "#C98A1E")), stroke="#9A6A14", sw=1.8, join="round"),
    ]
    for x, y, r in [(60, 62, 6), (50, 71, 6.5), (70, 72, 6.5), (40, 82, 6.5), (59, 80, 7), (79, 83, 6.5), (49, 90, 6), (69, 91, 6)]:
        shapes += gold_coin(x, y, r)
    return shapes + [
        path("M60,36 L69,47 L60,60 L51,47 Z", fill=lin(52, 38, 68, 58, (0, "#FF8FA0"), (1, "#C22B48")), stroke="#7E1A2E", sw=1.5, join="round"),
        path("M51,47 L69,47 M56,47 L60,36 L64,47 L60,60 Z", stroke="#7E1A2E", sw=1, join="round", sop=0.7),
        path("M55,42 L53.5,45.5", stroke="#FFFFFF", sw=1.5, cap="round", sop=0.8),
        path("M39,63 L46,59 L50,66 L43,70 Z", fill="#59D6C2", stroke="#1F7A6C", sw=1.2, join="round"),
        path("M78,66 L84,64 L86,70 L80,72 Z", fill="#7FB2FF", stroke="#2D5BAA", sw=1.2, join="round"),
        path("M104,78 C96,100 58,104 36,94 C28,90 27,82 33,80", stroke=GREEN_LINE, sw=9.5, cap="round"),
        path("M104,78 C96,100 58,104 36,94 C28,90 27,82 33,80", stroke=GREEN[1], sw=6.5, cap="round"),
        path("M96,88 C84,98 60,100 42,94", stroke=GREEN[0], sw=1.6, cap="round", sop=0.7),
        path("M35,84 L27,71 L43,74 Z", fill=CORAL, stroke="#C2543A", sw=1.3, join="round"),
    ] + rim("#FFE9A6", "#DDA935", "#8F6614")


def month_9():  # a dragon's eye opens
    shapes = face("#8E2F2F", "#3D1212")
    for y, xs in [(26, [44, 60, 76]), (36, [30, 90]), (84, [30, 90]), (94, [44, 60, 76])]:
        for x in xs:
            shapes.append(path(f"M{x - 7},{y - 4} Q{x},{y + 7} {x + 7},{y - 4}", stroke="#C96A5A", sw=1.6, cap="round", sop=0.6))
    return shapes + [
        path("M17,60 Q60,22 103,60 Q60,98 17,60 Z", fill="#2A0B0B", op=0.55),
        path("M21,60 Q60,29 99,60 Q60,91 21,60 Z", fill=rad(60, 60, 40, (0, "#FFF2A0"), (0.45, "#F7B23B"), (1, "#B4491A")),
             stroke="#2A0B0B", sw=2.2, join="round"),
        circle(60, 60, 17, stroke="#B4491A", sw=1.2, sop=0.6),
        path("M60,41 Q68.5,60 60,79 Q51.5,60 60,41 Z", fill="#120C0A"),
        circle(67, 51, 3.2, fill="#FFFFFF"), circle(54.5, 68, 1.5, fill="#FFFFFF", op=0.7),
        path("M21,60 Q60,29 99,60 Q60,40 21,60 Z", fill="#2A0B0B", op=0.3),
        path("M19,57 Q60,23 101,57", stroke="#E2725B", sw=2.4, cap="round"),
    ] + rim("#F0A69A", "#B5433C", "#6E1F1C")


LEFT_WING = "M50,66 L22,34 Q25,49 15,55 Q26,59 23,70 Q34,67 38,78 Q44,72 51,72 Z"


def year_1():  # a whole little dragon, holding a heart
    light, mid, dark = GREEN
    wing = dict(fill=lin(20, 36, 50, 78, (0, "#9FF0E0"), (1, "#2FA6A0")), stroke="#1C6E6B", sw=1.8, join="round")
    shapes = face("#34497F", "#121A3A") + [
        sparkle(26, 30, 3.5, "#FFE9A6"), sparkle(95, 32, 4.5, "#FFE9A6"), sparkle(98, 76, 3, "#FFE9A6"), sparkle(22, 82, 3, "#FFE9A6"),
        shadow(60, 99, 26, 3.5, 0.35),
    ] + both(LEFT_WING, **wing)
    for d in ("M50,66 L15,55", "M50,66 L23,70", "M50,66 L38,78"):
        shapes += both(d, stroke="#1C6E6B", sw=1.8, cap="round")
    shapes += [
        path("M72,90 C86,95 96,86 90,74", stroke=GREEN_LINE, sw=8.5, cap="round"),
        path("M72,90 C86,95 96,86 90,74", stroke=mid, sw=5.5, cap="round"),
        path("M90,77 L83,66 L98,66 Z", fill=CORAL, stroke="#C2543A", sw=1.3, join="round"),
        path("M60,56 C73,56 79,71 79,82 C79,92 71,97 60,97 C49,97 41,92 41,82 C41,71 47,56 60,56 Z",
             fill=rad(54, 68, 34, (0, light), (0.6, mid), (1, dark)), stroke=GREEN_LINE, sw=1.6),
        path("M60,63 C68,63 72,74 72,83 C72,90 67,94 60,94 C53,94 48,90 48,83 C48,74 52,63 60,63 Z", fill=CREAM),
        path("M51,86 Q60,89.5 69,86", stroke="#D9B670", sw=1.3, cap="round"),
        path("M53.5,90.5 Q60,93 66.5,90.5", stroke="#D9B670", sw=1.3, cap="round"),
    ]
    for x in (47, 73):
        shapes.append(ellipse(x, 96.5, 7.5, 4.2, fill=mid, stroke=GREEN_LINE, sw=1.4))
        shapes += [circle(x + dx, 98.6, 1, fill=CREAM) for dx in (-3.5, 0, 3.5)]
    shapes += [
        path("M60,86 C50,79 50,70.5 55,69.5 C58,69 60,71.5 60,73 C60,71.5 62,69 65,69.5 C70,70.5 70,79 60,86 Z",
             fill=lin(52, 69, 68, 86, (0, "#FF7F93"), (1, "#C9233F")), stroke="#7E1A2E", sw=1.5, join="round"),
        path("M54.5,74 Q55,71.5 57.5,71.5", stroke="#FFFFFF", sw=1.4, cap="round", sop=0.8),
        ellipse(49.5, 77, 4.6, 3.3, fill=mid, stroke=GREEN_LINE, sw=1.3),
        ellipse(70.5, 77, 4.6, 3.3, fill=mid, stroke=GREEN_LINE, sw=1.3),
    ]
    return shapes + dragon_head(60, 42, 0.88) + rim("#FFE9A6", "#DDA935", "#8F6614")


def month_18():  # dragonfire
    light, mid, dark = GREEN
    return face("#4A3A5E", "#17121F") + [
        sparkle(88, 28, 3, "#FFD166"), sparkle(100, 62, 2.5, "#FFD166"), sparkle(74, 96, 2.5, "#FFD166"),
        path("M50,71 C60,60 66,42 84,30 C81,42 94,46 98,58 C91,57 97,70 91,80 C85,75 80,86 68,83 C60,81 54,77 50,71 Z",
             fill=lin(52, 76, 94, 36, (0, "#FFD34D"), (0.45, "#FF8A2B"), (1, "#E2401C")), stroke="#A82A12", sw=1.6, join="round"),
        path("M52,71 C62,64 68,52 80,43 C79,51 87,54 89,62 C84,62 87,71 83,75 C78,72 74,78 66,77 C60,76 56,74 52,71 Z", fill="#FFE27A"),
        path("M53,71 C60,67 66,61 73,56 C73,61 78,63 79,67 C75,67 76,71 72,72 C66,73 60,73 53,71 Z", fill="#FFF8DC"),
        *clipped(circle_d(60, 60, 49), [
            path("M24,80 C16,90 16,102 20,112 L48,112 C42,102 44,94 52,86 Z",
                 fill=lin(18, 84, 50, 110, (0, mid), (1, dark)), stroke=GREEN_LINE, sw=1.6, join="round"),
            path("M40,90 C36,98 36,104 39,112 L48,112 C42,102 44,94 52,86 Z", fill=CREAM, op=0.9),
        ]),
        path("M28,58 L17,43 L35,52 Z", fill=CREAM, stroke="#B9975A", sw=1.2, join="round"),
        path("M19,70 L10,62 L22,62 Z", fill=CORAL, stroke="#C2543A", sw=1.1, join="round"),
        path("M19,82 L9,80 L19,74 Z", fill=CORAL, stroke="#C2543A", sw=1.1, join="round"),
        path("M19,72 C19,57 32,50 44,53 C51,54.5 55,60 61,61.5 C66,63 66,69 61,70 L47,71.5 L47,74.5 L58,78.5 "
             "C62.5,80 62,86 57,87 C44,92 19,91 19,72 Z",
             fill=rad(34, 62, 36, (0, light), (0.55, mid), (1, dark)), stroke=GREEN_LINE, sw=1.6, join="round"),
        circle(38, 65, 6.6, fill="#FFFFFF", stroke=GREEN_LINE, sw=1.1), circle(39.4, 65.5, 4, fill=INK), circle(38, 63.6, 1.5, fill="#FFFFFF"),
        path("M31,58 Q38,54.5 45,58.5", stroke=GREEN_LINE, sw=1.6, cap="round"),
        ellipse(58, 64, 3.2, 2.2, fill=GREEN[0], op=0.9), circle(58.4, 64.4, 1.1, fill=GREEN_LINE),
        path("M50,71.2 L52,74.5 L54,70.8 Z", fill="#FFFFFF"), path("M51,76 L53,73.2 L55,77.5 Z", fill="#FFFFFF"),
        ellipse(30, 77, 3.6, 2.2, fill="#FF9FB0", op=0.75),
        path("M28,85 Q40,89.5 53,85", stroke=GREEN[0], sw=1.4, cap="round", sop=0.6),
    ] + rim("#FFC79A", "#E8743B", "#8E3A14")


def years():  # a dragon curled in a ring; the app writes the year count in the middle
    light, mid, dark = GREEN
    shapes = face("#27433B", "#0C1714")
    for deg in range(-50, 231, 20):  # back spikes, all round except behind the head
        (x1, y1), (x2, y2), (x3, y3) = polar(38, deg - 5), polar(45.5, deg), polar(38, deg + 5)
        shapes.append(path(f"M{x1},{y1} L{x2},{y2} L{x3},{y3} Z", fill=CORAL, stroke="#C2543A", sw=1, join="round"))
    (ax, ay), (bx, by) = polar(34, -62), polar(34, 242)
    body = f"M{ax},{ay} A34,34 0 1,1 {bx},{by}"
    shapes += [
        path(body, stroke=GREEN_LINE, sw=11.5, cap="round"),
        path(body, stroke=mid, sw=8.5, cap="round"),
    ]
    (ax, ay), (bx, by) = polar(31.2, -58), polar(31.2, 238)
    shapes.append(path(f"M{ax},{ay} A31.2,31.2 0 1,1 {bx},{by}", stroke=CREAM, sw=2.6, cap="round", sop=0.9))
    for deg in range(-40, 221, 20):
        x, y = polar(35.6, deg)
        shapes.append(circle(x, y, 1.2, fill=light, op=0.8))
    tx, ty = polar(34, 242)
    shapes += [
        path(f"M{tx + 1},{ty + 3} L{tx + 12},{ty - 9} L{tx - 4},{ty - 7} Z", fill=CORAL, stroke="#C2543A", sw=1.2, join="round"),
        circle(60, 60, 25.5, fill="#0C1714", op=0.55),
        circle(60, 60, 25.5, stroke="#DDA935", sw=1.4, sop=0.9),
    ]
    return shapes + dragon_head(73, 27, 0.56) + rim("#FFE9A6", "#DDA935", "#8F6614")


CHIPS = {
    "chip_day_one": day_one, "chip_week_1": week_1, "chip_week_2": week_2, "chip_week_3": week_3,
    "chip_month_1": month_1, "chip_month_2": month_2, "chip_month_3": month_3, "chip_month_6": month_6,
    "chip_month_9": month_9, "chip_year_1": year_1, "chip_month_18": month_18, "chip_years": years,
}


# Writers ----------------------------------------------------------------------------------------

def to_svg(shapes):
    defs, body = [], []
    for d, s in shapes:
        if d == "clip":
            cid = f"c{len(defs)}"
            defs.append(f'<clipPath id="{cid}"><path d="{s}"/></clipPath>')
            body.append(f'  <g clip-path="url(#{cid})">')
            continue
        if d == "endclip":
            body.append("  </g>")
            continue
        fill = s.get("fill", "none")
        if isinstance(fill, tuple):
            kind, geo, stops = fill
            gid = f"g{len(defs)}"
            items = "".join(f'<stop offset="{o:g}" stop-color="{c}"/>' for o, c in stops)
            if kind == "lin":
                defs.append(f'<linearGradient id="{gid}" gradientUnits="userSpaceOnUse" x1="{geo[0]:g}" y1="{geo[1]:g}" '
                            f'x2="{geo[2]:g}" y2="{geo[3]:g}">{items}</linearGradient>')
            else:
                defs.append(f'<radialGradient id="{gid}" gradientUnits="userSpaceOnUse" cx="{geo[0]:g}" cy="{geo[1]:g}" '
                            f'r="{geo[2]:g}">{items}</radialGradient>')
            fill = f"url(#{gid})"
        attrs = [f'd="{d}"', f'fill="{fill}"']
        if "op" in s:
            attrs.append(f'fill-opacity="{s["op"]:g}"')
        if s.get("rule") == "evenodd":
            attrs.append('fill-rule="evenodd"')
        if "stroke" in s:
            attrs += [f'stroke="{s["stroke"]}"', f'stroke-width="{s.get("sw", 1):g}"']
            if "sop" in s:
                attrs.append(f'stroke-opacity="{s["sop"]:g}"')
            if "cap" in s:
                attrs.append(f'stroke-linecap="{s["cap"]}"')
            if "join" in s:
                attrs.append(f'stroke-linejoin="{s["join"]}"')
        body.append(f'  <path {" ".join(attrs)}/>')
    lines = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{SIZE}" height="{SIZE}" viewBox="0 0 {SIZE} {SIZE}">']
    if defs:
        lines += ["  <defs>"] + [f"    {x}" for x in defs] + ["  </defs>"]
    return "\n".join(lines + body + ["</svg>"]) + "\n"


def to_vector_drawable(name, shapes):
    lines = [
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>",
        f"<!-- Generated by art/chips/make_chips.py from {name}.svg. Do not edit by hand. -->",
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    xmlns:aapt="http://schemas.android.com/aapt"',
        f'    android:width="{SIZE}dp"', f'    android:height="{SIZE}dp"',
        f'    android:viewportWidth="{SIZE}"', f'    android:viewportHeight="{SIZE}">',
    ]
    for d, s in shapes:
        if d == "clip":
            lines += ["    <group>", f'    <clip-path android:pathData="{s}" />']
            continue
        if d == "endclip":
            lines.append("    </group>")
            continue
        attrs = [f'android:pathData="{d}"']
        fill = s.get("fill")
        if isinstance(fill, str):
            attrs.append(f'android:fillColor="{fill}"')
        if "op" in s:
            attrs.append(f'android:fillAlpha="{s["op"]:g}"')
        if s.get("rule") == "evenodd":
            attrs.append('android:fillType="evenOdd"')
        if "stroke" in s:
            attrs += [f'android:strokeColor="{s["stroke"]}"', f'android:strokeWidth="{s.get("sw", 1):g}"']
            if "sop" in s:
                attrs.append(f'android:strokeAlpha="{s["sop"]:g}"')
            if "cap" in s:
                attrs.append(f'android:strokeLineCap="{s["cap"]}"')
            if "join" in s:
                attrs.append(f'android:strokeLineJoin="{s["join"]}"')
        head = "    <path " + "\n        ".join(attrs)
        if not isinstance(fill, tuple):
            lines.append(head + " />")
            continue
        kind, geo, stops = fill
        if kind == "lin":
            geometry = (f'android:type="linear" android:startX="{geo[0]:g}" android:startY="{geo[1]:g}" '
                        f'android:endX="{geo[2]:g}" android:endY="{geo[3]:g}"')
        else:
            geometry = f'android:type="radial" android:centerX="{geo[0]:g}" android:centerY="{geo[1]:g}" android:gradientRadius="{geo[2]:g}"'
        lines += [head + ">", '        <aapt:attr name="android:fillColor">', f"            <gradient {geometry}>"]
        lines += [f'                <item android:offset="{o:g}" android:color="{c}" />' for o, c in stops]
        lines += ["            </gradient>", "        </aapt:attr>", "    </path>"]
    lines.append("</vector>")
    return "\n".join(lines) + "\n"


if __name__ == "__main__":
    for name, design in CHIPS.items():
        shapes = design()
        (SVG_DIR / f"{name}.svg").write_text(to_svg(shapes))
        (VD_DIR / f"{name}.xml").write_text(to_vector_drawable(name, shapes))
    print(f"Wrote {len(CHIPS)} chips")
