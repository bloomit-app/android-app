#!/usr/bin/env python3
"""App icon: adaptive layers (108 dp), monochrome icon, legacy mipmaps and Play Store icon, from logo.svg."""
import os
import subprocess

from PIL import Image, ImageDraw
from svgelements import SVG, Matrix, Path, Shape

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")
OUT = os.path.join(ROOT, "design", "launcher")
os.makedirs(OUT, exist_ok=True)

# Plain light background, the leaf alone in the middle
BACKGROUND = "#EEF6E2"
# The visible part of an adaptive icon is a circle of 66 dp in the 108 dp layer
LEAF_HEIGHT = 50
MONO_HEIGHT = 52


def fmt(v):
    s = f"{v:.2f}".rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def d_of(p):
    out = []
    for seg in p.segments():
        n = type(seg).__name__
        if n == "Move":
            out.append(f"M{fmt(seg.end.x)},{fmt(seg.end.y)}")
        elif n == "Line":
            out.append(f"L{fmt(seg.end.x)},{fmt(seg.end.y)}")
        elif n == "CubicBezier":
            out.append(f"C{fmt(seg.control1.x)},{fmt(seg.control1.y)} {fmt(seg.control2.x)},{fmt(seg.control2.y)} {fmt(seg.end.x)},{fmt(seg.end.y)}")
        elif n == "QuadraticBezier":
            out.append(f"Q{fmt(seg.control.x)},{fmt(seg.control.y)} {fmt(seg.end.x)},{fmt(seg.end.y)}")
        elif n == "Arc":
            for c in seg.as_cubic_curves():
                out.append(f"C{fmt(c.control1.x)},{fmt(c.control1.y)} {fmt(c.control2.x)},{fmt(c.control2.y)} {fmt(c.end.x)},{fmt(c.end.y)}")
        elif n == "Close":
            out.append("Z")
    return "".join(out)


svg = SVG.parse(os.path.join(ROOT, "design", "icons_figma", "logo.svg"), reify=True)
items = []
for el in svg.elements():
    if isinstance(el, Shape) and el.fill is not None and el.fill.value is not None:
        p = Path(el)
        p.reify()
        items.append((p, el.fill))
x0 = min(p.bbox()[0] for p, _ in items)
y0 = min(p.bbox()[1] for p, _ in items)
x1 = max(p.bbox()[2] for p, _ in items)
y1 = max(p.bbox()[3] for p, _ in items)


def placed(target_h, cx, cy):
    s = target_h / (y1 - y0)
    m = Matrix(f"translate({cx - (x0 + x1) / 2 * s},{cy - (y0 + y1) / 2 * s}) scale({s})")
    res = []
    for p, c in items:
        q = p * m
        q.reify()
        res.append((d_of(q), "#%02X%02X%02X" % (c.red, c.green, c.blue)))
    return res


fg = placed(LEAF_HEIGHT, 54, 54)
mono = placed(MONO_HEIGHT, 54, 54)


def vec(body):
    return ('<?xml version="1.0" encoding="utf-8"?>\n<vector xmlns:android="http://schemas.android.com/apk/res/android"'
            '\n    android:width="108dp"\n    android:height="108dp"\n    android:viewportWidth="108"\n    android:viewportHeight="108">\n' + body + '</vector>\n')


bg_xml = vec(f'    <path android:fillColor="#FF{BACKGROUND[1:]}" android:pathData="M0,0h108v108h-108z" />\n')
fg_xml = vec("".join(f'    <path android:fillColor="#FF{c[1:]}" android:pathData="{d}" />\n' for d, c in fg))
mono_xml = vec("".join(f'    <path android:fillColor="#FF000000" android:pathData="{d}" />\n' for d, _ in mono))
for name, x in [("ic_launcher_background", bg_xml), ("ic_launcher_foreground", fg_xml), ("ic_launcher_monochrome", mono_xml)]:
    with open(os.path.join(RES, "drawable", name + ".xml"), "w") as f:
        f.write(x)

# Preview and legacy mipmaps
full_svg = (f'<svg xmlns="http://www.w3.org/2000/svg" width="108" height="108" viewBox="0 0 108 108">'
            f'<rect width="108" height="108" fill="{BACKGROUND}"/>' +
            "".join(f'<path d="{d}" fill="{c}"/>' for d, c in fg) + '</svg>')
with open(os.path.join(OUT, "launcher_full.svg"), "w") as f:
    f.write(full_svg)
subprocess.run(["rsvg-convert", "-w", "1024", os.path.join(OUT, "launcher_full.svg"), "-o", "/tmp/full.png"], check=True)
full = Image.open("/tmp/full.png").convert("RGBA")
# Visible part of a legacy icon: the 72 dp in the middle of the 108 dp
crop = full.crop((int(1024 * 18 / 108), int(1024 * 18 / 108), int(1024 * 90 / 108), int(1024 * 90 / 108)))


def rounded(img, radius_ratio):
    m = Image.new("L", img.size, 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, img.size[0] - 1, img.size[1] - 1], int(img.size[0] * radius_ratio), fill=255)
    o = Image.new("RGBA", img.size, (0, 0, 0, 0))
    o.paste(img, (0, 0), m)
    return o


sizes = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
for dens, px in sizes.items():
    d = os.path.join(RES, f"mipmap-{dens}")
    os.makedirs(d, exist_ok=True)
    sq = crop.resize((px, px), Image.LANCZOS)
    pad = int(px * 0.04)
    inner = sq.resize((px - 2 * pad, px - 2 * pad), Image.LANCZOS)
    canvas = Image.new("RGBA", (px, px), (0, 0, 0, 0))
    canvas.paste(rounded(inner, 0.22), (pad, pad), rounded(inner, 0.22))
    canvas.save(os.path.join(d, "ic_launcher.webp"), "WEBP", quality=95, method=6)
    canvas2 = Image.new("RGBA", (px, px), (0, 0, 0, 0))
    circ = rounded(inner, 0.5)
    canvas2.paste(circ, (pad, pad), circ)
    canvas2.save(os.path.join(d, "ic_launcher_round.webp"), "WEBP", quality=95, method=6)
# Play Store icon: full square, Google Play rounds the corners itself
crop.resize((512, 512), Image.LANCZOS).save(os.path.join(OUT, "play_store_512.png"))
rounded(crop.resize((512, 512), Image.LANCZOS), 0.5).save("/tmp/preview_round.png")
print("OK")
