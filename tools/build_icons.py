#!/usr/bin/env python3
"""Turns the icons into matching Android vector drawables (black, tinted by Icon(tint = ...)).

design/icons_figma holds the raw Figma exports: each icon is cropped, centered and scaled to 20 by 20 in a 24 by 24 viewport.
design/icons_custom holds extra icons drawn in the same style, already on a 24 by 24 grid.
Outputs go to app/src/main/res/drawable/ic_*.xml, with SVG previews in design/icons. The logo keeps its colors (ic_logo.xml).

Run from the project root: python3 tools/build_icons.py (needs: pip install svgelements)
"""
import os

from svgelements import SVG, Matrix, Path, Shape, Color

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FIGMA = os.path.join(ROOT, "design", "icons_figma")
CUSTOM = os.path.join(ROOT, "design", "icons_custom")
DRAWABLE = os.path.join(ROOT, "app", "src", "main", "res", "drawable")
PREVIEW = os.path.join(ROOT, "design", "icons")

FIGMA_NAMES = {
    "Vector 2.svg": "ic_nav_home",
    "Ellipse 13 (Stroke).svg": "ic_nav_stats",
    "Star 1.svg": "ic_nav_premium",
    "Rectangle 5 (Stroke).svg": "ic_nav_profile",
    "Ellipse 11.svg": "ic_water_drop",
    "Subtract.svg": "ic_location",
    "Vector-1.svg": "ic_footprints",
    "Vector-2.svg": "ic_badge",
    "Vector-3.svg": "ic_timer",
    "Vector-4.svg": "ic_flame",
    "Vector-5.svg": "ic_glass",
    "Vector-6.svg": "ic_target",
    "Vector.svg": "ic_leaf",
    "logo.svg": "ic_logo",
}

KEEP_COLORS = {"ic_logo"}
# Stroke width shared by the outlined navigation icons
NAV_STROKE = 1.6
BOX = 20.0      # useful area
VIEW = 24.0


def fmt(v):
    s = f"{v:.3f}".rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def path_d(p: Path) -> str:
    out = []
    for seg in p.segments():
        n = type(seg).__name__
        if n == "Move":
            out.append(f"M{fmt(seg.end.x)},{fmt(seg.end.y)}")
        elif n == "Line":
            out.append(f"L{fmt(seg.end.x)},{fmt(seg.end.y)}")
        elif n == "CubicBezier":
            out.append(f"C{fmt(seg.control1.x)},{fmt(seg.control1.y)} {fmt(seg.control2.x)},{fmt(seg.control2.y)} "
                       f"{fmt(seg.end.x)},{fmt(seg.end.y)}")
        elif n == "QuadraticBezier":
            out.append(f"Q{fmt(seg.control.x)},{fmt(seg.control.y)} {fmt(seg.end.x)},{fmt(seg.end.y)}")
        elif n == "Arc":
            for c in seg.as_cubic_curves():
                out.append(f"C{fmt(c.control1.x)},{fmt(c.control1.y)} {fmt(c.control2.x)},{fmt(c.control2.y)} "
                           f"{fmt(c.end.x)},{fmt(c.end.y)}")
        elif n == "Close":
            out.append("Z")
    return "".join(out)


def load(file):
    svg = SVG.parse(file, reify=True)
    items = []
    for el in svg.elements():
        if not isinstance(el, Shape):
            continue
        p = Path(el)
        p.reify()
        if len(p) == 0:
            continue
        fill = el.fill if el.fill is not None and el.fill.value is not None else None
        stroke = el.stroke if el.stroke is not None and el.stroke.value is not None else None
        sw = float(el.stroke_width) if stroke is not None and el.stroke_width else 0.0
        rule = el.values.get("fill-rule", "nonzero")
        items.append(dict(path=p, fill=fill, stroke=stroke, sw=sw, rule=rule,
                          join=el.values.get("stroke-linejoin"), cap=el.values.get("stroke-linecap")))
    return items


def bbox(items):
    xs0, ys0, xs1, ys1 = [], [], [], []
    for it in items:
        x0, y0, x1, y1 = it["path"].bbox()
        h = it["sw"] / 2 if it["stroke"] is not None else 0
        xs0.append(x0 - h), ys0.append(y0 - h), xs1.append(x1 + h), ys1.append(y1 + h)
    return min(xs0), min(ys0), max(xs1), max(ys1)


def hexa(c: Color):
    return "#FF%02X%02X%02X" % (c.red, c.green, c.blue)


def write(name, items, normalize):
    if normalize:
        x0, y0, x1, y1 = bbox(items)
        w, h = x1 - x0, y1 - y0
        s = BOX / max(w, h)
        dx = (VIEW - w * s) / 2 - x0 * s
        dy = (VIEW - h * s) / 2 - y0 * s
        m = Matrix(f"translate({dx},{dy}) scale({s})")
    else:
        s, m = 1.0, Matrix()
    keep = name in KEEP_COLORS
    xml = [
        '<?xml version="1.0" encoding="utf-8"?>',
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    android:width="24dp"',
        '    android:height="24dp"',
        '    android:viewportWidth="24"',
        '    android:viewportHeight="24">',
    ]
    svg = [f'<svg xmlns="http://www.w3.org/2000/svg" width="96" height="96" viewBox="0 0 24 24">']
    for it in items:
        p = it["path"] * m
        p.reify()
        d = path_d(p)
        attrs = [f'android:pathData="{d}"']
        sattrs = [f'd="{d}"']
        if it["fill"] is not None:
            col = hexa(it["fill"]) if keep else "#FF000000"
            attrs.append(f'android:fillColor="{col}"')
            sattrs.append(f'fill="#{col[3:]}"')
            if it["rule"] == "evenodd":
                attrs.append('android:fillType="evenOdd"')
                sattrs.append('fill-rule="evenodd"')
        else:
            sattrs.append('fill="none"')
        if it["stroke"] is not None and it["sw"] > 0:
            col = hexa(it["stroke"]) if keep else "#FF000000"
            attrs.append(f'android:strokeColor="{col}"')
            width = NAV_STROKE if name.startswith("ic_nav_") else it["sw"] * s
            attrs.append(f'android:strokeWidth="{fmt(width)}"')
            sattrs.append(f'stroke="#{col[3:]}" stroke-width="{fmt(width)}"')
            if it["join"]:
                attrs.append(f'android:strokeLineJoin="{it["join"]}"')
                sattrs.append(f'stroke-linejoin="{it["join"]}"')
            if it["cap"]:
                attrs.append(f'android:strokeLineCap="{it["cap"]}"')
                sattrs.append(f'stroke-linecap="{it["cap"]}"')
        xml.append("    <path\n        " + "\n        ".join(attrs) + " />")
        svg.append("<path " + " ".join(sattrs) + "/>")
    xml.append("</vector>")
    svg.append("</svg>")
    with open(os.path.join(DRAWABLE, name + ".xml"), "w") as f:
        f.write("\n".join(xml) + "\n")
    with open(os.path.join(PREVIEW, name + ".svg"), "w") as f:
        f.write("".join(svg) + "\n")


def main():
    os.makedirs(PREVIEW, exist_ok=True)
    for file, name in FIGMA_NAMES.items():
        items = load(os.path.join(FIGMA, file))
        # The Figma badge is white (made for a colored background), it becomes tintable like the others
        write(name, items, normalize=True)
    for file in sorted(os.listdir(CUSTOM)):
        if file.endswith(".svg"):
            write("ic_" + file[:-4], load(os.path.join(CUSTOM, file)), normalize=False)
    print("OK")


if __name__ == "__main__":
    main()
